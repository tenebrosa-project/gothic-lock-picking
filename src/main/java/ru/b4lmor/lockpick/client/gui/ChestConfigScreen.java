package ru.b4lmor.lockpick.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import ru.b4lmor.lockpick.GothicLockPicking;
import ru.b4lmor.lockpick.menu.ChestConfigMenu;
import ru.b4lmor.lockpick.network.SaveChestConfigPayload;
import ru.b4lmor.lockpick.profile.LockpickProfile;
import ru.b4lmor.lockpick.profile.LootMode;

/**
 * Step-by-step chest editor. Pages: plate count, links of each plate (one page per plate),
 * start positions, loot.
 */
public class ChestConfigScreen extends AbstractContainerScreen<ChestConfigMenu> {
    private static final String PREFIX = "gui." + GothicLockPicking.MODID + ".config.";
    private static final int MIN_PLATES = 2;
    private static final int MAX_PLATES = 8;
    private static final int ROW_Y = 46;
    private static final int ROW_H = 18;
    private static final int TEXT = 0x404040;

    private final RandomSource random = RandomSource.create();
    private int[] start;
    private int[][] links;
    private int page = 0;
    /** Minimum moves for the current draft; computed when the loot page is opened. */
    private int minMoves = -1;
    private EditBox nameBox;
    private String profileName = "";
    private LootMode mode = LootMode.PERSONAL;

    public ChestConfigScreen(ChestConfigMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 220;
        imageHeight = 224;
        LockpickProfile profile = LockpickProfile.load(menu.initialProfile());
        if (profile == null) profile = LockpickProfile.builder(3).start(1, -1, 1).build();
        this.start = profile.startPositions();
        this.links = profile.links();
        this.mode = profile.mode();
    }

    private int plates() {
        return start.length;
    }

    private int startPage() {
        return plates() + 1;
    }

    private int lootPage() {
        return plates() + 2;
    }

    private boolean isLinkPage() {
        return page >= 1 && page <= plates();
    }

    @Override
    protected void init() {
        super.init();
        menu.setSlotsVisible(page == lootPage());

        if (page == 0) {
            button(60, 60, 20, Component.literal("-"), () -> resize(plates() - 1));
            button(140, 60, 20, Component.literal("+"), () -> resize(plates() + 1));
            button(40, 158, 140, modeButtonLabel(), () -> {
                if (nameBox != null) nameBox.setFocused(false);
                mode = mode == LootMode.PERSONAL ? LootMode.SHARED : LootMode.PERSONAL;
                rebuildWidgets();
            });
            nameBox = new EditBox(font, leftPos + 40, topPos + 124, 140, 16, Component.translatable(PREFIX + "name"));
            nameBox.setMaxLength(48);
            nameBox.setValue(profileName);
            nameBox.setResponder(v -> profileName = v);
            addRenderableWidget(nameBox);
        } else {
            nameBox = null;
        }

        if (isLinkPage()) {
            initLinkPage(page - 1);
        } else if (page == startPage()) {
            initStartPage();
        }

        if (page > 0) button(8, 200, 60, Component.translatable(PREFIX + "back"), () -> show(page - 1));
        if (page < lootPage()) {
            button(152, 200, 60, Component.translatable(PREFIX + "next"), () -> show(page + 1));
        } else {
            Button save = button(132, 200, 80, Component.translatable(PREFIX + "save"), this::save);
            save.active = minMoves > 0;
        }
    }

    private void initLinkPage(int plate) {
        // Jump straight to any plate.
        for (int i = 0; i < plates(); i++) {
            int target = i;
            Button tab = button(110 - plates() * 11 + i * 22, 22, 20,
                Component.literal(String.valueOf(i + 1)), () -> show(target + 1));
            tab.active = i != plate;
        }
        for (int j = 0; j < plates(); j++) {
            int other = j;
            Button toggle = button(20, ROW_Y + j * ROW_H, 180, linkLabel(plate, j), () -> {
                // none -> same direction -> opposite -> none
                int now = links[plate][other];
                links[plate][other] = now == 0 ? 1 : now == 1 ? -1 : 0;
                rebuildWidgets();
            });
            toggle.active = j != plate;
        }
    }

    private Component modeButtonLabel() {
        return Component.translatable(PREFIX + "mode." + mode.name().toLowerCase(java.util.Locale.ROOT));
    }

    private Component linkLabel(int plate, int other) {
        String key;
        if (plate == other) key = "link.self";
        else if (links[plate][other] > 0) key = "link.same";
        else if (links[plate][other] < 0) key = "link.opposite";
        else key = "link.none";
        return Component.translatable(PREFIX + key, other + 1);
    }

    private void initStartPage() {
        for (int i = 0; i < plates(); i++) {
            int plate = i;
            button(70, ROW_Y + i * ROW_H, 20, Component.literal("<"), () -> shift(plate, -1));
            button(182, ROW_Y + i * ROW_H, 20, Component.literal(">"), () -> shift(plate, 1));
        }
        button(74, 200, 72, Component.translatable(PREFIX + "random"), this::scramble);
    }

    private Button button(int x, int y, int width, Component label, Runnable action) {
        return addRenderableWidget(Button.builder(label, b -> action.run())
            .bounds(leftPos + x, topPos + y, width, 16)
            .build());
    }

