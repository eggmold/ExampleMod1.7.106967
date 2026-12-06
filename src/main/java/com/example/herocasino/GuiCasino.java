package com.example.herocasino;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

@SideOnly(Side.CLIENT)
public class GuiCasino extends GuiContainer {
    private static final int REEL_X = 48, REEL_Y = 20, REEL_W = 22, REEL_H = 26, REEL_STEP = 24;

    private final TileEntityCasino te;
    private int seenSpin;
    private int anim = 100;
    private final ItemStack[] symbols = new ItemStack[5];

    public GuiCasino(InventoryPlayer inv, TileEntityCasino te) {
        super(new ContainerCasino(inv, te));
        this.te = te;
        this.xSize = 176;
        this.ySize = 186;
        this.seenSpin = te.spinId;
    }

    @Override
    public void initGui() {
        super.initGui();
        buttonList.add(new GuiButton(0, guiLeft + 48, guiTop + 52, 48, 18, "SPIN"));
        buttonList.add(new GuiButton(1, guiLeft + 98, guiTop + 52, 20, 18, "x" + CasinoConfig.maxMultiSpin));
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        int spins = (b.id == 1 || isShiftKeyDown()) ? CasinoConfig.maxMultiSpin : 1;
        HeroCasino.network.sendToServer(new MessageSpin(te.xCoord, te.yCoord, te.zCoord, spins));
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (te.spinId != seenSpin) {
            seenSpin = te.spinId;
            anim = 0;
        }
        if (anim < 100) anim++;
        boolean ready = mc.theWorld.getTotalWorldTime() >= te.cooldownEnd;
        for (Object o : buttonList) ((GuiButton) o).enabled = ready;
    }

    private ItemStack symbol(int id) {
        if (symbols[id] == null) {
            Item it;
            switch (id) {
                case 0: it = HeroCasino.getShell(); if (it == null) it = Items.iron_ingot; break;
                case 1: it = Items.gold_ingot; break;
                case 2: it = HeroCasino.getIridescent(); if (it == null) it = Items.glowstone_dust; break;
                case 3: it = Items.diamond; break;
                default: it = Items.nether_star; break;
            }
            symbols[id] = new ItemStack(it);
        }
        return symbols[id];
    }

    private int reelSymbol(int i) {
        int stopAt = 10 + i * 6;
        if (anim >= stopAt) return te.reels[i];
        return ((anim / 2) + i * 3) % 5;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mx, int my) {
        int l = guiLeft, t = guiTop;
        drawRect(l, t, l + xSize, t + ySize, 0xFFFFD700);
        drawRect(l + 1, t + 1, l + xSize - 1, t + ySize - 1, 0xFF0B0B1A);
        drawRect(l + 3, t + 3, l + xSize - 3, t + ySize - 3, 0xFF16213E);
        drawRect(l + 3, t + 3, l + xSize - 3, t + 4, 0xFF00E5FF); // neon strip

        for (Object o : inventorySlots.inventorySlots) {
            Slot s = (Slot) o;
            drawRect(l + s.xDisplayPosition - 1, t + s.yDisplayPosition - 1,
                    l + s.xDisplayPosition + 17, t + s.yDisplayPosition + 17, 0xFF0A0A14);
        }

        for (int i = 0; i < 3; i++) {
            int x = l + REEL_X + i * REEL_STEP, y = t + REEL_Y;
            drawRect(x - 1, y - 1, x + REEL_W + 1, y + REEL_H + 1, 0xFFFF2BD6);
            drawRect(x, y, x + REEL_W, y + REEL_H, 0xFF05050A);
        }

        GL11.glPushMatrix();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        RenderHelper.enableGUIStandardItemLighting();
        for (int i = 0; i < 3; i++) {
            int x = l + REEL_X + i * REEL_STEP + 3, y = t + REEL_Y + 5;
            itemRender.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), symbol(reelSymbol(i)), x, y);
        }
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
        GL11.glColor4f(1F, 1F, 1F, 1F);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        fontRendererObj.drawString("Hero Casino", 8, 6, 0xFFD700);
        fontRendererObj.drawString("Bet", 18, 17, 0xA0A0C0);
        fontRendererObj.drawString("Power", 12, 46, 0xA0A0C0);
        fontRendererObj.drawString("Prizes", 134, 12, 0xA0A0C0);

        fontRendererObj.drawString("JACKPOT: " + te.jackpot + " shells", 48, 74, 0xFFD700);

        String status;
        int color = 0xFFFFFF;
        long left = te.cooldownEnd - mc.theWorld.getTotalWorldTime();
        if (anim < 30) {
            status = "Spinning...";
            color = 0x00E5FF;
        } else if (te.spinId == 0) {
            status = "Insert a bet and pull the lever!";
        } else if (te.lastType == TileEntityCasino.JACKPOT) {
            status = "JACKPOT! +" + te.lastShells + " shells, +" + te.lastIri + " Iri. Gold, +" + te.lastXp + " levels";
            color = 0xFFD700;
        } else if (te.lastShells > 0 || te.lastIri > 0 || te.lastXp > 0) {
            status = (te.lastSpins > 1 ? te.lastSpins + " spins: " : "Win! ") + "+" + te.lastShells + " shells"
                    + (te.lastIri > 0 ? ", +" + te.lastIri + " Iri. Gold" : "")
                    + (te.lastXp > 0 ? ", +" + te.lastXp + " levels" : "");
            color = 0x55FF55;
        } else {
            status = "Creetle escapes! No luck.";
            color = 0xFF5555;
        }
        if (anim >= 30 && left > 0) status += "  (" + ((left + 19) / 20) + "s)";
        fontRendererObj.drawString(status, 8, 86, color);

        fontRendererObj.drawString("Inventory", 8, 96, 0x909090);
    }
}
