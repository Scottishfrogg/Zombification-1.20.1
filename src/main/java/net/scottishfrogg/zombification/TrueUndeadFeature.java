package net.scottishfrogg.zombification;

import java.util.Locale;

public enum TrueUndeadFeature {
    MONSTERS_IGNORE("monstersIgnore", "Hostile monsters ignore undead players unless attacked"),
    GOLEMS_ATTACK("golemsAttack", "Iron golems attack undead players"),
    VILLAGERS_FLEE("villagersFlee", "Villagers run away from zombie players"),
    NO_TRADING("noTrading", "Undead players cannot trade with villagers or wandering traders"),
    NO_SLEEPING("noSleeping", "Undead players cannot sleep, but beds still set their spawn"),
    ZOMBIE_DIET("zombieDiet", "Zombies can only eat raw meat and fish plus golden apples, and never get Hunger"),
    SKELETON_DIET("skeletonDiet", "Skeletons can only eat apples"),
    SKELETON_NO_HUNGER("skeletonNoHunger", "Skeletons have no hunger bar, can sprint forever and do not heal naturally"),
    BONE_HEALING("boneHealing", "Skeletons heal half a heart by right clicking with a bone");
    private final String configName;
    private final String description;
    TrueUndeadFeature(String configName, String description) {
        this.configName = configName;
        this.description = description;
    }
    public String configName() {
        return this.configName;
    }
    public String description() {
        return this.description;
    }
    public String translationKey() {
        return "config.zombification.true_undead." + this.name().toLowerCase(Locale.ROOT);
    }
}
