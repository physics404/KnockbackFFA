package fr.physxlab.knockbackFFA.stats;

import com.clickhouse.client.api.Client;
import com.clickhouse.client.api.query.GenericRecord;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Append-only: one row per kill/death, stats are aggregated at read time (the ClickHouse way, no UPDATE).
 * Every method runs off the main thread: hop back with Bukkit.getScheduler().runTask before touching Bukkit API.
 */
public final class StatsDatabase implements AutoCloseable {

    // prestige rows hold the kill count at prestige time: the level counts kills made after the last one
    private static final String SELECT_STATS = "SELECT argMax(name, ts) AS name, sum(kills) AS kills, sum(deaths) AS deaths,"
            + " any(p.prestige) AS prestige, any(p.prestige_kills) AS prestige_kills FROM kbffa_events"
            + " LEFT JOIN (SELECT player, count() AS prestige, max(kills) AS prestige_kills FROM kbffa_prestige GROUP BY player) AS p"
            + " USING (player)";

    private final Client client;

    public StatsDatabase(ConfigurationSection cfg) throws Exception {
        client = new Client.Builder()
                .addEndpoint(cfg.getString("url"))
                .setDefaultDatabase(cfg.getString("database"))
                .setUsername(cfg.getString("user"))
                .setPassword(cfg.getString("password"))
                .build();
        // blocking on purpose: fail at startup if ClickHouse is unreachable
        client.execute("CREATE TABLE IF NOT EXISTS kbffa_events ("
                + "ts DateTime64(3) DEFAULT now64(3), player UUID, name String, kills UInt8, deaths UInt8"
                + ") ENGINE = MergeTree ORDER BY (player, ts)").get(10, TimeUnit.SECONDS);
        client.execute("CREATE TABLE IF NOT EXISTS kbffa_prestige ("
                + "ts DateTime64(3) DEFAULT now64(3), player UUID, kills UInt64"
                + ") ENGINE = MergeTree ORDER BY (player, ts)").get(10, TimeUnit.SECONDS);
    }

    /** killer is null when the victim died alone (void without a hit). */
    public CompletableFuture<?> recordDeath(Player victim, Player killer) {
        Map<String, Object> p = new HashMap<>();
        p.put("v", victim.getUniqueId().toString());
        p.put("vn", victim.getName());
        String sql = "INSERT INTO kbffa_events (player, name, kills, deaths) SELECT {v:UUID}, {vn:String}, 0, 1";
        if (killer != null) {
            p.put("k", killer.getUniqueId().toString());
            p.put("kn", killer.getName());
            sql += " UNION ALL SELECT {k:UUID}, {kn:String}, 1, 0";
        }
        return client.execute(sql, p);
    }

    public CompletableFuture<PlayerStats> getStats(UUID player) {
        Map<String, Object> p = new HashMap<>();
        p.put("p", player.toString());
        return CompletableFuture.supplyAsync(() -> toStats(client.queryAll(
                SELECT_STATS + " WHERE player = {p:UUID}", p).get(0)));
    }

    /** kills: the player's total kills now, the level restarts from there. */
    public CompletableFuture<?> prestige(Player player, long kills) {
        Map<String, Object> p = new HashMap<>();
        p.put("p", player.getUniqueId().toString());
        p.put("k", kills);
        return client.execute("INSERT INTO kbffa_prestige (player, kills) SELECT {p:UUID}, {k:UInt64}", p);
    }

    /** General leaderboard, by kills then K/D. */
    public CompletableFuture<List<PlayerStats>> getTop(int limit) {
        Map<String, Object> p = new HashMap<>();
        p.put("l", limit);
        return CompletableFuture.supplyAsync(() -> {
            List<PlayerStats> top = new ArrayList<>();
            for (GenericRecord r : client.queryAll(
                    SELECT_STATS + " GROUP BY player"
                            + " ORDER BY kills DESC, kills / greatest(deaths, 1) DESC LIMIT {l:UInt32}", p)) {
                top.add(toStats(r));
            }
            return top;
        });
    }

    private static PlayerStats toStats(GenericRecord r) {
        return new PlayerStats(r.getString("name"), r.getLong("kills"), r.getLong("deaths"),
                r.getLong("prestige"), r.getLong("prestige_kills"));
    }

    @Override
    public void close() {
        client.close();
    }

    public static final class PlayerStats {
        public final String name;
        public final long kills;
        public final long deaths;
        public final long prestige;
        /** Total kills at the last prestige. */
        public final long prestigeKills;

        PlayerStats(String name, long kills, long deaths, long prestige, long prestigeKills) {
            this.name = name;
            this.kills = kills;
            this.deaths = deaths;
            this.prestige = prestige;
            this.prestigeKills = prestigeKills;
        }

        /** Zero deaths counts as one, like most servers display it. */
        public double kd() {
            return (double) kills / Math.max(deaths, 1);
        }
    }
}
