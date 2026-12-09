package fr.physxlab.knockbackFFA.listeners;

import fr.physxlab.knockbackFFA.KnockbackFFA;
import fr.physxlab.knockbackFFA.stats.Sidebar;
import fr.physxlab.knockbackFFA.stats.StatsDatabase;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spigotmc.event.player.PlayerSpawnLocationEvent;

public class PlayerInteractListener implements Listener {

    private static final Logger log = LoggerFactory.getLogger(PlayerInteractListener.class);
    private static KnockbackFFA plugin;
    private static double SPAWN_RADIUS;

    StatsDatabase stats;
    public PlayerInteractListener(KnockbackFFA plugin, StatsDatabase stats) {
        PlayerInteractListener.plugin = plugin;
        SPAWN_RADIUS = plugin.getConfig().getDouble("player-spawn.spawn-protection");
        this.stats = stats;
    }

    private static Location spawn() {
        String world =  plugin.getConfig().get("player-spawn.world").toString();
        World worldObj = Bukkit.getWorld(world);
        return new Location(worldObj, plugin.getConfig().getDouble("player-spawn.x"), plugin.getConfig().getDouble("player-spawn.y"), plugin.getConfig().getDouble("player-spawn.z"));
    }

    /** Safe zone: within SPAWN_RADIUS blocks of spawn horizontally, at spawn height or above. */
    static boolean isProtected(Location loc) {
        Location s = spawn();
        double dx = loc.getX() - s.getX(), dz = loc.getZ() - s.getZ();
        return loc.getY() >= s.getY() && dx * dx + dz * dz <= SPAWN_RADIUS * SPAWN_RADIUS;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSpawn(PlayerSpawnLocationEvent event) {
        event.setSpawnLocation(spawn());
        event.getPlayer().setGameMode(GameMode.SURVIVAL);
    }

    // teleporting in PlayerDeathEvent is undone by the respawn: set the location here instead
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent event) {
        event.setRespawnLocation(spawn());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Sidebar.refresh(stats, event.getPlayer());
        event.getPlayer().setGameMode(GameMode.SURVIVAL);
        event.setJoinMessage(null);
        Bukkit.broadcastMessage("§c§lJOIN " + event.getPlayer().getName() + " §7a rejoint la game");
    }

    @EventHandler
    public void onFallDamage(EntityDamageEvent event) {
        // only falls: cancelling hits too would also cancel their knockback and getKiller()
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Entity attacker = event.getDamager();
        if (attacker instanceof Projectile && ((Projectile) attacker).getShooter() instanceof Entity) {
            attacker = (Entity) ((Projectile) attacker).getShooter();
        }
        if (attacker == event.getEntity() && event.getDamager() instanceof Projectile) {
            // bow boost: vanilla pushes you in a random direction when you are your own attacker,
            // so launch along the arrow's path instead (about Punch II strength)
            event.setCancelled(true);
            event.getDamager().remove();
            Vector dir = event.getDamager().getVelocity().setY(0);
            dir = dir.lengthSquared() < 1e-6 ? new Vector() : dir.normalize().multiply(plugin.getConfig().getDouble("player-spawn.threshold"));
            event.getEntity().setVelocity(dir.setY(plugin.getConfig().getDouble("knockbak.punch-y")));
            return;
        }
        event.setDamage(0); // knockback only, nobody dies from hits
        // no hitting into or out of the safe zone
        if (isProtected(event.getEntity().getLocation()) || isProtected(attacker.getLocation())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onVoid(PlayerMoveEvent event) {
        // setHealth(0) goes through PlayerDeathEvent, so stats, kit and instant respawn still apply
        if (event.getTo().getY() < 0 && !event.getPlayer().isDead()) event.getPlayer().setHealth(0);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        event.setDeathMessage(null);
        Player victim = event.getEntity();
        Player killer = victim.getKiller() == victim ? null : victim.getKiller();
        stats.recordDeath(victim, killer).thenRun(() -> {
            Sidebar.refresh(stats, victim);
            if (killer != null) Sidebar.refresh(stats, killer);
        });
        // skip the death screen; respawn() is ignored if called during the death event itself, so wait 1 tick
        Bukkit.getScheduler().runTask(JavaPlugin.getPlugin(KnockbackFFA.class), () -> event.getEntity().spigot().respawn());
        Bukkit.broadcastMessage("§c§lMORT §f" + victim.getName()
                + (killer == null ? " §7est mort dans le vide" : " §7a été tué par §f" + killer.getName()));
    }
}
