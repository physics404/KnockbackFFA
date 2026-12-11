package fr.physxlab.knockbackFFA.commands;

import fr.physxlab.knockbackFFA.level.Level;
import fr.physxlab.knockbackFFA.stats.Sidebar;
import fr.physxlab.knockbackFFA.stats.StatsDatabase;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/** /prestige: at max level, level goes back to 1 and prestige +1. Kills, deaths and K/D are kept. */
public final class PrestigeCommand implements CommandExecutor {

    private final Plugin plugin;
    private final StatsDatabase db;
    // no transactions in ClickHouse: block a second /prestige until the first one is written
    private final Set<UUID> pending = ConcurrentHashMap.newKeySet();

    public PrestigeCommand(Plugin plugin, StatsDatabase db) {
        this.plugin = plugin;
        this.db = db;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Commande réservée aux joueurs.");
            return true;
        }
        Player player = (Player) sender;
        if (!pending.add(player.getUniqueId())) return true;
        db.getStats(player.getUniqueId()).thenCompose(stats -> {
            if (Level.of(stats) < Level.MAX) {
                player.sendMessage("§cIl faut être niveau " + Level.MAX + " pour prestige (tu es niveau " + Level.of(stats) + ").");
                return CompletableFuture.completedFuture(false);
            }
            return db.prestige(player, stats.kills).thenApply(r -> true);
        }).whenComplete((done, err) -> {
            pending.remove(player.getUniqueId());
            if (err != null) {
                plugin.getLogger().log(java.util.logging.Level.WARNING, "Prestige failed for " + player.getName(), err);
                player.sendMessage("§cErreur pendant le prestige, réessaie.");
            } else if (done) {
                Bukkit.getScheduler().runTask(plugin, () ->
                        Bukkit.broadcastMessage("§d§lPRESTIGE §f" + player.getName() + " §7vient de prestige !"));
                Sidebar.refresh(db, player);
            }
        });
        return true;
    }
}
