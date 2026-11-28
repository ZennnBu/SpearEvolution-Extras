
package dev.aimvortex.spearevolutionextras;

import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class SpearCommand implements CommandExecutor, TabCompleter {

    private final SpearEvolutionExtras plugin;
    private final NamespacedKey spearKey;
    private final NamespacedKey glowKey;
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

    public SpearCommand(SpearEvolutionExtras plugin) {
        this.plugin = plugin;
        this.spearKey = new NamespacedKey(plugin, "spear");
        this.glowKey = new NamespacedKey(plugin, "glow");
        this.selectedPowerKey = new NamespacedKey(
                plugin, "selected_power"
        );
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(
                    "This command can only be used by a player."
            );
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "gui" -> plugin.getPowerGUI().open(player);

            case "glow" -> toggleGlow(player);

            case "powers" -> {
                if (args.length == 1) {
                    plugin.getPowerGUI().open(player);
                } else {
                    showPowerStatus(
                            player,
                            args[1].toLowerCase()
                    );
                }
            }

            case "select" -> {
                if (args.length < 2) {
                    player.sendMessage(color(
                            "&cUsage: /spear select <power>"
                    ));
                } else {
                    selectPower(
                            player,
                            args[1].toLowerCase()
                    );
                }
            }

            case "power" -> useSelectedPower(player);

            case "kills" -> player.sendMessage(color(
                    "&d&lSPEARKILLS &7» &f"
                            + plugin.getPowerGUI().getKills(player)
            ));

            case "top" -> showLeaderboard(player);

            default -> sendHelp(player);
        }

        return true;
    }

    private void toggleGlow(Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();

        if (item.getType().isAir()) {
            player.sendMessage(color(
                    "&cHold your Evolution Spear first."
            ));
            return;
        }

        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            player.sendMessage(color(
                    "&cThis item cannot be used as a Spear."
            ));
            return;
        }

        Byte spearTag = meta.getPersistentDataContainer().get(
                spearKey,
                PersistentDataType.BYTE
        );

        if (spearTag == null || spearTag != (byte) 1) {
            player.sendMessage(color(
                    "&cHold your Evolution Spear first."
            ));
            return;
        }

        Byte currentGlow = meta.getPersistentDataContainer().get(
                glowKey,
                PersistentDataType.BYTE
        );

        boolean newGlow = currentGlow == null
                || currentGlow != (byte) 1;

        meta.getPersistentDataContainer().set(
                glowKey,
                PersistentDataType.BYTE,
                newGlow ? (byte) 1 : (byte) 0
        );

        meta.setEnchantmentGlintOverride(newGlow);
        item.setItemMeta(meta);

        player.sendMessage(color(
                newGlow
                        ? "&d&lSPEAR GLOW &7» &aEnabled"
                        : "&d&lSPEAR GLOW &7» &cDisabled"
        ));
    }

    private void selectPower(Player player, String power) {
        if (!isValidPower(power)) {
            player.sendMessage(color(
                    "&cUnknown power. Use &f/spear powers"
            ));
            return;
        }

        String path = "powers." + power;

        if (!plugin.getConfig().getBoolean(
                path + ".enabled", true
        )) {
            player.sendMessage(color(
                    "&cThis power is disabled by the admin."
            ));
            return;
        }

        int kills = plugin.getPowerGUI().getKills(player);

        int requiredKills = plugin.getConfig().getInt(
                path + ".unlock-kills",
                Integer.MAX_VALUE
        );

        if (kills < requiredKills) {
            player.sendMessage(color(
                    "&cLocked! You need &f"
                            + (requiredKills - kills)
                            + " &cmore kills."
            ));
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
    }

    private void useSelectedPower(Player player) {
        String selected = plugin.getPowerGUI()
                .getSelectedPower(player);

        if (selected.equalsIgnoreCase("None")) {
            player.sendMessage(color(
                    "&cYou haven't selected a power yet."
            ));

            player.sendMessage(color(
                    "&7Use &d/spear gui &7to select an unlocked power."
            ));
            return;
        }

        plugin.getPowerManager().activate(
                player,
                selected
        );
    }

    private void showPowerStatus(
            Player player,
            String power
    ) {
        if (!isValidPower(power)) {
            player.sendMessage(color(
                    "&cUnknown power. Use &f/spear powers"
            ));
            return;
        }

        String path = "powers." + power;

        if (!plugin.getConfig().getBoolean(
                path + ".enabled", true
        )) {
            player.sendMessage(color(
                    "&cThis power is disabled."
            ));
            return;
        }

        int kills = plugin.getPowerGUI().getKills(player);

        int requiredKills = plugin.getConfig().getInt(
                path + ".unlock-kills",
                Integer.MAX_VALUE
        );

        player.sendMessage(color(
                "&5&lPOWER: &d" + formatPower(power)
        ));

        player.sendMessage(color(
                "&7Your SpearKills: &f" + kills
        ));

        player.sendMessage(color(
                "&7Required kills: &f" + requiredKills
        ));

        if (kills >= requiredKills) {
            player.sendMessage(color(
                    "&aStatus: Unlocked"
            ));
        } else {
            player.sendMessage(color(
                    "&cLocked! You need &f"
                            + (requiredKills - kills)
                            + " &cmore kills."
            ));
        }
    }

    private void showLeaderboard(Player player) {
        int limit = plugin.getConfig().getInt(
                "leaderboard.top-players", 10
        );

        List<SpearKillStorage.KillEntry> entries =
                plugin.getKillStorage().getTopPlayers(limit);

        player.sendMessage(color(
                "&d&lSPEARKILLS LEADERBOARD"
        ));

        if (entries.isEmpty()) {
            player.sendMessage(color(
                    "&7No recorded SpearKills yet."
            ));
            return;
        }

        int rank = 1;

        for (SpearKillStorage.KillEntry entry : entries) {
            player.sendMessage(color(
                    "&e#" + rank
                            + " &f" + entry.name()
                            + " &7- &d" + entry.kills()
            ));

            rank++;
        }
    }

    private boolean isValidPower(String power) {
        for (String available : powers) {
            if (available.equalsIgnoreCase(power)) {
                return true;
            }
        }

        return false;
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

    private void sendHelp(Player player) {
        player.sendMessage(color(
                "&5&lSpearEvolution &d&lExtras"
        ));

        player.sendMessage(color(
                "&d/spear gui &7- Open power GUI"
        ));

        player.sendMessage(color(
                "&d/spear glow &7- Toggle Spear glow"
        ));

        player.sendMessage(color(
                "&d/spear powers &7- View powers GUI"
        ));

        player.sendMessage(color(
                "&d/spear powers <power> &7- Check power"
        ));

        player.sendMessage(color(
                "&d/spear select <power> &7- Select unlocked power"
        ));

        player.sendMessage(color(
                "&d/spear power &7- Use selected power"
        ));

        player.sendMessage(color(
                "&d/spear kills &7- View your SpearKills"
        ));

        player.sendMessage(color(
                "&d/spear top &7- Persistent SpearKills leaderboard"
        ));
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes(
                '&', message
        );
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(List.of(
                    "gui",
                    "glow",
                    "powers",
                    "select",
                    "power",
                    "kills",
                    "top"
            ));
        } else if (args.length == 2
                && (args[0].equalsIgnoreCase("select")
                || args[0].equalsIgnoreCase("powers"))) {
            completions.addAll(List.of(powers));
        }

        String input = args[args.length - 1].toLowerCase();

        completions.removeIf(
                value -> !value.startsWith(input)
        );

        return completions;
    }
}
