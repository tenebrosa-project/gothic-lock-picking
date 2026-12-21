package ru.b4lmor.lockpick.profile;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ObjIntConsumer;

/**
 * Lock definition: plate positions, links, loot mode, loot and XP reward.
 * Loaded from data/&lt;namespace&gt;/lockpick_profiles/&lt;name&gt;.json.
 *
 * Plate positions are -MAX_POS..MAX_POS; 0 is the pin position (the goal).
 * links[i][j] is how much plate j moves when the player moves plate i by +1.
 * By default links[i][i] = 1. A move is rejected if any affected plate would leave the bounds.
 */
public final class LockpickProfile {
    public static final int MAX_POS = 3;

    private final int[] start;
    private final int[][] links;
    private final LootMode mode;
    @Nullable
    private final ResourceLocation lootTable;
    private final List<LootEntry> loot;
    private final int lootRolls;
    private final float luckBonus;
    private final int xpMin;
    private final int xpMax;
    /** Cached variants with skill-removed links, keyed by number of removed links. */
    private final Map<Integer, LockpickProfile> removedCache = new ConcurrentHashMap<>();

    /** Fixed loot entry. slot = -1 means first free slot. */
    public record LootEntry(ItemStack stack, int slot) {}

    private LockpickProfile(int[] start, int[][] links, LootMode mode, @Nullable ResourceLocation lootTable,
                            List<LootEntry> loot, int lootRolls, float luckBonus, int xpMin, int xpMax) {
        this.start = start.clone();
        this.links = new int[links.length][];
        for (int i = 0; i < links.length; i++) this.links[i] = links[i].clone();
        this.mode = mode;
        this.lootTable = lootTable;
        this.loot = List.copyOf(loot);
        this.lootRolls = Math.max(1, lootRolls);
        this.luckBonus = luckBonus;
        this.xpMin = Math.min(xpMin, xpMax);
        this.xpMax = Math.max(xpMin, xpMax);
    }

    private LockpickProfile withLinks(int[][] newLinks) {
        return new LockpickProfile(start, newLinks, mode, lootTable, loot, lootRolls, luckBonus, xpMin, xpMax);
    }

    /** Copy of the link matrix, see the class description. */
    public int[][] links() {
        int[][] copy = new int[links.length][];
        for (int i = 0; i < links.length; i++) copy[i] = links[i].clone();
        return copy;
    }

    /** Same reward and mode, different plates. */
    public LockpickProfile withLock(int[] newStart, int[][] newLinks) {
        return new LockpickProfile(newStart, newLinks, mode, lootTable, loot, lootRolls, luckBonus, xpMin, xpMax);
    }

    /** Same lock, different loot. */
    public LockpickProfile withLoot(List<LootEntry> newLoot, @Nullable ResourceLocation table, int rolls) {
        return new LockpickProfile(start, links, mode, table, newLoot, rolls, luckBonus, xpMin, xpMax);
    }

    /** Same lock and loot, different sharing mode. */
    public LockpickProfile withMode(LootMode newMode) {
        return new LockpickProfile(start, links, newMode, lootTable, loot, lootRolls, luckBonus, xpMin, xpMax);
    }

    public int plateCount() {
        return start.length;
    }

    public int[] startPositions() {
        return start.clone();
    }

    public LootMode mode() {
        return mode;
    }

    /** Random loot table id; server-side only. */
    @Nullable
    public ResourceLocation lootTable() {
        return lootTable;
    }

    /** Fixed loot; server-side only. */
    public List<LootEntry> loot() {
        return loot;
    }

    public int lootRolls() {
        return lootRolls;
    }

    public float luckBonus() {
        return luckBonus;
    }

    /** Random XP reward in [xpMin, xpMax]. */
    public int rollXp(RandomSource random) {
        return xpMax <= xpMin ? xpMin : xpMin + random.nextInt(xpMax - xpMin + 1);
    }

