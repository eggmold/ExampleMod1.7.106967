package com.example.herocasino;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

public class CasinoConfig {
    // Item registry names (auto-detected if these are wrong)
    public static String shellItem = "fiskheroes:creetle_shell";
    public static String iridescentItem = "fiskheroes:iridescent_gold";

    public static int redstonePerSpin = 1;          // 0 = machine needs no power
    public static int maxMultiSpin = 5;
    public static int spinCooldownTicks = 10;
    public static int bigWinCooldownTicks = 200;
    public static int bigWinShells = 10;            // payout at/above this counts as a big win
    public static int dailyDiamondLimit = 32;       // per player, per machine, per MC day. 0 = unlimited
    public static int jackpotSeed = 20;
    public static int jackpotCap = 640;
    public static boolean craftWithIridescentGold = false;

    // index 0 = iron, 1 = gold, 2 = diamond
    public static double[] winChance = { 0.22, 0.33, 0.48 };
    public static int[] minPayout = { 1, 2, 4 };
    public static int[] maxPayout = { 3, 6, 12 };
    public static double[] jackpotChance = { 0.002, 0.006, 0.015 };
    public static double[] rareChance = { 0.0, 0.03, 0.12 };   // chance (on a win) of Iridescent Gold
    public static double[] bonusChance = { 0.03, 0.06, 0.10 }; // chance (on a win) of x2 bonus reel
    public static int[] jackpotLoss = { 1, 2, 4 };             // shells added to jackpot on a loss
    public static int[] jackpotIri = { 1, 3, 6 };              // Iridescent Gold added to a jackpot win
    // XP, paid in whole LEVELS
    public static double[] xpChance = { 0.25, 0.35, 0.50 };    // chance (on a win) of also winning XP
    public static int[] xpMin = { 5, 10, 20 };
    public static int[] xpMax = { 15, 30, 50 };
    public static int[] jackpotXp = { 15, 30, 50 };            // levels always paid with a jackpot

    // 3D model placement (client side). Re-read when resources reload (F3+T).
    public static double modelScale = 1.0;
    public static double modelOffsetX = 0.0, modelOffsetY = 0.0, modelOffsetZ = 0.0;
    public static double modelRotation = 0.0;   // extra rotation in degrees around the vertical axis

    private static File cfgFile;

    public static void loadModelSettings() {
        if (cfgFile == null) return;
        Configuration c = new Configuration(cfgFile);
        c.load();
        String m = "model";
        modelScale = c.get(m, "modelScale", modelScale, "Scale of casino.obj (1.0 = a block-sized model)").getDouble(modelScale);
        modelOffsetX = c.get(m, "modelOffsetX", modelOffsetX, "Shift the model sideways (in blocks)").getDouble(modelOffsetX);
        modelOffsetY = c.get(m, "modelOffsetY", modelOffsetY, "Shift the model up/down (in blocks)").getDouble(modelOffsetY);
        modelOffsetZ = c.get(m, "modelOffsetZ", modelOffsetZ, "Shift the model forward/back (in blocks)").getDouble(modelOffsetZ);
        modelRotation = c.get(m, "modelRotation", modelRotation, "Extra rotation in degrees (try 90, 180, 270 if the model faces the wrong way)").getDouble(modelRotation);
        if (c.hasChanged()) c.save();
    }

    public static void load(File file) {
        cfgFile = file;
        Configuration c = new Configuration(file);
        c.load();
        String g = "general";
        shellItem = c.get(g, "shellItem", shellItem, "Registry name of the Creetle Shell item").getString();
        iridescentItem = c.get(g, "iridescentGoldItem", iridescentItem, "Registry name of the Iridescent Gold item").getString();
        redstonePerSpin = c.get(g, "redstonePerSpin", redstonePerSpin, "Redstone dust used per spin (0 = no power needed)").getInt(redstonePerSpin);
        maxMultiSpin = Math.max(1, c.get(g, "maxMultiSpin", maxMultiSpin, "Max spins per multi-spin click").getInt(maxMultiSpin));
        spinCooldownTicks = c.get(g, "spinCooldownTicks", spinCooldownTicks, "Cooldown after a normal spin").getInt(spinCooldownTicks);
        bigWinCooldownTicks = c.get(g, "bigWinCooldownTicks", bigWinCooldownTicks, "Cooldown after a big win").getInt(bigWinCooldownTicks);
        bigWinShells = c.get(g, "bigWinShells", bigWinShells, "Shell payout that counts as a big win").getInt(bigWinShells);
        dailyDiamondLimit = c.get(g, "dailyDiamondLimit", dailyDiamondLimit, "Diamond bets per player per machine per day (0 = unlimited)").getInt(dailyDiamondLimit);
        jackpotSeed = c.get(g, "jackpotSeed", jackpotSeed, "Starting jackpot in shells").getInt(jackpotSeed);
        jackpotCap = c.get(g, "jackpotCap", jackpotCap, "Maximum jackpot in shells").getInt(jackpotCap);
        craftWithIridescentGold = c.get(g, "craftWithIridescentGold", craftWithIridescentGold,
                "Use Iridescent Gold instead of a Diamond in the crafting recipe").getBoolean(craftWithIridescentGold);

        String[] names = { "iron", "gold", "diamond" };
        for (int i = 0; i < 3; i++) {
            String t = "tier_" + names[i];
            winChance[i] = c.get(t, "winChance", winChance[i], "Chance (0-1) of a win").getDouble(winChance[i]);
            minPayout[i] = c.get(t, "minPayout", minPayout[i], "Minimum shells on a win").getInt(minPayout[i]);
            maxPayout[i] = c.get(t, "maxPayout", maxPayout[i], "Maximum shells on a win").getInt(maxPayout[i]);
            jackpotChance[i] = c.get(t, "jackpotChance", jackpotChance[i], "Chance (0-1) of hitting the jackpot").getDouble(jackpotChance[i]);
            rareChance[i] = c.get(t, "iridescentGoldChance", rareChance[i], "Chance (0-1, on a win) of also getting Iridescent Gold").getDouble(rareChance[i]);
            bonusChance[i] = c.get(t, "bonusReelChance", bonusChance[i], "Chance (0-1, on a win) of a x2 shell multiplier").getDouble(bonusChance[i]);
            jackpotLoss[i] = c.get(t, "jackpotPerLoss", jackpotLoss[i], "Shells added to the jackpot on each loss").getInt(jackpotLoss[i]);
            jackpotIri[i] = c.get(t, "jackpotIridescentGold", jackpotIri[i], "Iridescent Gold paid with a jackpot").getInt(jackpotIri[i]);
            xpChance[i] = c.get(t, "xpChance", xpChance[i], "Chance (0-1, on a win) of also winning XP").getDouble(xpChance[i]);
            xpMin[i] = c.get(t, "xpLevelsMin", xpMin[i], "Minimum experience LEVELS won").getInt(xpMin[i]);
            xpMax[i] = c.get(t, "xpLevelsMax", xpMax[i], "Maximum experience LEVELS won").getInt(xpMax[i]);
            jackpotXp[i] = c.get(t, "jackpotLevels", jackpotXp[i], "Experience LEVELS always paid with a jackpot").getInt(jackpotXp[i]);
        }
        if (c.hasChanged()) c.save();
        loadModelSettings();
    }
}
