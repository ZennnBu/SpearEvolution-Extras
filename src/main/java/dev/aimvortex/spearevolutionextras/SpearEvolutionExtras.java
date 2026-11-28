
package dev.aimvortex.spearevolutionextras;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class SpearEvolutionExtras extends JavaPlugin {

    private static SpearEvolutionExtras instance;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        PluginCommand spearCommand = getCommand("spear");

        if (spearCommand != null) {
            SpearCommand command = new SpearCommand(this);
            spearCommand.setExecutor(command);
            spearCommand.setTabCompleter(command);
        }

        getLogger().info("SpearEvolution Extras enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("SpearEvolution Extras disabled!");
    }

    public static SpearEvolutionExtras getInstance() {
        return instance;
    }
}
