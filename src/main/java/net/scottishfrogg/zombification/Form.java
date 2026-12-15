package net.scottishfrogg.zombification;

public enum Form {
    HUMAN,
    ZOMBIE,
    SKELETON;
    public static Form byId(int id) {
        return id >= 0 && id < values().length ? values()[id] : HUMAN;
    }
}
