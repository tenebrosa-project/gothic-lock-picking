package ru.b4lmor.lockpick.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.Nullable;
import ru.b4lmor.lockpick.GothicLockPicking;
import ru.b4lmor.lockpick.blockentity.LockpickChestBlockEntity;
import ru.b4lmor.lockpick.config.LockpickConfig;
import ru.b4lmor.lockpick.dungeon.WorldChestGenerator;
import ru.b4lmor.lockpick.menu.ChestConfigurator;
import ru.b4lmor.lockpick.profile.LockpickProfile;
import ru.b4lmor.lockpick.profile.LockpickProfileManager;
import ru.b4lmor.lockpick.profile.ProfileGenerator;

import java.util.List;
import java.util.Locale;

/**
 * /lockpick set &lt;profile&gt; and /lockpick reset target the chest under the crosshair.
 * /lockpick config opens the in-game editor for the chest under the crosshair.
 * /lockpick spawn places a generated world-style locked chest in front of the player
 * (only when enabled in the config).
 */
@EventBusSubscriber(modid = GothicLockPicking.MODID)
public final class LockpickCommand {

    private static final int REQUIRED_PERMISSION_LEVEL = 2;

    private static final List<ResourceLocation> SUGGESTED_TABLES = List.of(
        ResourceLocation.withDefaultNamespace("chests/simple_dungeon"),
        ResourceLocation.withDefaultNamespace("chests/ancient_city"),
        ResourceLocation.withDefaultNamespace("chests/village/village_plains_house"));

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("lockpick")
            .requires(src -> src.hasPermission(REQUIRED_PERMISSION_LEVEL))
            .then(Commands.literal("set")
                .requires(src -> src.hasPermission(REQUIRED_PERMISSION_LEVEL))
                .then(Commands.argument("profile", ResourceLocationArgument.id())
                    .suggests((ctx, b) -> SharedSuggestionProvider.suggestResource(LockpickProfileManager.ids(), b))
                    .executes(ctx -> set(ctx.getSource(), ResourceLocationArgument.getId(ctx, "profile")))))
            .then(Commands.literal("reset")
                .requires(src -> src.hasPermission(REQUIRED_PERMISSION_LEVEL))
                .executes(ctx -> reset(ctx.getSource())))
            .then(Commands.literal("config")
                .requires(src -> src.hasPermission(REQUIRED_PERMISSION_LEVEL))
                .executes(ctx -> config(ctx.getSource())));

