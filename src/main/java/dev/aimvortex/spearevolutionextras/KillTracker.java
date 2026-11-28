
package dev.aimvortex.spearevolutionextras;

import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.persistence.PersistentDataType;

public final class KillTracker implements Listener {

    private final SpearEvolutionExtras plugin;
    private final NamespacedKey killsKey;

    public KillTracker(SpearEvolutionExtras plugin) {
        this.plugin = plugin;
        this.killsKey = new NamespacedKey(plugin, "kills");
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        Player killer = entity.getKiller();

        if (killer == null) {
            return;
        }

        int previousKills = getKills(killer);
        int newKills = previousKills + 1;

        killer.getPersistentDataContainer().set(
                killsKey,
                PersistentDataType.INTEGER,
                newKills
        );

        if (plugin.getConfig().getBoolean(
                "settings.actionbar.enabled", true
        )) {
            killer.sendActionBar(Component.text(
                    "§dSpear Kills: §f" + newKills
            ));
        }

        checkPowerUnlocks(killer, previousKills, newKills);
    }

    private void checkPowerUnlocks(
            Player player,
            int previousKills,
            int newKills
    ) {
        String[] powers = {
                "fireball",
                "lightning",
                "wind",
                "shadow",
                "fly",
                "teleport",
                "wither"
        };

        for (String power : powers) {
            String path = "powers." + power;

            if (!plugin.getConfig().getBoolean(
                    path + ".enabled", true
            )) {
                continue;
            }

            int requiredKills = plugin.getConfig().getInt(
                    path + ".unlock-kills", Integer.MAX_VALUE
            );

            if (previousKills < requiredKills
                    && newKills >= requiredKills) {

                String powerName = power.substring(0, 1).toUpperCase()
                        + power.substring(1);

                player.sendMessage(
                        "§5§lSPEAR EVOLUTION §d» §aUnlocked: §f"
                                + powerName
                );

                player.sendActionBar(Component.text(
                        "§d✦ §aPower Unlocked: §f" + powerName
                ));
            }
        }
    }

    public int getKills(Player player) {
        return player.getPersistentDataContainer().getOrDefault(
                killsKey,
                PersistentDataType.INTEGER,
                0
        );
    }
}
