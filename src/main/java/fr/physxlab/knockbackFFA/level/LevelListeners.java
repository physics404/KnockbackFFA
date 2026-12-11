package fr.physxlab.knockbackFFA.level;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class LevelListeners implements Listener {

    @EventHandler(ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent e) {
        String tag = Level.tag(e.getPlayer());
        if (!tag.isEmpty()) e.setFormat(tag + " " + e.getFormat());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        Level.forget(e.getPlayer());
    }
}
