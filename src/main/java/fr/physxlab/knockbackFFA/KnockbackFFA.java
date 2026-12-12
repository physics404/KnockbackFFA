package fr.physxlab.knockbackFFA;

import fr.physxlab.knockbackFFA.commands.KitMenuCommand;
import fr.physxlab.knockbackFFA.commands.PrestigeCommand;
import fr.physxlab.knockbackFFA.config.Messages;
import fr.physxlab.knockbackFFA.kits.Kit;
import fr.physxlab.knockbackFFA.kits.KitMenu;
import fr.physxlab.knockbackFFA.level.LevelListeners;
import fr.physxlab.knockbackFFA.listeners.BlockListener;
import fr.physxlab.knockbackFFA.listeners.KillStreakListener;
import fr.physxlab.knockbackFFA.listeners.PlayerInteractListener;
import fr.physxlab.knockbackFFA.stats.Leaderboard;
import fr.physxlab.knockbackFFA.stats.StatsDatabase;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.logging.Level;

public final class KnockbackFFA extends JavaPlugin {

    private StatsDatabase stats;
    private final BlockListener blocks = new BlockListener();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Messages.load(this);
        try {
            stats = new StatsDatabase(new File(getDataFolder(), "stats.db"));
        } catch (Exception e) {
            getLogger().log(Level.SEVERE, "Could not open stats.db, disabling plugin", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        // after the try: the listener needs a connected stats instance
        getServer().getPluginManager().registerEvents(new PlayerInteractListener(this, stats), this);
        getServer().getPluginManager().registerEvents(new Kit(), this);
        getServer().getPluginManager().registerEvents(new KitMenu(this), this);
        getServer().getPluginManager().registerEvents(blocks, this);
        getServer().getPluginManager().registerEvents(new KillStreakListener(), this);
        getServer().getPluginManager().registerEvents(new LevelListeners(), this);
        getCommand("prestige").setExecutor(new PrestigeCommand(this, stats));
        getCommand("kit").setExecutor(new KitMenuCommand());

        ConfigurationSection lb = getConfig().getConfigurationSection("leaderboard");
        World world = getServer().getWorld(lb.getString("world"));
        if (world == null) getLogger().warning("Leaderboard world '" + lb.getString("world") + "' not found, use /setleaderboard");
        Leaderboard leaderboard = new Leaderboard(this, stats,
                world == null ? null : new Location(world, lb.getDouble("x"), lb.getDouble("y"), lb.getDouble("z")));

        getCommand("setleaderboard").setExecutor((sender, command, label, args) -> {
            if (!(sender instanceof Player)) {
                sender.sendMessage(Messages.get("players-only"));
                return true;
            }
            // top line 3 blocks above the feet so the 11 lines end near the ground
            Location at = ((Player) sender).getLocation().add(0, 3, 0);
            leaderboard.move(at);
            lb.set("world", at.getWorld().getName());
            lb.set("x", at.getX());
            lb.set("y", at.getY());
            lb.set("z", at.getZ());
            saveConfig();
            sender.sendMessage(Messages.get("leaderboard.moved"));
            return true;
        });
    }

    @Override
    public void onDisable() {
        blocks.clear();
        if (stats == null) return;
        try {
            stats.close();
        } catch (Exception e) {
            getLogger().log(Level.WARNING, "Could not close stats.db", e);
        }
    }

    @Override
    public FileConfiguration getConfig() {
        return super.getConfig();
    }

    public StatsDatabase getStats() {
        return stats;
    }
}