        if (LockpickConfig.testChestCommand()) {
            root = root.then(spawnCommand());
        }
        event.getDispatcher().register(root);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> spawnCommand() {
        return Commands.literal("spawn")
            .requires(src -> src.hasPermission(REQUIRED_PERMISSION_LEVEL))
            .executes(ctx -> spawn(ctx.getSource(), null, defaultTable()))
            .then(Commands.argument("difficulty", StringArgumentType.word())
                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(List.of("easy", "medium", "hard"), b))
                .executes(ctx -> spawn(ctx.getSource(), ctx.getArgument("difficulty", String.class), defaultTable()))
                .then(Commands.literal("table")
                    .then(Commands.argument("lootTable", ResourceLocationArgument.id())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggestResource(SUGGESTED_TABLES, b))
                        .executes(ctx -> spawn(ctx.getSource(), ctx.getArgument("difficulty", String.class),
                            ResourceLocationArgument.getId(ctx, "lootTable"))))))
            .then(Commands.literal("table")
                .then(Commands.argument("lootTable", ResourceLocationArgument.id())
                    .suggests((ctx, b) -> SharedSuggestionProvider.suggestResource(SUGGESTED_TABLES, b))
                    .executes(ctx -> spawn(ctx.getSource(), null,
                        ResourceLocationArgument.getId(ctx, "lootTable")))));
    }

    private static int spawn(CommandSourceStack src, @Nullable String difficultyName,
                             ResourceLocation lootTable) throws CommandSyntaxException {
        ProfileGenerator.Difficulty difficulty = null;
        if (difficultyName != null) {
            difficulty = parseDifficulty(difficultyName);
            if (difficulty == null) {
                src.sendFailure(Component.literal("Unknown difficulty: " + difficultyName));
                return 0;
            }
        }

        ServerPlayer player = src.getPlayerOrException();
        ServerLevel level = player.serverLevel();
        BlockPos pos = findSpot(player);
        if (pos == null) {
            src.sendFailure(Component.literal("No free space in front of you"));
            return 0;
        }

        BlockState original = Blocks.CHEST.defaultBlockState()
            .setValue(ChestBlock.FACING, player.getDirection().getOpposite());
        level.setBlock(pos, WorldChestGenerator.lockedState(original), Block.UPDATE_ALL);

        LockpickProfile profile = WorldChestGenerator.profile(level, pos, lootTable, difficulty);
        if (level.getBlockEntity(pos) instanceof LockpickChestBlockEntity be) {
            be.setInlineProfile(profile);
        }

        String label = difficulty == null ? "random" : difficulty.name().toLowerCase(Locale.ROOT);
        int minMoves = profile.minMovesToSolve();
        src.sendSuccess(() -> Component.literal("Spawned locked chest at " + pos
            + " (table: " + lootTable + ", difficulty: " + label + ", min moves: " + minMoves + ")"), true);
        return 1;
    }

    /** Where the chest appears: the block under the crosshair, or a few blocks ahead. */
    @Nullable
    private static BlockPos findSpot(ServerPlayer player) {
        Level level = player.level();
        HitResult hit = player.pick(6, 0, false);
        BlockPos pos = hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK
            ? bhr.getBlockPos().relative(bhr.getDirection())
            : BlockPos.containing(hit.getLocation());
        if (canPlace(level, pos)) return pos;

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        for (int i = 1; i <= 6; i++) {
            BlockPos candidate = BlockPos.containing(eye.add(look.scale(i)));
            if (canPlace(level, candidate)) return candidate;
        }
        return null;
    }

    private static boolean canPlace(Level level, BlockPos pos) {
        return level.getBlockState(pos).canBeReplaced() && !level.getBlockState(pos.below()).isAir();
    }

    @Nullable
    private static ProfileGenerator.Difficulty parseDifficulty(String value) {
        for (ProfileGenerator.Difficulty difficulty : ProfileGenerator.Difficulty.values()) {
            if (difficulty.name().equalsIgnoreCase(value)) return difficulty;
        }
        return null;
    }

    private static ResourceLocation defaultTable() {
        ResourceLocation id = ResourceLocation.tryParse(LockpickConfig.testChestLootTable());
        return id != null ? id : ResourceLocation.withDefaultNamespace("chests/simple_dungeon");
    }

    private static int set(CommandSourceStack src, ResourceLocation id) throws CommandSyntaxException {
        LockpickChestBlockEntity be = lookedAtChest(src.getPlayerOrException());
        if (be == null) {
            src.sendFailure(Component.literal("Look at a lockpick chest"));
            return 0;
        }
        if (LockpickProfileManager.get(id) == null) {
            src.sendFailure(Component.literal("Unknown profile: " + id));
            return 0;
        }
        be.setProfileId(id);
        src.sendSuccess(() -> Component.literal("Chest profile set to " + id), true);
        return 1;
    }

    private static int reset(CommandSourceStack src) throws CommandSyntaxException {
        LockpickChestBlockEntity be = lookedAtChest(src.getPlayerOrException());
        if (be == null) {
            src.sendFailure(Component.literal("Look at a lockpick chest"));
            return 0;
        }
        be.resetState();
        src.sendSuccess(() -> Component.literal("Chest state reset"), true);
        return 1;
    }

    private static int config(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        HitResult hit = player.pick(6, 0, false);
        if (!(hit instanceof BlockHitResult bhr) || hit.getType() != HitResult.Type.BLOCK
            || !ChestConfigurator.isConfigurable(player.serverLevel(), bhr.getBlockPos())) {
            src.sendFailure(Component.literal("Look at a single chest or a lockpick chest"));
            return 0;
        }
        ChestConfigurator.open(player, bhr.getBlockPos());
        return 1;
    }

    @Nullable
    private static LockpickChestBlockEntity lookedAtChest(ServerPlayer player) {
        HitResult hit = player.pick(6, 0, false);
        if (hit instanceof BlockHitResult bhr
            && player.level().getBlockEntity(bhr.getBlockPos()) instanceof LockpickChestBlockEntity be) {
            return be;
        }
        return null;
    }

    private LockpickCommand() {}
}
