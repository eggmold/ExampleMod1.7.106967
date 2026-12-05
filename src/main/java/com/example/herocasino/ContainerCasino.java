package com.example.herocasino;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ContainerCasino extends Container {
    public final TileEntityCasino te;

    public ContainerCasino(InventoryPlayer inv, final TileEntityCasino te) {
        this.te = te;

        // 0: bet, 1: power
        addSlotToContainer(new Slot(te, TileEntityCasino.SLOT_BET, 17, 28) {
            public boolean isItemValid(ItemStack s) {
                return te.isItemValidForSlot(TileEntityCasino.SLOT_BET, s);
            }
        });
        addSlotToContainer(new Slot(te, TileEntityCasino.SLOT_POWER, 17, 57) {
            public boolean isItemValid(ItemStack s) {
                return te.isItemValidForSlot(TileEntityCasino.SLOT_POWER, s);
            }
        });
        // 2-5: prizes (take only)
        int[][] pos = { { 134, 22 }, { 152, 22 }, { 134, 40 }, { 152, 40 } };
        for (int i = 0; i < 4; i++) {
            addSlotToContainer(new Slot(te, TileEntityCasino.FIRST_OUT + i, pos[i][0], pos[i][1]) {
                public boolean isItemValid(ItemStack s) {
                    return false;
                }
            });
        }
        // 6-32 inventory, 33-41 hotbar
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlotToContainer(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 106 + r * 18));
        for (int c = 0; c < 9; c++)
            addSlotToContainer(new Slot(inv, c, 8 + c * 18, 164));
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        return te.isUseableByPlayer(p);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int idx) {
        ItemStack copy = null;
        Slot slot = (Slot) inventorySlots.get(idx);
        if (slot != null && slot.getHasStack()) {
            ItemStack st = slot.getStack();
            copy = st.copy();
            if (idx < 6) {
                if (!mergeItemStack(st, 6, 42, true)) return null;
            } else if (te.isItemValidForSlot(TileEntityCasino.SLOT_BET, st)) {
                if (!mergeItemStack(st, 0, 1, false)) return null;
            } else if (te.isItemValidForSlot(TileEntityCasino.SLOT_POWER, st)) {
                if (!mergeItemStack(st, 1, 2, false)) return null;
            } else if (idx < 33) {
                if (!mergeItemStack(st, 33, 42, false)) return null;
            } else if (!mergeItemStack(st, 6, 33, false)) {
                return null;
            }
            if (st.stackSize == 0) slot.putStack(null);
            else slot.onSlotChanged();
            if (st.stackSize == copy.stackSize) return null;
            slot.onPickupFromSlot(p, st);
        }
        return copy;
    }
}
