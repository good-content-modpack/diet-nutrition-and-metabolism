package com.goodcontent.nutritionandmetabolism.metabolism;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class MetabolicStateStore {
    public static final String ROOT_KEY = "nutrition_and_metabolism";
    private static final String BLACKOUT_DIMENSION = "blackout_dimension";
    private static final Map<UUID, Session> STATES = new HashMap<>();

    private MetabolicStateStore() {}

    public static MetabolicState get(Player player) {
        return session(player).state;
    }

    private static Session session(Player player) {
        return STATES.computeIfAbsent(player.getUUID(), ignored -> decode(player.getPersistentData()
                .getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT_KEY)));
    }

    /** Repairs legacy, malformed or cross-dimension anchors at the current position, never at a default zero. */
    public static boolean ensureBlackoutAnchor(ServerPlayer player) {
        Session session = session(player);
        return session.ensureAnchor(player.level().dimension().location(), player.getX(), player.getZ());
    }

    public static void save(ServerPlayer player) {
        ensureBlackoutAnchor(player);
        CompoundTag persistent = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persistent.put(ROOT_KEY, session(player).encode());
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persistent);
    }

    public static void copy(Player original, Player replacement) {
        Session copy = decode(session(original).encode());
        STATES.put(replacement.getUUID(), copy);
        if (replacement instanceof ServerPlayer serverPlayer) save(serverPlayer);
    }

    public static void reset(Player player) {
        STATES.put(player.getUUID(), new Session(new MetabolicState(), null));
        CompoundTag persistent = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persistent.remove(ROOT_KEY);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persistent);
    }

    public static void unload(Player player) {
        STATES.remove(player.getUUID());
    }

    static Session decode(CompoundTag tag) {
        MetabolicState state = MetabolicState.load(tag);
        state.mealRecoveryCooldown = readTicks(tag, "meal_recovery_cd");
        state.orchardBurstCooldown = readTicks(tag, "orchard_burst_cd");
        state.enduranceReserveTicks = readTicks(tag, "endurance_reserve_ticks");
        ResourceLocation dimension = null;
        if (state.blackout && tag.contains(BLACKOUT_DIMENSION, Tag.TAG_STRING)
                && tag.contains("blackout_x", Tag.TAG_ANY_NUMERIC) && tag.contains("blackout_z", Tag.TAG_ANY_NUMERIC)
                && validPosition(state.blackoutX, state.blackoutZ)) {
            dimension = ResourceLocation.tryParse(tag.getString(BLACKOUT_DIMENSION));
        }
        return new Session(state, dimension);
    }

    private static int readTicks(CompoundTag tag, String key) {
        return tag.contains(key, Tag.TAG_INT) ? Math.max(0, tag.getInt(key)) : 0;
    }

    private static boolean validPosition(double x, double z) {
        return Math.abs(x) < 30_000_000 && Math.abs(z) < 30_000_000;
    }

    // Store-owned schema keeps the existing MetabolicState provider ABI and historical pins unchanged.
    static final class Session {
        final MetabolicState state;
        private ResourceLocation dimension;

        Session(MetabolicState state, ResourceLocation dimension) {
            this.state = state;
            this.dimension = dimension;
        }

        boolean ensureAnchor(ResourceLocation level, double x, double z) {
            if (!state.blackout) { dimension = null; return false; }
            if (level.equals(dimension) && validPosition(state.blackoutX, state.blackoutZ)) return true;
            if (!validPosition(x, z)) { dimension = null; return false; }
            state.blackoutX = x;
            state.blackoutZ = z;
            dimension = level;
            return true;
        }

        CompoundTag encode() {
            CompoundTag tag = state.save();
            if (state.blackout && dimension != null && validPosition(state.blackoutX, state.blackoutZ)) {
                tag.putString(BLACKOUT_DIMENSION, dimension.toString());
            } else {
                tag.remove("blackout_x");
                tag.remove("blackout_y");
                tag.remove("blackout_z");
            }
            tag.putInt("meal_recovery_cd", state.mealRecoveryCooldown);
            tag.putInt("orchard_burst_cd", state.orchardBurstCooldown);
            tag.putInt("endurance_reserve_ticks", state.enduranceReserveTicks);
            return tag;
        }
    }
}
