package fr.physxlab.knockbackFFA.kits;

import fr.physxlab.knockbackFFA.KnockbackFFA;
import fr.physxlab.knockbackFFA.config.Messages;
import fr.physxlab.knockbackFFA.listeners.BlockListener;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

/** The single KnockbackFFA kit, given on join and on every respawn. */
public final class Kit implements Listener {

    public static void give(Player player) {
        PlayerInventory inv = player.getInventory();
        inv.clear();
        inv.setArmorContents(null);
        FileConfiguration config = JavaPlugin.getPlugin(KnockbackFFA.class).getConfig();
        inv.setItem(KitMenu.slot(player, Material.STICK, 0), item(Material.STICK, Messages.get("kit.stick"), Enchantment.KNOCKBACK, config.getInt("kit.stick.knockback", 2)));
        ItemStack bow = item(Material.BOW, Messages.get("kit.bow"), Enchantment.ARROW_KNOCKBACK, config.getInt("kit.bow.knockback", 2));
        bow.addEnchantment(Enchantment.ARROW_INFINITE, 1);
        inv.setItem(KitMenu.slot(player, Material.BOW, 1), bow);
        inv.setItem(KitMenu.slot(player, BlockListener.BLOCK, 2), new ItemStack(BlockListener.BLOCK, 64));
        inv.setItem(KitMenu.slot(player, Material.ARROW, 8), new ItemStack(Material.ARROW));
        player.updateInventory();
    }

    private static ItemStack item(Material type, String name, Enchantment ench, int level) {
        ItemStack item = new ItemStack(type);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.spigot().setUnbreakable(true);
        item.setItemMeta(meta);
        // unsafe: Knockback II is not a vanilla enchant for sticks
        item.addUnsafeEnchantment(ench, level);
        return item;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        give(e.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        give(e.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        // no kit items on the ground to farm
        e.getDrops().clear();
        e.setDroppedExp(0);
    }
}
