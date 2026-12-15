package net.scottishfrogg.zombification;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {
    private static final String VERSION = "3";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(new ResourceLocation(Zombification.MOD_ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);
    public static void register() {
        CHANNEL.messageBuilder(FormPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT).encoder(FormPacket::encode).decoder(FormPacket::new).consumerMainThread(FormPacket::handle).add();
        CHANNEL.messageBuilder(CurePacket.class, 1, NetworkDirection.PLAY_TO_CLIENT).encoder(CurePacket::encode).decoder(CurePacket::new).consumerMainThread(CurePacket::handle).add();
    }
    private static FormPacket formPacket(ServerPlayer player) {
        return new FormPacket(player.getId(), ZombieData.getForm(player), ZombificationConfig.syncFlags());
    }
    public static void syncForm(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), formPacket(player));
    }
    public static void sendFormTo(ServerPlayer target, ServerPlayer receiver) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> receiver), formPacket(target));
    }
    public static void sendStatus(ServerPlayer player, int seconds) {
        int stage = ZombieData.isInfected(player) ? ZombieData.getStage(player) : -1;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new CurePacket(seconds, stage));
    }
}