    /** Apply a move to pos in-place; returns false and leaves pos untouched if any plate hits the wall. */
    public boolean tryMove(int[] pos, int plate, int dir) {
        int[] next = pos.clone();
        for (int j = 0; j < next.length; j++) {
            next[j] += links[plate][j] * dir;
            if (Math.abs(next[j]) > MAX_POS) return false;
        }
        System.arraycopy(next, 0, pos, 0, pos.length);
        return true;
    }

    public boolean isSolved(int[] pos) {
        for (int p : pos) if (p != 0) return false;
        return true;
    }

    private static final int BASE = 2 * MAX_POS + 1;

    private static int encode(int[] pos) {
        int code = 0;
        for (int p : pos) code = code * BASE + (p + MAX_POS);
        return code;
    }

    private static void decode(int code, int[] out) {
        for (int i = out.length - 1; i >= 0; i--) {
            out[i] = code % BASE - MAX_POS;
            code /= BASE;
        }
    }

    /**
     * BFS from the solved state. Every move is reversible, so the recorded distance of a
     * state is exactly the minimum number of moves needed to solve a lock starting there.
     */
    private int[] distancesFromSolved() {
        int n = start.length;
        int total = 1;
        for (int i = 0; i < n; i++) total *= BASE;

        int[] dist = new int[total];
        Arrays.fill(dist, -1);
        int[] queue = new int[total];
        int head = 0, tail = 0;
        int goal = encode(new int[n]);

        queue[tail++] = goal;
        dist[goal] = 0;

        int[] cur = new int[n];
        int[] next = new int[n];
        while (head < tail) {
            int code = queue[head++];
            int d = dist[code];
            decode(code, cur);
            for (int plate = 0; plate < n; plate++) {
                for (int dir = -1; dir <= 1; dir += 2) {
                    System.arraycopy(cur, 0, next, 0, n);
                    if (!tryMove(next, plate, dir)) continue;
                    int nextCode = encode(next);
                    if (dist[nextCode] != -1) continue;
                    dist[nextCode] = d + 1;
                    queue[tail++] = nextCode;
                }
            }
        }
        return dist;
    }

    /** Minimum moves from the start positions to the solved state, or -1 if unsolvable. */
    public int minMovesToSolve() {
        return distancesFromSolved()[encode(start)];
    }

    public boolean solvable() {
        return minMovesToSolve() >= 0;
    }

    /**
     * Visit every reachable state with its distance from the solved state. The array is
     * reused between calls to the visitor: copy it if you need to keep a state.
     */
    public void forEachReachableState(ObjIntConsumer<int[]> visitor) {
        int[] dist = distancesFromSolved();
        int[] pos = new int[start.length];
        for (int code = 0; code < dist.length; code++) {
            if (dist[code] < 0) continue;
            decode(code, pos);
            visitor.accept(pos, dist[code]);
        }
    }

    /** Variant with skill-removed links; only removals that keep the lock solvable are applied. */
    public LockpickProfile withRemovedLinks(int count) {
        if (count <= 0) return this;
        return removedCache.computeIfAbsent(count, this::computeRemoved);
    }

    private LockpickProfile computeRemoved(int count) {
        List<int[]> candidates = new ArrayList<>();
        for (int i = 0; i < links.length; i++) {
            for (int j = 0; j < links.length; j++) {
                if (i != j && links[i][j] != 0) candidates.add(new int[] {i, j});
            }
        }
        int[][] work = new int[links.length][];
        for (int i = 0; i < links.length; i++) work[i] = links[i].clone();

        for (int take = Math.min(count, candidates.size()); take >= 1; take--) {
            LockpickProfile found = searchRemoval(candidates, take, 0, work);
            if (found != null) return found;
        }
        return this;
    }

