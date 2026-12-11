package fr.physxlab.knockbackFFA.stats;

import fr.physxlab.knockbackFFA.config.Messages;
import me.filoghost.holographicdisplays.api.HolographicDisplaysAPI;
import me.filoghost.holographicdisplays.api.hologram.Hologram;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.logging.Level;

/** Top-10 hologram through HolographicDisplays: API holograms are not saved and are removed when the plugin stops. */
public final class Leaderboard {

    private static final int SIZE = 10;

    private final Plugin plugin;
    private final StatsDatabase db;
    private Hologram hologram;

    /** top may be null: nothing is shown until {@link #move} is called. */
    public Leaderboard(Plugin plugin, StatsDatabase db, Location top) {
        this.plugin = plugin;
        this.db = db;
        if (top != null) hologram = HolographicDisplaysAPI.get(plugin).createHologram(top);
        Bukkit.getScheduler().runTaskTimer(plugin, this::refresh, 20L, 20L * 30);
    }

    public void move(Location to) {
        if (hologram == null) hologram = HolographicDisplaysAPI.get(plugin).createHologram(to);
        else hologram.setPosition(to);
        refresh();
    }

    private void refresh() {
        if (hologram == null) return;
        db.getTop(SIZE).whenComplete((players, err) -> {
            if (err != null) {
                plugin.getLogger().log(Level.WARNING, "Could not load leaderboard", err);
                return;
            }
            Bukkit.getScheduler().runTask(plugin, () -> render(players));
        });
    }

    private void render(List<StatsDatabase.PlayerStats> players) {
        hologram.getLines().clear();
        hologram.getLines().appendText(Messages.get("leaderboard.title"));
        for (int i = 0; i < players.size(); i++) {
            StatsDatabase.PlayerStats p = players.get(i);
            hologram.getLines().appendText(Messages.get("leaderboard.line",
                    "rank", i + 1, "player", p.name, "kills", p.kills, "kd", String.format("%.2f", p.kd())));
        }
    }
}
