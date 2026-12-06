package com.example.herocasino;

import java.io.File;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

@Mod(modid = HeroCasino.MODID, name = "Hero Casino", version = "1.0.0", dependencies = "after:fiskheroes")
public class HeroCasino {
    public static final String MODID = "herocasino";

    @Mod.Instance(MODID)
    public static HeroCasino instance;

    @cpw.mods.fml.common.SidedProxy(clientSide = "com.example.herocasino.ClientProxy", serverSide = "com.example.herocasino.CommonProxy")
    public static CommonProxy proxy;

    public static SimpleNetworkWrapper network;
    public static Block casino;

    /** Network handlers run on the netty thread; work is queued and run on the server thread. */
    public static final Queue<Runnable> queue = new ConcurrentLinkedQueue<Runnable>();

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        CasinoConfig.load(new File(e.getModConfigurationDirectory(), "herocasino.cfg"));

        casino = new BlockCasino();
        GameRegistry.registerBlock(casino, "casino");
        GameRegistry.registerTileEntity(TileEntityCasino.class, MODID + ":casino");

        network = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        network.registerMessage(MessageSpin.Handler.class, MessageSpin.class, 0, Side.SERVER);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new GuiHandler());
        proxy.init();
        FMLCommonHandler.instance().bus().register(this);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent e) {
        Object center = Items.diamond;
        if (CasinoConfig.craftWithIridescentGold) {
            Item iri = getIridescent();
            if (iri != null) center = iri;
            else System.out.println("[HeroCasino] Iridescent Gold not found; recipe falls back to a Diamond.");
        }
        GameRegistry.addRecipe(new ItemStack(casino),
                "GDG",
                "IRI",
                "IBI",
                'G', Items.gold_ingot,
                'D', center,
                'I', Items.iron_ingot,
                'R', Blocks.redstone_block,
                'B', Blocks.iron_block);

        System.out.println("[HeroCasino] Creetle Shell item: " + getShell() + ", Iridescent Gold item: " + getIridescent());
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent e) {
        e.registerServerCommand(new CommandCasino());
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Runnable r;
        while ((r = queue.poll()) != null) r.run();
    }

    // ---- Fisk's Superheroes item lookup ----

    public static Item getShell() {
        return resolve(CasinoConfig.shellItem, "creetle", "shell");
    }

    public static Item getIridescent() {
        return resolve(CasinoConfig.iridescentItem, "iridescent");
    }

    /** Tries the configured name, then scans fiskheroes:* for a name containing all keywords. */
    public static Item resolve(String configured, String... keywords) {
        Object o = Item.itemRegistry.getObject(configured);
        if (o instanceof Item) return (Item) o;
        for (Object key : Item.itemRegistry.getKeys()) {
            String k = String.valueOf(key);
            if (!k.startsWith("fiskheroes:")) continue;
            String l = k.toLowerCase();
            boolean all = true;
            for (String kw : keywords) if (!l.contains(kw)) all = false;
            if (all) return (Item) Item.itemRegistry.getObject(k);
        }
        return null;
    }
}
