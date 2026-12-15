package net.scottishfrogg.zombification;

import java.util.HashMap;
import java.util.Map;

public class ClientData {
    private static final Map<Integer, Form> FORMS = new HashMap<>();
    private static int flags;
    private static int cureSeconds = -1;
    private static int stage = -1;
    private static boolean hudVisible = false;
    public static void setForm(int entityId, Form form, int syncFlags) {
        FORMS.put(entityId, form);
        flags = syncFlags;
    }
    public static Form getForm(int entityId) {
        return FORMS.getOrDefault(entityId, Form.HUMAN);
    }
    public static boolean feature(TrueUndeadFeature feature) {
        return (flags & (1 << (feature.ordinal() + 1))) != 0;
    }
    public static void setStatus(int seconds, int infectionStage) {
        cureSeconds = seconds;
        stage = infectionStage;
    }
    public static int getCureSeconds() {
        return cureSeconds;
    }
    public static int getStage() {
        return stage;
    }
    public static boolean isHudVisible() {
        return hudVisible;
    }
    public static void toggleHud() {
        hudVisible = !hudVisible;
    }
    public static void clear() {
        FORMS.clear();
        flags = 0;
        cureSeconds = -1;
        stage = -1;
    }
}
