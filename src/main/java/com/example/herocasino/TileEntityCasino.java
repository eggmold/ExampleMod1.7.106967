package com.example.herocasino;

import java.util.Random;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.WorldServer;

public class TileEntityCasino extends TileEntity implements IInventory {
    public static final int SLOT_BET = 0, SLOT_POWER = 1, FIRST_OUT = 2, OUT_COUNT = 4, SIZE = 6;

    // result types
    public static final int LOSE = 0, WIN = 1, UNCOMMON = 2, RARE = 3, JACKPOT = 4;

    private final ItemStack[] slots = new ItemStack[SIZE];
    private final Random rand = new Random();

    // synced state
    public int jackpot = CasinoConfig.jackpotSeed;
    public int spinId;
    public int[] reels = { 0, 1, 2 };
    public int lastType, lastShells, lastIri, lastSpins, lastXp;
    public long cooldownEnd;
    private NBTTagCompound daily = new NBTTagCompound();

    private static class Result {
        int type = LOSE, shells, iri, bet, xp;
        int[] reels;
    }

    // ------------------------------------------------------------------ spinning

    public void trySpin(EntityPlayerMP player, int requested) {
        if (worldObj.isRemote) return;

        Item shell = HeroCasino.getShell();
        if (shell == null) {
            tell(player, EnumChatFormatting.RED + "Creetle Shell item not found. Is Fisk's Superheroes installed? Try /herocasino items");
            return;
        }
        Item iriItem = HeroCasino.getIridescent();

        long now = worldObj.getTotalWorldTime();
        if (now < cooldownEnd) {
            tell(player, EnumChatFormatting.YELLOW + "The machine is recharging (" + ((cooldownEnd - now + 19) / 20) + "s)");
            return;
        }

        int spins = Math.max(1, Math.min(requested, CasinoConfig.maxMultiSpin));
        String stop = null;
        int done = 0, shells = 0, iri = 0, xp = 0, bestType = -1;
        int[] bestReels = null;
        boolean big = false;

        for (int n = 0; n < spins; n++) {
            Tier tier = Tier.of(slots[SLOT_BET]);
            if (tier == null) {
                stop = "Insert Iron Ingots, Gold Ingots or Diamonds to bet.";
                break;
            }
            int need = CasinoConfig.redstonePerSpin;
            if (need > 0 && (slots[SLOT_POWER] == null || slots[SLOT_POWER].stackSize < need)) {
                stop = "The machine needs Redstone to power it.";
                break;
            }
            if (tier == Tier.DIAMOND && !takeDailyDiamond(player)) {
                stop = "Daily diamond bet limit reached for this machine (" + CasinoConfig.dailyDiamondLimit + ").";
                break;
            }
            consume(SLOT_BET, 1);
            if (need > 0) consume(SLOT_POWER, need);

            Result r = roll(tier);
            if (iriItem == null && r.iri > 0) { // no Iridescent Gold available: pay shells instead
                r.shells += r.iri * 8;
                r.iri = 0;
            }
            shells += r.shells;
            iri += r.iri;
            xp += r.xp;
            if (r.bet > 0) giveItems(tier.item(), r.bet);
            done++;

            if (r.type > bestType) {
                bestType = r.type;
                bestReels = r.reels;
            }
            if (r.type == JACKPOT || r.type == RARE || r.shells >= CasinoConfig.bigWinShells) {
                big = true;
                break;
            }
        }

        if (done == 0) {
            if (stop != null) tell(player, EnumChatFormatting.RED + stop);
            return;
        }

        giveItems(shell, shells);
        if (iri > 0 && iriItem != null) giveItems(iriItem, iri);
        if (xp > 0) player.addExperienceLevel(xp);

        lastXp = xp;
        reels = bestReels;
        lastType = bestType;
        lastShells = shells;
        lastIri = iri;
        lastSpins = done;
        spinId++;
        cooldownEnd = now + (big ? CasinoConfig.bigWinCooldownTicks : CasinoConfig.spinCooldownTicks);

        effects(bestType, shells > 0 || iri > 0 || xp > 0);

        if (bestType == JACKPOT) {
            MinecraftServer.getServer().getConfigurationManager().sendChatMsg(new ChatComponentText(
                    EnumChatFormatting.GOLD + "" + EnumChatFormatting.BOLD + player.getCommandSenderName()
                            + " hit the HERO CASINO JACKPOT! (" + shells + " Creetle Shells, " + iri + " Iridescent Gold, " + xp + " XP levels)"));
        } else if (done > 1) {
            tell(player, EnumChatFormatting.AQUA + "" + done + " spins: +" + shells + " shells"
                    + (iri > 0 ? ", +" + iri + " Iridescent Gold" : "")
                    + (xp > 0 ? ", +" + xp + " XP levels" : ""));
        }
        if (stop != null) tell(player, EnumChatFormatting.RED + stop);

        markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    private Result roll(Tier t) {
        int i = t.idx;
        Result r = new Result();

        if (rand.nextDouble() < CasinoConfig.jackpotChance[i]) {
            r.type = JACKPOT;
            r.shells = jackpot;
            r.iri = CasinoConfig.jackpotIri[i];
            r.xp = CasinoConfig.jackpotXp[i];
            r.reels = new int[] { 4, 4, 4 };
            jackpot = CasinoConfig.jackpotSeed;
            return r;
        }

        if (rand.nextDouble() < CasinoConfig.winChance[i]) {
            int min = CasinoConfig.minPayout[i];
            int max = Math.max(min, CasinoConfig.maxPayout[i]);
            r.shells = min + rand.nextInt(max - min + 1);
            r.type = WIN;
            r.reels = new int[] { 0, 0, 0 };
            if (rand.nextDouble() < CasinoConfig.xpChance[i]) {
                int xmin = CasinoConfig.xpMin[i];
                int xmax = Math.max(xmin, CasinoConfig.xpMax[i]);
                r.xp = xmin + rand.nextInt(xmax - xmin + 1);
            }
            if (rand.nextDouble() < CasinoConfig.rareChance[i]) {
                r.iri = 1;
                r.type = RARE;
                r.reels = new int[] { 2, 2, 2 };
            } else if (rand.nextDouble() < 0.25) {
                r.bet = 1 + rand.nextInt(2); // a few ingots back
                r.type = UNCOMMON;
                r.reels = new int[] { 1, 1, 1 };
            }
            if (rand.nextDouble() < CasinoConfig.bonusChance[i]) {
                r.shells *= 2;
                if (r.type == WIN) r.reels = new int[] { 3, 3, 3 };
            }
            return r;
        }

        jackpot = Math.min(CasinoConfig.jackpotCap, jackpot + CasinoConfig.jackpotLoss[i]);
        int a = rand.nextInt(5), b = rand.nextInt(5), c = rand.nextInt(5);
        if (a == b && b == c) c = (c + 1) % 5;
        r.reels = new int[] { a, b, c };
        return r;
    }

    private boolean takeDailyDiamond(EntityPlayer p) {
        int limit = CasinoConfig.dailyDiamondLimit;
        if (limit <= 0) return true;
        int day = (int) (worldObj.getTotalWorldTime() / 24000L);
        String key = p.getUniqueID().toString();
        int[] d = daily.hasKey(key) ? daily.getIntArray(key) : new int[] { day, 0 };
        if (d.length < 2 || d[0] != day) d = new int[] { day, 0 };
        if (d[1] >= limit) return false;
        d[1]++;
        daily.setIntArray(key, d);
        return true;
    }

    private void effects(int type, boolean paid) {
        double x = xCoord + 0.5, y = yCoord + 1.1, z = zCoord + 0.5;
        WorldServer ws = (WorldServer) worldObj;
        if (type == JACKPOT) {
            worldObj.playSoundEffect(x, y, z, "fireworks.largeBlast", 2.0F, 1.0F);
            worldObj.playSoundEffect(x, y, z, "random.levelup", 2.0F, 1.2F);
            ws.func_147487_a("fireworksSpark", x, y, z, 60, 0.4, 0.4, 0.4, 0.15);
            ws.func_147487_a("happyVillager", x, y, z, 30, 0.5, 0.5, 0.5, 0.0);
        } else if (type == RARE) {
            worldObj.playSoundEffect(x, y, z, "random.levelup", 1.5F, 1.4F);
            ws.func_147487_a("fireworksSpark", x, y, z, 25, 0.3, 0.3, 0.3, 0.1);
        } else if (paid) {
            worldObj.playSoundEffect(x, y, z, "random.levelup", 1.0F, 1.0F);
            ws.func_147487_a("happyVillager", x, y, z, 12, 0.3, 0.3, 0.3, 0.0);
        } else { // "Creetle escapes!"
            worldObj.playSoundEffect(x, y, z, "mob.ghast.scream", 0.6F, 1.8F);
            ws.func_147487_a("smoke", x, y, z, 15, 0.3, 0.2, 0.3, 0.02);
            ws.func_147487_a("cloud", x, y, z, 8, 0.3, 0.2, 0.3, 0.05);
        }
    }

    // ------------------------------------------------------------------ item helpers

    private void consume(int slot, int n) {
        slots[slot].stackSize -= n;
        if (slots[slot].stackSize <= 0) slots[slot] = null;
    }

    private void giveItems(Item item, int count) {
        while (count > 0) {
            int n = Math.min(count, Math.max(1, item.getItemStackLimit()));
            count -= n;
            ItemStack left = insertOutput(new ItemStack(item, n));
            if (left != null) dropAbove(left);
        }
    }

    private ItemStack insertOutput(ItemStack st) {
        for (int i = FIRST_OUT; i < FIRST_OUT + OUT_COUNT; i++) {
            ItemStack c = slots[i];
            if (c == null) {
                slots[i] = st;
                return null;
            }
            if (c.isItemEqual(st) && ItemStack.areItemStackTagsEqual(c, st)) {
                int space = Math.min(c.getMaxStackSize(), getInventoryStackLimit()) - c.stackSize;
                if (space > 0) {
                    int m = Math.min(space, st.stackSize);
                    c.stackSize += m;
                    st.stackSize -= m;
                    if (st.stackSize <= 0) return null;
                }
            }
        }
        return st;
    }

    private void spawnXp(int amount) {
        while (amount > 0) {
            int split = EntityXPOrb.getXPSplit(amount);
            amount -= split;
            EntityXPOrb orb = new EntityXPOrb(worldObj, xCoord + 0.5, yCoord + 1.1, zCoord + 0.5, split);
            orb.motionX = rand.nextGaussian() * 0.08;
            orb.motionY = 0.25;
            orb.motionZ = rand.nextGaussian() * 0.08;
            worldObj.spawnEntityInWorld(orb);
        }
    }

    private void dropAbove(ItemStack st) {
        EntityItem e = new EntityItem(worldObj, xCoord + 0.5, yCoord + 1.1, zCoord + 0.5, st);
        e.motionX = rand.nextGaussian() * 0.05;
        e.motionY = 0.25;
        e.motionZ = rand.nextGaussian() * 0.05;
        worldObj.spawnEntityInWorld(e);
    }

    private void tell(EntityPlayerMP p, String msg) {
        p.addChatMessage(new ChatComponentText(msg));
    }

    // ------------------------------------------------------------------ IInventory

    @Override
    public int getSizeInventory() {
        return SIZE;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return slots[i];
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        if (slots[i] == null) return null;
        ItemStack r;
        if (slots[i].stackSize <= n) {
            r = slots[i];
            slots[i] = null;
        } else {
            r = slots[i].splitStack(n);
            if (slots[i].stackSize == 0) slots[i] = null;
        }
        markDirty();
        return r;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        slots[i] = s;
        if (s != null && s.stackSize > getInventoryStackLimit()) s.stackSize = getInventoryStackLimit();
        markDirty();
    }

    @Override
    public String getInventoryName() {
        return "container.herocasino";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer p) {
        return worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
                && p.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= 64.0;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int i, ItemStack s) {
        if (s == null) return false;
        if (i == SLOT_BET) return Tier.of(s) != null;
        if (i == SLOT_POWER) return s.getItem() == Items.redstone;
        return false;
    }

    // ------------------------------------------------------------------ NBT / sync

    private void writeState(NBTTagCompound t) {
        t.setInteger("Jackpot", jackpot);
        t.setInteger("SpinId", spinId);
        t.setIntArray("Reels", reels);
        t.setInteger("LastType", lastType);
        t.setInteger("LastShells", lastShells);
        t.setInteger("LastIri", lastIri);
        t.setInteger("LastSpins", lastSpins);
        t.setInteger("LastXp", lastXp);
        t.setLong("CooldownEnd", cooldownEnd);
    }

    private void readState(NBTTagCompound t) {
        if (t.hasKey("Jackpot")) jackpot = t.getInteger("Jackpot");
        spinId = t.getInteger("SpinId");
        int[] r = t.getIntArray("Reels");
        if (r.length == 3) reels = r;
        lastType = t.getInteger("LastType");
        lastShells = t.getInteger("LastShells");
        lastIri = t.getInteger("LastIri");
        lastSpins = t.getInteger("LastSpins");
        lastXp = t.getInteger("LastXp");
        cooldownEnd = t.getLong("CooldownEnd");
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        writeState(t);
        t.setTag("Daily", daily);
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < SIZE; i++) {
            if (slots[i] == null) continue;
            NBTTagCompound c = new NBTTagCompound();
            c.setByte("Slot", (byte) i);
            slots[i].writeToNBT(c);
            list.appendTag(c);
        }
        t.setTag("Items", list);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        readState(t);
        daily = t.hasKey("Daily") ? t.getCompoundTag("Daily") : new NBTTagCompound();
        for (int i = 0; i < SIZE; i++) slots[i] = null;
        NBTTagList list = t.getTagList("Items", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound c = list.getCompoundTagAt(i);
            int s = c.getByte("Slot") & 255;
            if (s < SIZE) slots[s] = ItemStack.loadItemStackFromNBT(c);
        }
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound t = new NBTTagCompound();
        writeState(t);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, t);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readState(pkt.func_148857_g());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord - 1, yCoord, zCoord - 1, xCoord + 2, yCoord + 3, zCoord + 2);
    }
}
