package fr.physxlab.knockbackFFA.listeners;

import fr.physxlab.knockbackFFA.KnockbackFFA;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Set;

/** Players build with the kit blocks; each placed block vanishes after a few seconds. Map is protected otherwise. */
public final class BlockListener implements Listener {

    public static final Material BLOCK = Material.SANDSTONE;
    private static final long DECAY_TICKS = 20L * 5;

    private final Set<Block> placed = new HashSet<>();

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (event.getPlayer().getGameMode() == GameMode.CREATIVE) return; // admins build the map
        Block block = event.getBlock();
        if (block.getType() != BLOCK || PlayerInteractListener.isProtected(block.getLocation())) {
            event.setCancelled(true);
            return;
        }
        placed.add(block);
        KnockbackFFA plugin = JavaPlugin.getPlugin(KnockbackFFA.class);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (placed.remove(block)) block.setType(Material.AIR);
        }, DECAY_TICKS);
        // infinite blocks: the stack is decremented after this event, so refill it next tick
        Player player = event.getPlayer();
        int slot = player.getInventory().getHeldItemSlot();
        Bukkit.getScheduler().runTask(plugin, () -> player.getInventory().setItem(slot, new ItemStack(BLOCK, 64)));
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE) event.setCancelled(true);
    }

    // players are in survival so they can place blocks: keep the hunger bar full
    @EventHandler(ignoreCancelled = true)
    public void onHunger(FoodLevelChangeEvent event) {
        event.setCancelled(true);
    }

    /** Called on disable: blocks still pending would otherwise stay in the map forever. */
    public void clear() {
        for (Block block : placed) block.setType(Material.AIR);
        placed.clear();
    }
}
