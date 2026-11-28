package ru.b4lmor.lockpick.client.gui;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import ru.b4lmor.lockpick.GothicLockPicking;
import ru.b4lmor.lockpick.client.LockpickKeys;
import ru.b4lmor.lockpick.client.render.LockpickModels;
import ru.b4lmor.lockpick.network.LockpickFailPayload;
import ru.b4lmor.lockpick.network.UnlockAttemptPayload;
import ru.b4lmor.lockpick.profile.LockpickProfile;
import ru.b4lmor.lockpick.skill.PickMatcher;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class LockpickScreen extends Screen {

    private static final float STEP = 3f / 16f;
    private static final float PLATE_SPACING = 5f / 16f;
    private static final float PIN_CLOSED = 12.5f;
    private static final float PIN_OPEN = 14f;

    private static final float FAIL_LOCK_TICKS = 10f;
    private static final float FAIL_RED = 0.55f;

    // Success animation: green glow -> jumping wave -> chest opens.
    private static final float GLOW_TICKS = 10f;
    private static final float WAVE_DELAY = 2f;
    private static final float JUMP_TICKS = 8f;
    private static final float JUMP_HEIGHT = 0.15f;
    private static final float END_PAUSE = 4f;
    private static final float GREEN_DIM = 0.65f;

    private enum FailReason { WRONG_CONFIRM, BLOCKED_MOVE }

    private final BlockPos chestPos;
    private final LockpickProfile profile;
    private final PickMatcher matcher;
    private final int maxMistakes;
    private final boolean resetOnBreak;
    private final int plates;
    private final RandomSource random = RandomSource.create();

    private int[] pos;
    private final float[] anim;
    private final float[] pinTop;
    private final List<Integer> moves = new ArrayList<>();
    private int selected = 0;
    private int picks;
    private int mistakes = 0;

    private float shake = 0f;
    private float shakeAge = 0f;
    private float failLock = 0f;
    private boolean solved = false;
    private float successAge = 0f;

    public LockpickScreen(BlockPos chestPos, LockpickProfile profile, PickMatcher matcher,
                          int maxMistakes, boolean resetOnBreak) {
        super(Component.translatable("screen." + GothicLockPicking.MODID + ".lockpick"));
        this.chestPos = chestPos;
        this.profile = profile;
        this.matcher = matcher;
        this.maxMistakes = Math.max(1, maxMistakes);
        this.resetOnBreak = resetOnBreak;
        this.plates = profile.plateCount();
        this.pos = profile.startPositions();
        this.picks = matcher.count(Minecraft.getInstance().player);
        this.anim = new float[plates];
        this.pinTop = new float[plates];
        for (int i = 0; i < plates; i++) {
            anim[i] = pos[i] * STEP;
            pinTop[i] = pos[i] == 0 ? PIN_OPEN : PIN_CLOSED;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void move(int dir) {
        if (solved || picks <= 0 || failLock > 0f) return;
        if (!profile.tryMove(pos, selected, dir)) {
            onFail(FailReason.BLOCKED_MOVE);
            return;
        }
        int code = selected * 2 + (dir > 0 ? 1 : 0);
        int last = moves.size() - 1;
        if (last >= 0 && moves.get(last) == (code ^ 1)) moves.remove(last);
        else moves.add(code);

        playSound(SoundEvents.GRINDSTONE_USE, 1.3f + random.nextFloat() * 0.4f, 0.35f);
    }

    private void returnToStart() {
        pos = profile.startPositions();
        moves.clear();
    }

    private void confirm() {
        if (solved || failLock > 0f || picks <= 0) return;
        if (profile.isSolved(pos)) {
            solved = true;
            successAge = 0f;
        } else {
            onFail(FailReason.WRONG_CONFIRM);
        }
    }

    /** Shared failure path: shake, red tint, input lock, and pick break after maxMistakes. */
    private void onFail(FailReason reason) {
        shake = 1f;
        shakeAge = 0f;
        failLock = FAIL_LOCK_TICKS;
        playSound(SoundEvents.LEVER_CLICK, reason == FailReason.WRONG_CONFIRM ? 0.7f : 0.9f, 0.6f);

        mistakes++;
        if (mistakes >= maxMistakes) {
            mistakes = 0;
            breakPick();
            if (resetOnBreak) returnToStart();
        }
    }

    private void breakPick() {
        if (picks <= 0) return;
        picks--;
        playSound(SoundEvents.ITEM_BREAK, 1f, 1f);
        PacketDistributor.sendToServer(new LockpickFailPayload(chestPos));
    }

    private void playSound(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    @Override
    public void tick() {
        float total = GLOW_TICKS + (plates - 1) * WAVE_DELAY + JUMP_TICKS + END_PAUSE;
        if (solved && successAge >= total) {
            playSound(SoundEvents.CHEST_OPEN, 1f, 1f);
            PacketDistributor.sendToServer(new UnlockAttemptPayload(chestPos, List.copyOf(moves)));
            onClose();
        }
    }

    /** Closing with moved plates costs one pick, so the lock cannot be reset for free. */
    @Override
    public void removed() {
        super.removed();
        if (!solved && !Arrays.equals(pos, profile.startPositions())) breakPick();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (solved) return true;
        var options = Minecraft.getInstance().options;
        if (LockpickKeys.CONFIRM.matches(key, scan)) {
            confirm();
            return true;
        }
        // The player's movement bindings always work as a second set, whatever they are.
        if (LockpickKeys.MOVE_LEFT.matches(key, scan) || options.keyLeft.matches(key, scan)) {
            move(-1);
            return true;
        }
        if (LockpickKeys.MOVE_RIGHT.matches(key, scan) || options.keyRight.matches(key, scan)) {
            move(1);
            return true;
        }
        if (LockpickKeys.SELECT_PREV.matches(key, scan) || options.keyUp.matches(key, scan)) {
            selected = Math.max(0, selected - 1);
            return true;
        }
        if (LockpickKeys.SELECT_NEXT.matches(key, scan) || options.keyDown.matches(key, scan)) {
            selected = Math.min(plates - 1, selected + 1);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0xC0101010, 0xD0101010);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);

        Minecraft mc = Minecraft.getInstance();
        BakedModel plateModel = mc.getModelManager().getModel(LockpickModels.PLATE);
        BakedModel pinModel = mc.getModelManager().getModel(LockpickModels.PIN);
        ModelBlockRenderer renderer = mc.getBlockRenderer().getModelRenderer();
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.cutout());

        float ticks = mc.getTimer().getRealtimeDeltaTicks();
        float dt = Math.min(1f, ticks * 0.5f);
        shakeAge += ticks;
        shake = Math.max(0f, shake - ticks * 0.08f);
        failLock = Math.max(0f, failLock - ticks);
        float red = failLock / FAIL_LOCK_TICKS;
        if (solved) successAge += ticks;
        float green = solved ? Math.min(1f, successAge / 3f) : 0f;

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(width / 2f, height / 2f, 400);
        pose.scale(90, -90, 90);
        pose.mulPose(Axis.XP.rotationDegrees(15));
        pose.mulPose(Axis.YP.rotationDegrees(-35));

        for (int i = 0; i < plates; i++) {
            float goal = pos[i] * STEP;
            anim[i] += (goal - anim[i]) * dt;
            if (Math.abs(goal - anim[i]) < 0.0005f) anim[i] = goal;

            float pinGoal = Math.abs(anim[i]) < STEP * 0.25f ? PIN_OPEN : PIN_CLOSED;
            pinTop[i] += (pinGoal - pinTop[i]) * dt;

            float jitter = shake > 0f
                ? (float) Math.sin(shakeAge * 2.2f + i * 1.7f) * shake * 0.02f
                : 0f;

            float local = successAge - GLOW_TICKS - i * WAVE_DELAY;
            float lift = (solved && local > 0f && local < JUMP_TICKS)
                ? (float) Math.sin(Math.PI * local / JUMP_TICKS) * JUMP_HEIGHT
                : 0f;

            pose.pushPose();
            pose.translate(0, lift, (i - (plates - 1) / 2f) * PLATE_SPACING);

            pose.pushPose();
            pose.translate(anim[i] + jitter, 0, 0);
            pose.translate(-11f / 16f, -6f / 16f, -0.5f);
            float base = (solved || i == selected) ? 1f : 0.7f;
            float rb = base * (1f - GREEN_DIM * green);
            float gb = base * (1f - FAIL_RED * red);
            renderer.renderModel(pose.last(), vc, null, plateModel, rb, gb, Math.min(rb, gb),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();

            pose.pushPose();
            pose.translate(-11f / 16f, -6f / 16f + (pinTop[i] - 9f) / 16f, -0.5f);
            renderer.renderModel(pose.last(), vc, null, pinModel, 1f, 1f, 1f,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();

            pose.popPose();
        }
        pose.popPose();
        g.flush();

        pose.pushPose();
        pose.translate(0, 0, 600);
        renderPicks(g);
        renderHints(g);
        pose.popPose();
    }

    private void renderPicks(GuiGraphics g) {
        String text = "x" + picks;
        int boxW = 6 + 16 + 6 + font.width(text) + 8;
        int boxH = 28;
        int x = (width - boxW) / 2;
        int y = height - boxH - 12;
        boolean empty = picks <= 0;

        g.fill(x, y, x + boxW, y + boxH, 0xAA000000);
        g.renderOutline(x, y, boxW, boxH, empty ? 0xFFAA3333 : 0xFF808080);
        g.renderItem(matcher.icon(Minecraft.getInstance().player), x + 6, y + 6);
        g.drawString(font, text, x + 28, y + 10, empty ? 0xFFFF5555 : 0xFFFFFFFF, true);

        // With a single allowed mistake the counter is pointless: one failure already breaks the pick.
        if (maxMistakes > 1) {
            Component info = Component.translatable(
                "gui." + GothicLockPicking.MODID + ".mistakes", mistakes, maxMistakes);
            int infoColor = mistakes >= maxMistakes - 1 ? 0xFFFF8855 : 0xFFAAAAAA;
            g.drawString(font, info, (width - font.width(info)) / 2, y - 12, infoColor, true);
        }
    }

    private void renderHints(GuiGraphics g) {
        String prefix = "gui." + GothicLockPicking.MODID + ".hint.";
        String keyPrefix = prefix + "key.";
        Component[] keys = {
            LockpickKeys.pair(LockpickKeys.MOVE_LEFT, GLFW.GLFW_KEY_LEFT, keyPrefix + "left",
                LockpickKeys.MOVE_RIGHT, GLFW.GLFW_KEY_RIGHT, keyPrefix + "right"),
            LockpickKeys.pair(LockpickKeys.SELECT_PREV, GLFW.GLFW_KEY_UP, keyPrefix + "up",
                LockpickKeys.SELECT_NEXT, GLFW.GLFW_KEY_DOWN, keyPrefix + "down"),
            LockpickKeys.label(LockpickKeys.CONFIRM, GLFW.GLFW_KEY_ENTER, keyPrefix + "enter"),
            Component.translatable(keyPrefix + "escape")
        };
        Component[] texts = {
            Component.translatable(prefix + "move"),
            Component.translatable(prefix + "select"),
            Component.translatable(prefix + "confirm"),
            Component.translatable(prefix + "cancel")
        };
        int right = width - 12;
        for (int i = 0; i < texts.length; i++) {
            int y = height - 14 - (texts.length - 1 - i) * 12;
            int textW = font.width(texts[i]);
            g.drawString(font, texts[i], right - textW, y, 0xFFAAAAAA, true);
            g.drawString(font, keys[i], right - textW - 8 - font.width(keys[i]), y, 0xFFFFD27F, true);
        }
    }
}
