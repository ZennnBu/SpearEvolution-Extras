
package dev.aimvortex.spearevolutionextras;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class SpearEvolutionExtras extends JavaPlugin {

    private static SpearEvolutionExtras instance;

    private PowerGUI powerGUI;
    private PowerManager powerManager;
    private SpearKillStorage killStorage;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        killStorage = new SpearKillStorage(this);
        powerGUI = new PowerGUI(this);
        powerManager = new PowerManager(this);

        getServer().getPluginManager().registerEvents(
                new FirstJoinListener(this),
                this
        );

        getServer().getPluginManager().registerEvents(
                new KillTracker(this),
                this
        );

        getServer().getPluginManager().registerEvents(
                powerGUI,
                this
        );

        PluginCommand spearCommand = getCommand("spear");

        if (spearCommand != null) {
            SpearCommand command = new SpearCommand(this);

            spearCommand.setExecutor(command);
            spearCommand.setTabCompleter(command);
        } else {
            getLogger().warning(
                    "Command 'spear' is missing from plugin.yml!"
            );
        }

        getLogger().info("SpearEvolution Extras enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("SpearEvolution Extras disabled!");
    }

    public PowerGUI getPowerGUI() {
        return powerGUI;
    }

    public PowerManager getPowerManager() {
        return powerManager;
    }

    public SpearKillStorage getKillStorage() {
        return killStorage;
    }

    public static SpearEvolutionExtras getInstance() {
        return instance;
    }
}
