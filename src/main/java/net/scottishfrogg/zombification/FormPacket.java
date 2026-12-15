package net.scottishfrogg.zombification;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public class FormPacket {
    private final int entityId;
    private final Form form;
    private final int flags;
    public FormPacket(int entityId, Form form, int flags) {
        this.entityId = entityId;
        this.form = form;
        this.flags = flags;
    }
    public FormPacket(FriendlyByteBuf buf) {
        this(buf.readInt(), buf.readEnum(Form.class), buf.readInt());
    }
    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(this.entityId);
        buf.writeEnum(this.form);
        buf.writeInt(this.flags);
    }
    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientData.setForm(this.entityId, this.form, this.flags));
        context.get().setPacketHandled(true);
    }
}
