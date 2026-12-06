package com.example.herocasino;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.item.Item;
import net.minecraft.util.ChatComponentText;

/** /herocasino items - lists Fisk's Superheroes items so you can fix the config names if needed. */
public class CommandCasino extends CommandBase {
    @Override
    public String getCommandName() {
        return "herocasino";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/herocasino items";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        Item shell = HeroCasino.getShell();
        Item iri = HeroCasino.getIridescent();
        sender.addChatMessage(new ChatComponentText("Creetle Shell -> "
                + (shell == null ? "NOT FOUND" : Item.itemRegistry.getNameForObject(shell))));
        sender.addChatMessage(new ChatComponentText("Iridescent Gold -> "
                + (iri == null ? "NOT FOUND" : Item.itemRegistry.getNameForObject(iri))));
        for (Object key : Item.itemRegistry.getKeys()) {
            String k = String.valueOf(key);
            String l = k.toLowerCase();
            if (k.startsWith("fiskheroes:") && (l.contains("creetle") || l.contains("shell") || l.contains("iridescent"))) {
                sender.addChatMessage(new ChatComponentText(" - " + k));
            }
        }
    }
}
