package dev.keremMode.otomatikPiston;

import org.bstats.bukkit.Metrics;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class OtomatikPiston extends JavaPlugin {

    private static OtomatikPiston instance;

    private boolean enabled;
    private Set<String> disabledWorlds;
    private Map<String, Boolean> harvestableBlocks;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        loadConfigValues();

        new Metrics(this, 28571);

        getServer().getPluginManager().registerEvents(new PistonEvents(this), this);

        getLogger().info("Eklenti calistirildi.");
    }

    @Override
    public void onDisable() {
        getLogger().info("Eklenti kapatildi.");
    }

    public void loadConfigValues() {
        reloadConfig();
        this.enabled = getConfig().getBoolean("enabled", true);
        this.disabledWorlds = new HashSet<>(getConfig().getStringList("disabled-worlds"));

        this.harvestableBlocks = new HashMap<>();
        if (getConfig().isConfigurationSection("harvestable-blocks")) {
            for (String key : getConfig().getConfigurationSection("harvestable-blocks").getKeys(false)) {
                harvestableBlocks.put(key.toLowerCase(), getConfig().getBoolean("harvestable-blocks." + key, true));
            }
        }
    }

    public boolean isPluginEnabled() {
        return enabled;
    }

    public boolean isWorldDisabled(String worldName) {
        return disabledWorlds.contains(worldName);
    }

    public boolean isBlockEnabled(String blockName) {
        return harvestableBlocks.getOrDefault(blockName.toLowerCase(), true);
    }

    public static OtomatikPiston getInstance() {
        return instance;
    }
}
