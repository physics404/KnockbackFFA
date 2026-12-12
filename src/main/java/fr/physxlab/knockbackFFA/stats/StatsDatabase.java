package fr.physxlab.knockbackFFA.stats;

import org.bukkit.entity.Player;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * One row per player in a local SQLite file. The driver is the one shipped with the 1.8.8 server:
 * SQLite 3.7.2, so no upsert (ON CONFLICT ... DO UPDATE).
 * Every query runs on a single thread, which owns the connection: hop back with
 * Bukkit.getScheduler().runTask before touching Bukkit API.
 */
public final class StatsDatabase implements AutoCloseable {

    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> new Thread(r, "KnockbackFFA-stats"));
    private final Connection connection;

    public StatsDatabase(File file) throws ClassNotFoundException, SQLException {
        Class.forName("org.sqlite.JDBC");
        connection = DriverManager.getConnection("jdbc:sqlite:" + file.getPath());
        try (Statement st = connection.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS kbffa_players ("
                    + "uuid TEXT PRIMARY KEY, name TEXT NOT NULL,"
                    + " kills INTEGER NOT NULL DEFAULT 0, deaths INTEGER NOT NULL DEFAULT 0,"
                    + " prestige INTEGER NOT NULL DEFAULT 0, prestige_kills INTEGER NOT NULL DEFAULT 0)");
        }
        connection.setAutoCommit(false);
    }

    /** killer is null when the victim died alone (void without a hit). */
    public CompletableFuture<?> recordDeath(Player victim, Player killer) {
        UUID victimId = victim.getUniqueId();
        String victimName = victim.getName();
        UUID killerId = killer == null ? null : killer.getUniqueId();
        String killerName = killer == null ? null : killer.getName();
        return run(() -> {
            add(victimId, victimName, 0, 1);
            if (killerId != null) add(killerId, killerName, 1, 0);
            return null;
        });
    }

    private void add(UUID player, String name, int kills, int deaths) throws SQLException {
        try (PreparedStatement st = connection.prepareStatement("INSERT OR IGNORE INTO kbffa_players (uuid, name) VALUES (?, ?)")) {
            st.setString(1, player.toString());
            st.setString(2, name);
            st.executeUpdate();
        }
        try (PreparedStatement st = connection.prepareStatement(
                "UPDATE kbffa_players SET name = ?, kills = kills + ?, deaths = deaths + ? WHERE uuid = ?")) {
            st.setString(1, name);
            st.setInt(2, kills);
            st.setInt(3, deaths);
            st.setString(4, player.toString());
            st.executeUpdate();
        }
    }

    /** All zero for a player without any kill or death yet. */
    public CompletableFuture<PlayerStats> getStats(UUID player) {
        return run(() -> {
            try (PreparedStatement st = connection.prepareStatement("SELECT * FROM kbffa_players WHERE uuid = ?")) {
                st.setString(1, player.toString());
                try (ResultSet r = st.executeQuery()) {
                    return r.next() ? toStats(r) : new PlayerStats("", 0, 0, 0, 0);
                }
            }
        });
    }

    /** kills: the player's total kills now, the level restarts from there. */
    public CompletableFuture<?> prestige(Player player, long kills) {
        UUID id = player.getUniqueId();
        return run(() -> {
            try (PreparedStatement st = connection.prepareStatement(
                    "UPDATE kbffa_players SET prestige = prestige + 1, prestige_kills = ? WHERE uuid = ?")) {
                st.setLong(1, kills);
                st.setString(2, id.toString());
                return st.executeUpdate();
            }
        });
    }

    /** General leaderboard, by kills then K/D (same kills: fewer deaths first). */
    public CompletableFuture<List<PlayerStats>> getTop(int limit) {
        return run(() -> {
            try (PreparedStatement st = connection.prepareStatement(
                    "SELECT * FROM kbffa_players ORDER BY kills DESC, deaths ASC LIMIT ?")) {
                st.setInt(1, limit);
                try (ResultSet r = st.executeQuery()) {
                    List<PlayerStats> top = new ArrayList<>();
                    while (r.next()) top.add(toStats(r));
                    return top;
                }
            }
        });
    }

    /** One transaction per call: a death and its kill are saved together or not at all. */
    private <T> CompletableFuture<T> run(Callable<T> query) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                T result = query.call();
                connection.commit();
                return result;
            } catch (Exception e) {
                try {
                    connection.rollback();
                } catch (SQLException rollback) {
                    e.addSuppressed(rollback);
                }
                throw new CompletionException(e);
            }
        }, executor);
    }

    private static PlayerStats toStats(ResultSet r) throws SQLException {
        return new PlayerStats(r.getString("name"), r.getLong("kills"), r.getLong("deaths"),
                r.getLong("prestige"), r.getLong("prestige_kills"));
    }

    /** Waits for the pending writes: the last deaths before a restart must not be lost. */
    @Override
    public void close() throws SQLException, InterruptedException {
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);
        connection.close();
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
