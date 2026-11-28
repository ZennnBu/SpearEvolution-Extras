
package dev.aimvortex.spearevolutionextras;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class FirstJoinListener implements Listener {

    private final SpearEvolutionExtras plugin;
    private final NamespacedKey spearKey;
    private final NamespacedKey glowKey;

    public FirstJoinListener(SpearEvolutionExtras plugin) {
        this.plugin = plugin;
        this.spearKey = new NamespacedKey(plugin, "spear");
        this.glowKey = new NamespacedKey(plugin, "glow");
    }

    @EventHandler
    public void onFirstJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        if (!plugin.getConfig().getBoolean(
                "settings.first-join.enabled", true)) {
            return;
        }

        if (!player.hasPlayedBefore()) {
            giveSpear(player);
        }
    }

    private void giveSpear(Player player) {
        String materialName = plugin.getConfig().getString(
                "settings.first-join.spear-material",
                "WOODEN_SPEAR"
        );

        Material material = Material.matchMaterial(materialName);

        if (material == null) {
            material = Material.TRIDENT;
            plugin.getLogger().warning(
                    "Configured spear material '" + materialName
                            + "' is not valid. Using TRIDENT as fallback."
            );
        }

        ItemStack spear = new ItemStack(material);
        ItemMeta meta = spear.getItemMeta();

        if (meta == null) {
            return;
        }

        meta.setDisplayName(color("&6&lSPEAR &7✦ &d&lEVOLUTION"));

        List<String> lore = new ArrayList<>();
        lore.add(color("&7Your journey begins."));
        lore.add(color("&7Defeat enemies to unlock powers."));
        lore.add(color("&d/spear powers &7to view powers."));
        meta.setLore(lore);

        meta.setUnbreakable(plugin.getConfig().getBoolean(
                "settings.first-join.unbreakable", true
        ));

        meta.getPersistentDataContainer().set(
                spearKey,
                PersistentDataType.BYTE,
                (byte) 1
        );

        boolean glowing = plugin.getConfig().getBoolean(
                "settings.first-join.glowing", true
        );

        meta.getPersistentDataContainer().set(
                glowKey,
                PersistentDataType.BYTE,
                glowing ? (byte) 1 : (byte) 0
        );

        meta.setEnchantmentGlintOverride(glowing);

        spear.setItemMeta(meta);

        player.getInventory().addItem(spear).values().forEach(
                leftover -> player.getWorld().dropItemNaturally(
                        player.getLocation(), leftover
                )
        );

        player.sendMessage(color(
                "&5&lSpearEvolution &d» &aYour journey has begun!"
        ));
        player.sendMessage(color(
                "&7Use &d/spear powers &7to check your abilities."
        ));
    }

    @EventHandler
    public void onSpearDrop(PlayerDropItemEvent event) {
        if (!plugin.getConfig().getBoolean(
                "settings.first-join.prevent-drop", true)) {
            return;
        }

        ItemStack item = event.getItemDrop().getItemStack();
        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return;
        }

        Byte spearTag = meta.getPersistentDataContainer().get(
                spearKey,
                PersistentDataType.BYTE
        );

        if (spearTag != null && spearTag == (byte) 1) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(color(
                    "&cYou cannot drop your Evolution Spear!"
            ));
        }
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}
