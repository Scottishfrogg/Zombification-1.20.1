package net.scottishfrogg.zombification;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Zombification.MOD_ID, value = Dist.CLIENT)
public class ClientEvents {
    private static UndeadPlayerRenderer rendererFor(Player player) {
        return switch (ClientData.getForm(player.getId())) {
            case ZOMBIE -> ClientSetup.zombieRenderer;
            case SKELETON -> ClientSetup.skeletonRenderer;
            case HUMAN -> null;
        };
    }
    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player)) return;
        UndeadPlayerRenderer renderer = rendererFor(player);
        if (renderer == null) return;
        event.setCanceled(true);
        float partialTick = event.getPartialTick();
        float yaw = Mth.lerp(partialTick, player.yRotO, player.getYRot());
        renderer.render(player, yaw, partialTick, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }
    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        UndeadPlayerRenderer renderer = rendererFor(event.getPlayer());
        if (renderer == null) return;
        event.setCanceled(true);
        renderer.renderArm(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), event.getPlayer(), event.getArm());
    }
    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.FOOD_LEVEL.id())) return;
        Player player = Minecraft.getInstance().player;
        if (player != null && ClientData.feature(TrueUndeadFeature.SKELETON_NO_HUNGER) && ClientData.getForm(player.getId()) == Form.SKELETON) event.setCanceled(true);
    }
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        while (ClientSetup.TOGGLE_HUD.consumeClick()) ClientData.toggleHud();
    }
    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientData.clear();
    }
}
