package com.example.herocasino;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

public class MessageSpin implements IMessage {
    public int x, y, z, spins;

    public MessageSpin() {}

    public MessageSpin(int x, int y, int z, int spins) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.spins = spins;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        x = buf.readInt();
        y = buf.readInt();
        z = buf.readInt();
        spins = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(x);
        buf.writeInt(y);
        buf.writeInt(z);
        buf.writeInt(spins);
    }

    public static class Handler implements IMessageHandler<MessageSpin, IMessage> {
        @Override
        public IMessage onMessage(final MessageSpin m, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            HeroCasino.queue.add(new Runnable() {
                public void run() {
                    World w = player.worldObj;
                    if (player.getDistanceSq(m.x + 0.5, m.y + 0.5, m.z + 0.5) > 64.0) return;
                    if (!w.blockExists(m.x, m.y, m.z)) return;
                    TileEntity te = w.getTileEntity(m.x, m.y, m.z);
                    if (te instanceof TileEntityCasino) {
                        ((TileEntityCasino) te).trySpin(player, m.spins);
                    }
                }
            });
            return null;
        }
    }
}
