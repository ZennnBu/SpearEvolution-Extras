
package dev.aimvortex.spearevolutionextras;

import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public final class KillTracker implements Listener {

    private final SpearEvolutionExtras plugin;
    private final NamespacedKey spearKey;

    private final String[] powers = {
            "fireball",
            "lightning",
            "wind",
            "shadow",
            "fly",
            "teleport",
            "wither"
    };

    public KillTracker(SpearEvolutionExtras plugin) {
        this.plugin = plugin;
        this.spearKey = new NamespacedKey(plugin, "spear");
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        Entity entity = event.getEntity();
        Player killer = entity.getKiller();

        if (killer == null) {
            return;
        }

        if (!isHoldingEvolutionSpear(killer)) {
            return;
        }

        int previousKills = plugin.getKillStorage().getKills(
                killer.getUniqueId()
        );

        int newKills = plugin.getKillStorage().recordKill(killer);

        if (plugin.getConfig().getBoolean(
                "settings.actionbar.enabled", true
        )) {
            killer.sendActionBar(Component.text(
                    "§dSpear Kills: §f" + newKills
            ));
        }

        checkPowerUnlocks(killer, previousKills, newKills);
    }

    private boolean isHoldingEvolutionSpear(Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();

        if (item.getType().isAir()) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return false;
        }

        Byte spearTag = meta.getPersistentDataContainer().get(
                spearKey,
                PersistentDataType.BYTE
        );

        return spearTag != null && spearTag == (byte) 1;
    }

    private void checkPowerUnlocks(
            Player player,
            int previousKills,
            int newKills
    ) {
        for (String power : powers) {
            String path = "powers." + power;

            if (!plugin.getConfig().getBoolean(
                    path + ".enabled", true
            )) {
                continue;
            }

            int requiredKills = plugin.getConfig().getInt(
                    path + ".unlock-kills",
                    Integer.MAX_VALUE
            );

            if (previousKills < requiredKills
                    && newKills >= requiredKills) {

                String powerName = switch (power) {
                    case "fireball" -> "Fireball";
                    case "lightning" -> "Lightning";
                    case "wind" -> "Wind";
                    case "shadow" -> "Shadow";
                    case "fly" -> "Flight";
                    case "teleport" -> "Teleport";
                    case "wither" -> "Wither Summoning";
                    default -> power;
                };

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
}
