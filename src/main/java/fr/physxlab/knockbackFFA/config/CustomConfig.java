package fr.physxlab.knockbackFFA.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public class CustomConfig {
    private final JavaPlugin plugin;
    private final String nom;
    private File fichier;
    private FileConfiguration config;

    public CustomConfig(JavaPlugin plugin, String nom) {
        this.plugin = plugin;
        this.nom = nom;
        charger();
    }

    public void charger() {
        fichier = new File(plugin.getDataFolder(), nom);
        if (!fichier.exists()) {
            plugin.saveResource(nom, false); // copie depuis resources/
        }
        config = YamlConfiguration.loadConfiguration(fichier);
        // clés absentes du fichier du serveur (ajoutées dans une mise à jour) : valeur du jar
        InputStream defaut = plugin.getResource(nom);
        if (defaut != null) {
            config.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(defaut, StandardCharsets.UTF_8)));
        }
    }

    public FileConfiguration get() { return config; }

    public void sauvegarder() {
        try {
            config.save(fichier);
        } catch (IOException e) {
            plugin.getLogger().severe("Impossible de sauvegarder " + nom);
        }
    }
}