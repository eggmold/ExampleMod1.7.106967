package com.example.herocasino;

import cpw.mods.fml.client.registry.ClientRegistry;
import net.minecraft.item.Item;
import net.minecraftforge.client.MinecraftForgeClient;

public class ClientProxy extends CommonProxy {
    @Override
    public void init() {
        CasinoModel.init();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityCasino.class, new RenderCasinoTile());
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(HeroCasino.casino), new RenderCasinoItem());
    }
}
