package fr.physxlab.knockbackFFA.stats;

import fr.physxlab.knockbackFFA.KnockbackFFA;
import fr.physxlab.knockbackFFA.listeners.KillStreakListener;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.logging.Level;

/** Per-player sidebar showing their own stats from ClickHouse. */
public final class Sidebar {

    public static void refresh(StatsDatabase db, Player player) {
        KnockbackFFA plugin = JavaPlugin.getPlugin(KnockbackFFA.class);
        db.getStats(player.getUniqueId()).whenComplete((stats, err) -> {
            if (err != null) {
                plugin.getLogger().log(Level.WARNING, "Could not load stats of " + player.getName(), err);
                return;
            }
            // Bukkit API is main-thread only
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;
                fr.physxlab.knockbackFFA.level.Level.update(player, stats);
                show(player, stats);
            });
        });
    }

    private static void show(Player player, StatsDatabase.PlayerStats stats) {
        Scoreboard board = player.getScoreboard();
        if (board == Bukkit.getScoreboardManager().getMainScoreboard()) {
            board = Bukkit.getScoreboardManager().getNewScoreboard();
            player.setScoreboard(board);
        }
        Objective obj = board.getObjective("kbffa");
        if (obj == null) {
            obj = board.registerNewObjective("kbffa", "dummy");
            obj.setDisplayName(ChatColor.GOLD + "" + ChatColor.BOLD + "KnockbackFFA");
            obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        }
        for (String entry : board.getEntries()) board.resetScores(entry);
        // each line must be unique: the empty ones differ by their invisible §r count
        String[] lines = {
                "§r",
                "§7Niveau: " + fr.physxlab.knockbackFFA.level.Level.tag(stats),
                "§7Kills: §a" + stats.kills,
                "§7Morts: §c" + stats.deaths,
                "§7K/D: §e" + String.format("%.2f", stats.kd()),
                "§7Killstreak: §f" + KillStreakListener.getKillStreak(player),
                "§r§r",
        };
        for (int i = 0; i < lines.length; i++) obj.getScore(lines[i]).setScore(lines.length - i);
    }
}
