package net.scottishfrogg.zombification;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Zombification.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    public static final KeyMapping TOGGLE_HUD = new KeyMapping("key.zombification.toggle_hud", InputConstants.Type.KEYSYM, InputConstants.KEY_H, "key.categories.zombification");
    public static UndeadPlayerRenderer zombieRenderer;
    public static UndeadPlayerRenderer skeletonRenderer;
    public static void registerConfigScreen() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class, () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new ZombificationConfigScreen(parent)));
    }
    @SubscribeEvent
    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        zombieRenderer = new UndeadPlayerRenderer(event.getContext(), Form.ZOMBIE);
        skeletonRenderer = new UndeadPlayerRenderer(event.getContext(), Form.SKELETON);
    }
    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("infection", InfectionOverlay.OVERLAY);
    }
    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_HUD);
    }
}
