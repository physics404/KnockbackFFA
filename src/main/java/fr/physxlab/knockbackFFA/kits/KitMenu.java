package fr.physxlab.knockbackFFA.kits;

import fr.physxlab.knockbackFFA.KnockbackFFA;
import fr.physxlab.knockbackFFA.config.CustomConfig;
import fr.physxlab.knockbackFFA.config.Messages;
import fr.physxlab.knockbackFFA.listeners.BlockListener;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Hotbar editor: the player arranges the kit, the slots are saved by UUID in kits.yml and used by Kit.give. */
public final class KitMenu implements Listener {

    private static final List<Material> KIT = Arrays.asList(Material.STICK, Material.BOW, BlockListener.BLOCK, Material.ARROW);
    private static CustomConfig layouts;

    public KitMenu(JavaPlugin plugin) {
        layouts = new CustomConfig(plugin, "kits.yml");
    }

    public static void open(Player player) {
        Inventory gui = Bukkit.createInventory(null, 9, Messages.get("kit.menu-title"));
        for (int i = 0; i < 9; i++) gui.setItem(i, player.getInventory().getItem(i));
        player.openInventory(gui);
    }

    /** Saved hotbar slot of a kit item, or def if the player never saved a layout. */
    static int slot(Player player, Material type, int def) {
        return layouts.get().getInt(player.getUniqueId() + "." + type.name(), def);
    }

    private static boolean isMenu(Inventory inv) {
        return inv.getTitle().equals(Messages.get("kit.menu-title"));
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        // only move items inside the menu: no shift-click or taking from the player's own inventory
        if (isMenu(e.getInventory()) && (e.isShiftClick() || e.getRawSlot() >= e.getInventory().getSize())) e.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!isMenu(e.getInventory())) return;
        Player player = (Player) e.getPlayer();
        Map<Material, Integer> found = new HashMap<>();
        for (int i = 0; i < 9; i++) {
            ItemStack item = e.getInventory().getItem(i);
            if (item != null && KIT.contains(item.getType())) found.put(item.getType(), i);
        }
        // an item left on the cursor is missing here: saving would stack two items on one default slot
        if (found.size() == KIT.size()) {
            found.forEach((type, i) -> layouts.get().set(player.getUniqueId() + "." + type.name(), i));
            layouts.sauvegarder();
            player.sendMessage(Messages.get("kit.saved"));
        } else {
            player.sendMessage(Messages.get("kit.not-saved"));
        }
        // next tick: Bukkit hands back the cursor item after this event, give() then resets the inventory cleanly
        Bukkit.getScheduler().runTask(JavaPlugin.getPlugin(KnockbackFFA.class), () -> Kit.give(player));
    }
}
