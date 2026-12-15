package net.scottishfrogg.zombification;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public class CurePacket {
    private final int seconds;
    private final int stage;
    public CurePacket(int seconds, int stage) {
        this.seconds = seconds;
        this.stage = stage;
    }
    public CurePacket(FriendlyByteBuf buf) {
        this(buf.readInt(), buf.readInt());
    }
    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(this.seconds);
        buf.writeInt(this.stage);
    }
    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.setStatus(this.seconds, this.stage));
        context.get().setPacketHandled(true);
    }
}
