package fr.physxlab.knockbackFFA.listeners;

import fr.physxlab.knockbackFFA.config.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.HashMap;
import java.util.UUID;

public class KillStreakListener implements Listener {

    // static: one shared counter, whoever creates a KillStreakListener
    private static final HashMap<UUID, Integer> inKillStreak = new HashMap<>();
    int[] killStreakStep = {5, 10, 15, 20};

    @EventHandler
    public void onKillStreak(PlayerDeathEvent e) {
        Player killer = e.getEntity().getKiller();
        if (killer != null) {
            UUID id = killer.getUniqueId();
            int streak = inKillStreak.getOrDefault(id, 0) + 1;
            inKillStreak.put(id, streak);

            for (int step : killStreakStep) {
                if (streak == step) {
                    Bukkit.broadcastMessage(Messages.get("killstreak.killStreak", "player", killer.getName(), "streak", streak));
                }
            }
        }
    }

    public static int getKillStreak(Player player) {
        return inKillStreak.getOrDefault(player.getUniqueId(), 0);
    }
    
    @EventHandler 
    public void onPlayerDeath(PlayerDeathEvent e) {
        Player player = e.getEntity();
        UUID id = player.getUniqueId();
        inKillStreak.remove(id);
        if (getKillStreak(player) > 0) {
            player.sendMessage(Messages.get("killstreak.reset"));
        }
    }
}
