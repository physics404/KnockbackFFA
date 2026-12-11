package fr.physxlab.knockbackFFA.level;

import fr.physxlab.knockbackFFA.config.Messages;
import fr.physxlab.knockbackFFA.stats.StatsDatabase.PlayerStats;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Level comes from kills made since the last prestige, so nothing extra is stored but the prestiges.
 * Last known stats are cached per online player for the (async) chat prefix.
 */
public final class Level {

    public static final int MAX = 100;
    public static final int KILLS_PER_LEVEL = 10;

    private static final Map<UUID, PlayerStats> cache = new ConcurrentHashMap<>();

    public static int of(PlayerStats s) {
        return (int) Math.min(MAX, 1 + (s.kills - s.prestigeKills) / KILLS_PER_LEVEL);
    }

    /** e.g. "[P2 ★45]", prestige hidden while 0. */
    public static String tag(PlayerStats s) {
        String prestige = s.prestige > 0 ? Messages.get("level.tag-prestige", "prestige", s.prestige) : "";
        return Messages.get("level.tag", "prestige", prestige, "level", of(s));
    }

    public static String tag(Player player) {
        PlayerStats s = cache.get(player.getUniqueId());
        return s == null ? "" : tag(s);
    }

    /** Main thread. Stores fresh stats and announces a level up compared to the previous ones. */
    public static void update(Player player, PlayerStats stats) {
        PlayerStats old = cache.put(player.getUniqueId(), stats);
        if (old != null && old.prestige == stats.prestige && of(stats) > of(old)) {
            Bukkit.broadcastMessage(Messages.get("level.up", "player", player.getName(), "tag", tag(stats)));
        }
    }

    static void forget(Player player) {
        cache.remove(player.getUniqueId());
    }
}
