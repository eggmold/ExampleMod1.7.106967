package com.example.herocasino;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public enum Tier {
    IRON(0, "Iron Ingot"), GOLD(1, "Gold Ingot"), DIAMOND(2, "Diamond");

    public final int idx;
    public final String label;

    Tier(int idx, String label) {
        this.idx = idx;
        this.label = label;
    }

    public Item item() {
        switch (this) {
            case IRON: return Items.iron_ingot;
            case GOLD: return Items.gold_ingot;
            default: return Items.diamond;
        }
    }

    public static Tier of(ItemStack s) {
        if (s == null) return null;
        Item i = s.getItem();
        if (i == Items.iron_ingot) return IRON;
        if (i == Items.gold_ingot) return GOLD;
        if (i == Items.diamond) return DIAMOND;
        return null;
    }
}
