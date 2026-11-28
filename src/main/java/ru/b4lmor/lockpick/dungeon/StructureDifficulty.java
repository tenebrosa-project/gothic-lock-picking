package ru.b4lmor.lockpick.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jetbrains.annotations.Nullable;
import ru.b4lmor.lockpick.config.LockpickConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds the generated structure a chest belongs to and returns the difficulty weights for
 * that location. Villages bias towards easy locks, strongholds/ancient cities towards hard
 * ones, but no tier is forced: every structure can still produce any difficulty.
 */
public final class StructureDifficulty {

    /** @return weights for easy/medium/hard, or null when the chest is not in a listed structure */
    @Nullable
    public static int[] weights(ServerLevel level, BlockPos pos) {
        if (!LockpickConfig.locationDifficulty()) return null;
        for (int tier = 0; tier < 3; tier++) {
            List<Entry> entries = parse(LockpickConfig.locationStructures(tier));
            if (entries.isEmpty()) continue;
            StructureStart start = level.structureManager().getStructureWithPieceAt(
                pos, holder -> matches(holder, entries));
            if (start != null && start.isValid()) return LockpickConfig.locationWeights(tier);
        }
        return null;
    }

    private static boolean matches(Holder<Structure> holder, List<Entry> entries) {
        for (Entry entry : entries) if (entry.matches(holder)) return true;
        return false;
    }

    /** Entries starting with '#' are structure tags, the rest are structure ids. */
    private static List<Entry> parse(List<String> values) {
        List<Entry> entries = new ArrayList<>();
        for (String value : values) {
            if (value.startsWith("#")) {
                ResourceLocation id = ResourceLocation.tryParse(value.substring(1));
                if (id != null) entries.add(new Entry(TagKey.create(Registries.STRUCTURE, id), null));
            } else {
                ResourceLocation id = ResourceLocation.tryParse(value);
                if (id != null) entries.add(new Entry(null, id));
            }
        }
        return entries;
    }

    private record Entry(@Nullable TagKey<Structure> tag, @Nullable ResourceLocation id) {
        boolean matches(Holder<Structure> holder) {
            if (tag != null) return holder.is(tag);
            return id != null && holder.is(id);
        }
    }

    private StructureDifficulty() {}
}
