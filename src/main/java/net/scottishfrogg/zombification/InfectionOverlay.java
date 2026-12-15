package net.scottishfrogg.zombification;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public class InfectionOverlay {
    private static final ResourceLocation HEALTHY = new ResourceLocation(Zombification.MOD_ID, "textures/healthy.png");
    private static final ResourceLocation[] STAGES = new ResourceLocation[11];
    private static final int WIDTH = 112;
    private static final int HEIGHT = 32;
    static {
        for (int stage = 0; stage < STAGES.length; stage++) STAGES[stage] = new ResourceLocation(Zombification.MOD_ID, "textures/stage_" + stage + ".png");
    }
    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, screenWidth, screenHeight) -> {
        Minecraft minecraft = Minecraft.getInstance();
        if (!ClientData.isHudVisible() || minecraft.options.hideGui || minecraft.player == null || minecraft.player.isSpectator()) return;
        int stage = ClientData.getForm(minecraft.player.getId()) != Form.HUMAN ? STAGES.length - 1 : ClientData.getStage();
        ResourceLocation texture = stage < 0 ? HEALTHY : STAGES[Math.min(stage, STAGES.length - 1)];
        int x = (screenWidth - WIDTH) / 2;
        int y = screenHeight - 116;
        graphics.blit(texture, x, y, 0.0F, 0.0F, WIDTH, HEIGHT, WIDTH, HEIGHT);
        int seconds = ClientData.getCureSeconds();
        if (seconds < 0) return;
        Component countdown = Component.translatable("hud.zombification.cure_countdown", String.format("%d:%02d", seconds / 60, seconds % 60));
        graphics.drawCenteredString(minecraft.font, countdown, screenWidth / 2, y + HEIGHT + 2, 0xFFFFFF);
    };
}
