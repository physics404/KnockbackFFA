package fr.physxlab.knockbackFFA.stats;

import fr.physxlab.knockbackFFA.KnockbackFFA;
import fr.physxlab.knockbackFFA.config.Messages;
import fr.physxlab.knockbackFFA.listeners.KillStreakListener;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;

/** Per-player sidebar showing their own stats from the database. */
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
            obj.setDisplayName(Messages.get("sidebar.title"));
            obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        }
        for (String entry : board.getEntries()) board.resetScores(entry);
        List<String> lines = Messages.list("sidebar.lines",
                "level", fr.physxlab.knockbackFFA.level.Level.tag(stats),
                "kills", stats.kills,
                "deaths", stats.deaths,
                "kd", String.format("%.2f", stats.kd()),
                "killstreak", KillStreakListener.getKillStreak(player));
        // each line must be unique: identical ones (e.g. empty) differ by their invisible §r count
        Set<String> used = new HashSet<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            while (!used.add(line)) line += "§r";
            obj.getScore(line).setScore(lines.size() - i);
        }
    }
}