    @Nullable
    private LockpickProfile searchRemoval(List<int[]> candidates, int take, int from, int[][] work) {
        if (take == 0) {
            LockpickProfile candidate = withLinks(work);
            return candidate.solvable() ? candidate : null;
        }
        for (int k = from; k <= candidates.size() - take; k++) {
            int[] c = candidates.get(k);
            int old = work[c[0]][c[1]];
            work[c[0]][c[1]] = 0;
            LockpickProfile result = searchRemoval(candidates, take - 1, k + 1, work);
            work[c[0]][c[1]] = old;
            if (result != null) return result;
        }
        return null;
    }

    public static LockpickProfile fromJson(JsonObject json) {
        JsonArray startArr = GsonHelper.getAsJsonArray(json, "start");
        int n = startArr.size();
        int[] start = new int[n];
        for (int i = 0; i < n; i++) start[i] = startArr.get(i).getAsInt();

        Builder builder = builder(n).start(start);
        if (json.has("links")) {
            JsonObject links = GsonHelper.getAsJsonObject(json, "links");
            for (Map.Entry<String, JsonElement> from : links.entrySet()) {
                int f = Integer.parseInt(from.getKey());
                for (Map.Entry<String, JsonElement> to : from.getValue().getAsJsonObject().entrySet()) {
                    builder.link(f, Integer.parseInt(to.getKey()), to.getValue().getAsInt());
                }
            }
        }
        builder.mode(LootMode.parse(GsonHelper.getAsString(json, "mode", "personal"), LootMode.PERSONAL));
        if (json.has("loot_table")) {
            builder.lootTable(ResourceLocation.parse(GsonHelper.getAsString(json, "loot_table")));
        }
        if (json.has("loot")) {
            for (JsonElement el : GsonHelper.getAsJsonArray(json, "loot")) {
                ItemStack stack = ItemStack.CODEC.parse(JsonOps.INSTANCE, el).getOrThrow(IllegalArgumentException::new);
                JsonObject obj = el.getAsJsonObject();
                builder.loot(stack, obj.has("slot") ? obj.get("slot").getAsInt() : -1);
            }
        }
        builder.lootRolls(GsonHelper.getAsInt(json, "loot_rolls", 1));
        builder.luckBonus(GsonHelper.getAsFloat(json, "luck_bonus", 0f));
        if (json.has("xp")) {
            JsonElement xp = json.get("xp");
            if (xp.isJsonObject()) {
                int min = GsonHelper.getAsInt(xp.getAsJsonObject(), "min", 0);
                builder.xp(min, GsonHelper.getAsInt(xp.getAsJsonObject(), "max", min));
            } else {
                builder.xp(xp.getAsInt(), xp.getAsInt());
            }
        }
        return builder.build();
    }

