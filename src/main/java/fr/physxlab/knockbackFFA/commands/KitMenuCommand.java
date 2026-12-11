package fr.physxlab.knockbackFFA.commands;

import fr.physxlab.knockbackFFA.kits.KitMenu;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class KitMenuCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Commande réservée aux joueurs.");
            return true;
        }
        Player player = (Player) sender;
        
        if (args.length < 1) {
            sender.sendMessage(ChatColor.RED + "Usage : /" + label + " <joueur>");
            return true;
        }

        if (args[0].equalsIgnoreCase("menu")) {
            KitMenu.open(player);
        } else {
            sender.sendMessage(ChatColor.RED + "Usage : /" + label + " <menu>");
        }
        
        return true;
    }
}