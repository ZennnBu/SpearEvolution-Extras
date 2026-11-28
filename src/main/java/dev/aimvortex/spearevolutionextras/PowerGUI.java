
package dev.aimvortex.spearevolutionextras;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class PowerGUI implements Listener {

    private final SpearEvolutionExtras plugin;
    private final NamespacedKey killsKey;
    private final NamespacedKey selectedPowerKey;

    private final String[] powers = {
            "fireball",
            "lightning",
            "wind",
            "shadow",
            "fly",
            "teleport",
            "wither"
    };

    private final int[] powerSlots = {
            10, 11, 12, 13, 14, 15, 16
    };

    public PowerGUI(SpearEvolutionExtras plugin) {
        this.plugin = plugin;
        this.killsKey = new NamespacedKey(plugin, "kills");
        this.selectedPowerKey = new NamespacedKey(plugin, "selected_power");
    }

    public void open(Player player) {
        if (!plugin.getConfig().getBoolean("gui.enabled", true)) {
            player.sendMessage(color("&cThe Spear GUI is disabled."));
            return;
        }

        int size = plugin.getConfig().getInt("gui.size", 54);
        size = Math.max(27, Math.min(54, size));

        String title = plugin.getConfig().getString(
                "gui.title", "&5&lSpear Power Control"
        );

        PowerGUIHolder holder = new PowerGUIHolder();

        Inventory inventory = Bukkit.createInventory(
                holder,
                size,
                color(title)
        );

        holder.setInventory(inventory);

        fillBackground(inventory);

        for (int i = 0; i < powers.length; i++) {
            if (powerSlots[i] < size) {
                inventory.setItem(
                        powerSlots[i],
                        createPowerItem(player, powers[i])
                );
            }
        }

        int kills = getKills(player);

        inventory.setItem(31, createItem(
                Material.PLAYER_HEAD,
                "&d&lYour Spear Stats",
                List.of(
                        "&7Player: &f" + player.getName(),
                        "&7SpearKills: &f" + kills,
                        "&7Selected: &a" + getSelectedPower(player),
                        "",
                        "&eClick a power to select it"
                )
        ));

        if (plugin.getConfig().getBoolean(
                "gui.show-leaderboard", true
        )) {
            inventory.setItem(
                    49,
                    createLeaderboardItem()
            );
        }

        if (player.hasPermission("spearevolutionextras.admin")
                || player.isOp()) {
            inventory.setItem(
                    45,
                    createAdminItem()
            );
        }

        player.openInventory(inventory);
    }

    private void fillBackground(Inventory inventory) {
        ItemStack pane = createItem(
                Material.BLACK_STAINED_GLASS_PANE,
                "&0",
                List.of()
        );

        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, pane);
        }
    }

    private ItemStack createPowerItem(Player player, String power) {
        String path = "powers." + power;

        boolean enabled = plugin.getConfig().getBoolean(
                path + ".enabled", true
        );

        int requiredKills = plugin.getConfig().getInt(
                path + ".unlock-kills", Integer.MAX_VALUE
        );

        int kills = getKills(player);
        boolean unlocked = kills >= requiredKills;
        boolean selected = power.equalsIgnoreCase(
                getSelectedPower(player)
        );

        Material material = getPowerMaterial(power);

        List<String> lore = new ArrayList<>();
        lore.add(color("&7Required kills: &f" + requiredKills));

        if (!enabled) {
            lore.add(color("&cDisabled by server admin"));
        } else if (unlocked) {
            lore.add(color("&aUnlocked"));
            lore.add(color(selected
                    ? "&dCurrently selected"
                    : "&eClick to select"));
        } else {
            lore.add(color("&cLocked"));
            lore.add(color("&7You need &f"
                    + (requiredKills - kills) + " &7more kills"));
        }

        if (selected) {
            lore.add(color(""));
            lore.add(color("&d&lSELECTED POWER"));
        }

        return createItem(
                material,
                (enabled && unlocked ? "&a" : "&c")
                        + "&l" + formatPower(power),
                lore
        );
    }

    private ItemStack createLeaderboardItem() {
        List<String> lore = new ArrayList<>();
        lore.add(color("&7Top players by SpearKills:"));

        List<Player> players = new ArrayList<>(
                Bukkit.getOnlinePlayers()
        );

        players.sort(Comparator.comparingInt(
                this::getKills
        ).reversed());

        int limit = plugin.getConfig().getInt(
                "leaderboard.top-players", 10
        );

        int rank = 1;

        for (Player player : players) {
            if (rank > limit) {
                break;
            }

            lore.add(color("&e#" + rank + " &f"
                    + player.getName() + " &7- &d"
                    + getKills(player)));

            rank++;
        }

        if (players.isEmpty()) {
            lore.add(color("&7No players online."));
        }

        return createItem(
                Material.GOLDEN_SWORD,
                "&d&lSpearKills Leaderboard",
                lore
        );
    }

    private ItemStack createAdminItem() {
        List<String> lore = new ArrayList<>();
        lore.add(color("&7Click a power to toggle it"));
        lore.add(color("&7Globally for the server."));
        lore.add(color(""));
        lore.add(color("&eAdmin controls enabled"));

        return createItem(
                Material.REDSTONE,
                "&c&lAdmin Power Control",
                lore
        );
    }

    private ItemStack createItem(
            Material material,
            String name,
            List<String> lore
    ) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(color(name));
            meta.setLore(lore);
            item.setItemMeta(meta);
        }

        return item;
    }

    private Material getPowerMaterial(String power) {
        return switch (power) {
            case "fireball" -> Material.FIRE_CHARGE;
            case "lightning" -> Material.LIGHTNING_ROD;
            case "wind" -> Material.WIND_CHARGE;
            case "shadow" -> Material.ENDER_EYE;
            case "fly" -> Material.FEATHER;
            case "teleport" -> Material.ENDER_PEARL;
            case "wither" -> Material.WITHER_SKELETON_SKULL;
            default -> Material.BARRIER;
        };
    }

    private void fillPowerItem(Player player, String power) {
        String path = "powers." + power;

        boolean enabled = plugin.getConfig().getBoolean(
                path + ".enabled", true
        );

        if (!enabled) {
            player.sendMessage(color("&cThis power is disabled by the admin."));
            return;
        }

        int kills = getKills(player);
        int requiredKills = plugin.getConfig().getInt(
                path + ".unlock-kills", Integer.MAX_VALUE
        );

        if (kills < requiredKills) {
            player.sendMessage(color("&cYou have not unlocked this power yet."));
            return;
        }

        player.getPersistentDataContainer().set(
                selectedPowerKey,
                PersistentDataType.STRING,
                power
        );

        player.sendMessage(color(
                "&d&lSPEAR POWER &7» &aSelected: &f"
                        + formatPower(power)
        ));

        open(player);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory()
                .getHolder() instanceof PowerGUIHolder)) {
            return;
        }

        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        int slot = event.getRawSlot();

        if (slot < 0
                || slot >= event.getView().getTopInventory().getSize()) {
            return;
        }

        for (int i = 0; i < powers.length; i++) {
            if (slot == powerSlots[i]) {
                String power = powers[i];

                if (player.hasPermission(
                        "spearevolutionextras.admin"
                ) || player.isOp()) {
                    if (event.isRightClick()) {
                        togglePower(player, power);
                        open(player);
                        return;
                    }
                }

                fillPowerItem(player, power);
                return;
            }
        }

        if (slot == 45 && (player.isOp()
                || player.hasPermission("spearevolutionextras.admin"))) {
            player.sendMessage(color(
                    "&eRight-click a power icon to enable or disable it."
            ));
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory()
                .getHolder() instanceof PowerGUIHolder) {
            event.setCancelled(true);
        }
    }

    private void togglePower(Player player, String power) {
        if (!plugin.getConfig().getBoolean(
                "gui.admin-power-toggle", true
        )) {
            player.sendMessage(color("&cAdmin power toggle is disabled."));
            return;
        }

        String path = "powers." + power + ".enabled";

        boolean enabled = plugin.getConfig().getBoolean(
                path, true
        );

        plugin.getConfig().set(path, !enabled);
        plugin.saveConfig();

        player.sendMessage(color(
                "&d&lSPEAR ADMIN &7» &f" + formatPower(power)
                        + (!enabled ? " &aEnabled" : " &cDisabled")
        ));
    }

    public int getKills(Player player) {
        return player.getPersistentDataContainer().getOrDefault(
                killsKey,
                PersistentDataType.INTEGER,
                0
        );
    }

    public String getSelectedPower(Player player) {
        return player.getPersistentDataContainer().getOrDefault(
                selectedPowerKey,
                PersistentDataType.STRING,
                "None"
        );
    }

    private String formatPower(String power) {
        return switch (power) {
            case "fireball" -> "Fireball";
            case "lightning" -> "Lightning";
            case "wind" -> "Wind";
            case "shadow" -> "Shadow";
            case "fly" -> "Flight";
            case "teleport" -> "Teleport";
            case "wither" -> "Wither Summoning";
            default -> power;
        };
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    private static final class PowerGUIHolder implements InventoryHolder {

        private Inventory inventory;

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}
