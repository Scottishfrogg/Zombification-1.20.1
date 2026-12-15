package net.scottishfrogg.zombification;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

public class ZombieData {
    private static final String KEY = "zombification";
    private static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag data = persisted.getCompound(KEY);
        persisted.put(KEY, data);
        root.put(Player.PERSISTED_NBT_TAG, persisted);
        return data;
    }
    public static Form getForm(Player player) {
        return Form.byId(data(player).getInt("Form"));
    }
    public static void setForm(Player player, Form form) {
        data(player).putInt("Form", form.ordinal());
    }
    public static boolean isInitialized(Player player) {
        return data(player).getBoolean("Initialized");
    }
    public static void setInitialized(Player player) {
        data(player).putBoolean("Initialized", true);
    }
    public static boolean isCuring(Player player) {
        return data(player).getBoolean("Curing");
    }
    public static void setCuring(Player player, boolean curing) {
        data(player).putBoolean("Curing", curing);
    }
    public static double getProgress(Player player) {
        return data(player).getDouble("Progress");
    }
    public static void setProgress(Player player, double progress) {
        data(player).putDouble("Progress", progress);
    }
    public static int getBars(Player player) {
        return data(player).getInt("Bars");
    }
    public static void setBars(Player player, int bars) {
        data(player).putInt("Bars", bars);
    }
    public static boolean isInfected(Player player) {
        return data(player).getBoolean("Infected");
    }
    public static void setInfected(Player player, boolean infected) {
        data(player).putBoolean("Infected", infected);
    }
    public static int getStage(Player player) {
        return data(player).getInt("Stage");
    }
    public static void setStage(Player player, int stage) {
        data(player).putInt("Stage", stage);
    }
    public static boolean isRecovering(Player player) {
        return data(player).getBoolean("Recovering");
    }
    public static void setRecovering(Player player, boolean recovering) {
        data(player).putBoolean("Recovering", recovering);
    }
    public static long getLastDayTime(Player player) {
        return data(player).getLong("LastDayTime");
    }
    public static void setLastDayTime(Player player, long time) {
        data(player).putLong("LastDayTime", time);
    }
    public static void copy(Player from, Player to) {
        CompoundTag copied = data(from).copy();
        CompoundTag root = to.getPersistentData();
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        persisted.put(KEY, copied);
        root.put(Player.PERSISTED_NBT_TAG, persisted);
    }
    public static Form form(Player player) {
        return player.level().isClientSide ? ClientData.getForm(player.getId()) : getForm(player);
    }
    public static boolean feature(Player player, TrueUndeadFeature feature) {
        return player.level().isClientSide ? ClientData.feature(feature) : ZombificationConfig.enabled(feature);
    }
    public static boolean undeadFeature(Player player, TrueUndeadFeature feature) {
        return form(player) != Form.HUMAN && feature(player, feature);
    }
}
