package net.scottishfrogg.zombification;

import java.util.EnumMap;
import java.util.Map;
import net.minecraftforge.common.ForgeConfigSpec;

public class ZombificationConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.EnumValue<TurnMode> TURN_MODE;
    public static final ForgeConfigSpec.IntValue INFECTION_CHANCE;
    public static final ForgeConfigSpec.EnumValue<DeathMode> DEATH_MODE;
    public static final ForgeConfigSpec.EnumValue<Form> SPAWN_FORM;
    public static final ForgeConfigSpec.BooleanValue DISABLE_ZOMBIE_CURING;
    public static final ForgeConfigSpec.BooleanValue DISABLE_SKELETON_CURING;
    public static final ForgeConfigSpec.BooleanValue BURN_AS_HUMAN;
    public static final ForgeConfigSpec.BooleanValue BURN_WITH_HELMET;
    public static final ForgeConfigSpec.BooleanValue TRUE_UNDEAD;
    public static final Map<TrueUndeadFeature, ForgeConfigSpec.BooleanValue> TRUE_UNDEAD_FEATURES = new EnumMap<>(TrueUndeadFeature.class);
    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        TURN_MODE = builder.comment("INFECTION: zombie hits can infect you and the infection grows one stage per day, ON_DEATH: humans turn into zombies whenever they die").defineEnum("turnMode", TurnMode.INFECTION);
        INFECTION_CHANCE = builder.comment("Chance in percent that a melee hit from a zombie type mob infects you").defineInRange("infectionChance", 5, 0, 100);
        DEATH_MODE = builder.comment("NORMAL: human -> zombie -> skeleton, ZOMBIE_ONLY: never become a skeleton, SKELETON_ONLY: every death makes you a skeleton, DISABLED: dying never changes your form").defineEnum("deathMode", DeathMode.NORMAL);
        SPAWN_FORM = builder.comment("The form players start in when they first join a world").defineEnum("spawnForm", Form.HUMAN);
        DISABLE_ZOMBIE_CURING = builder.comment("Zombies can no longer be cured back into humans").define("disableZombieCuring", false);
        DISABLE_SKELETON_CURING = builder.comment("Skeletons can no longer be cured back into zombies").define("disableSkeletonCuring", false);
        BURN_AS_HUMAN = builder.comment("Humans also burn in sunlight").define("burnAsHuman", false);
        BURN_WITH_HELMET = builder.comment("Helmets no longer protect you from sunlight").define("burnWithHelmet", false);
        TRUE_UNDEAD = builder.comment("Turns on the True Undead features below").define("trueUndead", false);
        builder.push("trueUndeadFeatures");
        for (TrueUndeadFeature feature : TrueUndeadFeature.values()) TRUE_UNDEAD_FEATURES.put(feature, builder.comment(feature.description()).define(feature.configName(), true));
        builder.pop();
        SPEC = builder.build();
    }
    public static boolean curingDisabled(Form form) {
        return form == Form.ZOMBIE ? DISABLE_ZOMBIE_CURING.get() : form != Form.SKELETON || DISABLE_SKELETON_CURING.get();
    }
    public static boolean infectionMode() {
        return TURN_MODE.get() == TurnMode.INFECTION;
    }
    public static boolean enabled(TrueUndeadFeature feature) {
        return TRUE_UNDEAD.get() && TRUE_UNDEAD_FEATURES.get(feature).get();
    }
    public static int syncFlags() {
        int flags = infectionMode() ? 1 : 0;
        for (TrueUndeadFeature feature : TrueUndeadFeature.values()) {
            if (enabled(feature)) flags |= 1 << (feature.ordinal() + 1);
        }
        return flags;
    }
}