    private void show(int target) {
        page = target;
        if (page == lootPage()) minMoves = draft().minMovesToSolve();
        rebuildWidgets();
    }

    private void resize(int count) {
        if (count < MIN_PLATES || count > MAX_PLATES) return;
        int[] newStart = new int[count];
        int[][] newLinks = new int[count][count];
        for (int i = 0; i < count; i++) {
            if (i < plates()) newStart[i] = start[i];
            for (int j = 0; j < count; j++) {
                newLinks[i][j] = i < plates() && j < plates() ? links[i][j] : i == j ? 1 : 0;
            }
        }
        start = newStart;
        links = newLinks;
        rebuildWidgets();
    }

    private void shift(int plate, int dir) {
        start[plate] = Math.max(-LockpickProfile.MAX_POS,
            Math.min(LockpickProfile.MAX_POS, start[plate] + dir));
    }

    /** Random moves from the solved state, so the result is always solvable. */
    private void scramble() {
        LockpickProfile lock = draft();
        int[] pos = new int[plates()];
        for (int attempt = 0; attempt < 20; attempt++) {
            for (int i = 0; i < 200; i++) {
                lock.tryMove(pos, random.nextInt(plates()), random.nextBoolean() ? 1 : -1);
            }
            if (!lock.isSolved(pos)) break;
        }
        start = pos;
    }

    private LockpickProfile draft() {
        LockpickProfile.Builder builder = LockpickProfile.builder(plates()).start(start).mode(mode);
        for (int i = 0; i < plates(); i++) {
            for (int j = 0; j < plates(); j++) builder.link(i, j, links[i][j]);
        }
        return builder.build();
    }

    private void save() {
        PacketDistributor.sendToServer(new SaveChestConfigPayload(menu.containerId, draft().save(), profileName));
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        // Editing a name must not trigger the inventory key (E) or other screen shortcuts.
        if (nameBox != null && nameBox.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            nameBox.keyPressed(key, scan, mods);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x0 = leftPos;
        int y0 = topPos;
        int x1 = leftPos + imageWidth;
        int y1 = topPos + imageHeight;
        g.fill(x0, y0, x1, y1, 0xFFC6C6C6);
        // outer bevel
        g.fill(x0, y0, x1 - 1, y0 + 1, 0xFFFFFFFF);
        g.fill(x0, y0, x0 + 1, y1 - 1, 0xFFFFFFFF);
        g.fill(x0, y1 - 1, x1, y1, 0xFF555555);
        g.fill(x1 - 1, y0, x1, y1, 0xFF555555);
        g.renderOutline(x0, y0, imageWidth, imageHeight, 0xFF000000);

        for (Slot slot : menu.slots) {
            if (!slot.isActive()) continue;
            drawSlot(g, leftPos + slot.x, topPos + slot.y);
        }
    }

    private static void drawSlot(GuiGraphics g, int x, int y) {
        // vanilla-style slot frame: dark top/left, light bottom/right, gray inside
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF373737);
        g.fill(x, y, x + 17, y + 17, 0xFFFFFFFF);
        g.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
    }

    /** Coordinates are relative to the window. */
    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        if (page == 0) {
            center(g, title, 8);
            center(g, Component.translatable(PREFIX + "count"), 38);
            center(g, Component.literal(String.valueOf(plates())), 62);
            center(g, Component.translatable(PREFIX + "count.hint"), 86);
            center(g, Component.translatable(PREFIX + "name.hint"), 114);
            center(g, Component.translatable(PREFIX + "mode_label"), 144);
        } else if (isLinkPage()) {
            center(g, Component.translatable(PREFIX + "links", page, plates()), 8);
            center(g, Component.translatable(PREFIX + "links.hint", page), 191);
        } else if (page == startPage()) {
            center(g, Component.translatable(PREFIX + "start"), 8);
            center(g, Component.translatable(PREFIX + "start.hint"), 24);
            for (int i = 0; i < plates(); i++) renderPlateRow(g, i, ROW_Y + i * ROW_H);
        } else {
            center(g, Component.translatable(PREFIX + "loot"), 8);
            Component status = minMoves > 0 ? Component.translatable(PREFIX + "moves", minMoves)
                : Component.translatable(PREFIX + (minMoves < 0 ? "unsolvable" : "open"));
            g.drawString(font, status, (imageWidth - font.width(status)) / 2, 188,
                minMoves > 0 ? 0x207020 : 0xA02020, false);
        }
    }

    /** Seven positions; the middle one (under the pin) is the goal. */
    private void renderPlateRow(GuiGraphics g, int plate, int y) {
        g.drawString(font, Component.translatable(PREFIX + "plate", plate + 1), 10, y + 4, TEXT, false);
        for (int p = -LockpickProfile.MAX_POS; p <= LockpickProfile.MAX_POS; p++) {
            int x = 130 + p * 12;
            int color = start[plate] == p ? 0xFF303030 : p == 0 ? 0xFF5A9E5A : 0xFF8B8B8B;
            g.fill(x, y + 3, x + 11, y + 13, color);
        }
    }

    private void center(GuiGraphics g, Component text, int y) {
        g.drawString(font, text, (imageWidth - font.width(text)) / 2, y, TEXT, false);
    }
}