    /** JSON form for saved/exported profiles, including fixed loot with slot positions. */
    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        JsonArray arr = new JsonArray();
        for (int p : start) arr.add(p);
        json.add("start", arr);
        JsonObject linksObj = new JsonObject();
        for (int i = 0; i < links.length; i++) {
            boolean has = false;
            JsonObject row = new JsonObject();
            for (int j = 0; j < links[i].length; j++) {
                if (links[i][j] != 0) { row.addProperty(String.valueOf(j), links[i][j]); has = true; }
            }
            if (has) linksObj.add(String.valueOf(i), row);
        }
        json.add("links", linksObj);
        json.addProperty("mode", mode.name().toLowerCase(java.util.Locale.ROOT));
        if (lootTable != null) json.addProperty("loot_table", lootTable.toString());
        if (!loot.isEmpty()) {
            JsonArray lootArr = new JsonArray();
            for (LootEntry entry : loot) {
                JsonObject el = ItemStack.CODEC.encodeStart(JsonOps.INSTANCE, entry.stack())
                    .getOrThrow(IllegalArgumentException::new).getAsJsonObject();
                el.addProperty("slot", entry.slot());
                lootArr.add(el);
            }
            json.add("loot", lootArr);
        }
        json.addProperty("loot_rolls", lootRolls);
        json.addProperty("luck_bonus", luckBonus);
        if (xpMin != 0 || xpMax != 0) {
            JsonObject xp = new JsonObject();
            xp.addProperty("min", xpMin);
            xp.addProperty("max", xpMax);
            json.add("xp", xp);
        }
        return json;
    }

    /** NBT form sent to the client and used for inline (generated) profiles. Fixed loot is not serialized. */
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Start", start);
        ListTag list = new ListTag();
        for (int[] row : links) list.add(new IntArrayTag(row));
        tag.put("Links", list);
        tag.putString("Mode", mode.name());
        if (lootTable != null) tag.putString("LootTable", lootTable.toString());
        tag.putInt("LootRolls", lootRolls);
        tag.putFloat("LuckBonus", luckBonus);
        tag.putInt("XpMin", xpMin);
        tag.putInt("XpMax", xpMax);
        return tag;
    }

    /** @return profile, or null when the NBT is malformed */
    @Nullable
    public static LockpickProfile load(CompoundTag tag) {
        int[] start = tag.getIntArray("Start");
        int n = start.length;
        if (n < 2 || n > 8) return null;
        for (int p : start) if (Math.abs(p) > MAX_POS) return null;

        ListTag list = tag.getList("Links", Tag.TAG_INT_ARRAY);
        if (list.size() != n) return null;
        int[][] links = new int[n][];
        for (int i = 0; i < n; i++) {
            links[i] = list.getIntArray(i);
            if (links[i].length != n) return null;
        }
        ResourceLocation table = tag.contains("LootTable", Tag.TAG_STRING)
            ? ResourceLocation.tryParse(tag.getString("LootTable")) : null;
        return new LockpickProfile(start, links,
            LootMode.parse(tag.getString("Mode"), LootMode.PERSONAL), table, List.of(),
            tag.contains("LootRolls") ? tag.getInt("LootRolls") : 1,
            tag.getFloat("LuckBonus"), tag.getInt("XpMin"), tag.getInt("XpMax"));
    }

    public static Builder builder(int plates) {
        return new Builder(plates);
    }

    public static final class Builder {
        private final int n;
        private int[] start;
        private final int[][] links;
        private LootMode mode = LootMode.PERSONAL;
        private ResourceLocation lootTable;
        private final List<LootEntry> loot = new ArrayList<>();
        private int lootRolls = 1;
        private float luckBonus = 0f;
        private int xpMin = 0;
        private int xpMax = 0;

        private Builder(int n) {
            if (n < 2 || n > 8) throw new IllegalArgumentException("plates must be 2..8, got " + n);
            this.n = n;
            this.links = new int[n][n];
            for (int i = 0; i < n; i++) links[i][i] = 1;
        }

        public Builder start(int... positions) {
            if (positions.length != n) throw new IllegalArgumentException("need " + n + " positions");
            this.start = positions.clone();
            return this;
        }

        /** When the player moves "from" by +1, plate "to" moves by factor (may be negative). */
        public Builder link(int from, int to, int factor) {
            links[from][to] = factor;
            return this;
        }

        public Builder mode(LootMode mode) {
            this.mode = mode;
            return this;
        }

        public Builder lootTable(ResourceLocation id) {
            this.lootTable = id;
            return this;
        }

        public Builder loot(ItemStack stack, int slot) {
            loot.add(new LootEntry(stack, slot));
            return this;
        }

        public Builder lootRolls(int rolls) {
            this.lootRolls = rolls;
            return this;
        }

        public Builder luckBonus(float luck) {
            this.luckBonus = luck;
            return this;
        }

        public Builder xp(int min, int max) {
            this.xpMin = min;
            this.xpMax = max;
            return this;
        }

        public LockpickProfile build() {
            if (start == null) throw new IllegalStateException("start positions not set");
            for (int p : start) {
                if (Math.abs(p) > MAX_POS) throw new IllegalArgumentException("start position out of range: " + p);
            }
            return new LockpickProfile(start, links, mode, lootTable, loot, lootRolls, luckBonus, xpMin, xpMax);
        }
    }
}
