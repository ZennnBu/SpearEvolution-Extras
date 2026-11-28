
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

    public SpearCommand(SpearEvolutionExtras plugin) {
        this.plugin = plugin;
        this.spearKey = new NamespacedKey(plugin, "spear");
        this.glowKey = new NamespacedKey(plugin, "glow");
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by a player.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "glow" -> toggleGlow(player);

            case "powers" -> {
                player.sendMessage(color("&5&lSpearEvolution &d&lExtras"));
                player.sendMessage(color("&7Power system is being prepared."));
                player.sendMessage(color("&fAvailable powers:"));
                player.sendMessage(color("&cFireball &7| &eLightning &7| &bWind"));
                player.sendMessage(color("&5Shadow &7| &aFlight &7| &8Wither"));
                player.sendMessage(color("&dTeleport"));
            }

            default -> sendHelp(player);
        }

        return true;
    }

    private void toggleGlow(Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();

        if (item.getType().isAir()) {
            player.sendMessage(color("&cHold your Spear first."));
            return;
        }

        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            player.sendMessage(color("&cThis item cannot be used as a Spear."));
            return;
        }

        Byte spearTag = meta.getPersistentDataContainer().get(
                spearKey,
                PersistentDataType.BYTE
        );

        if (spearTag == null || spearTag != (byte) 1) {
            player.sendMessage(color("&cHold your Spear first."));
            return;
        }

        Byte currentGlow = meta.getPersistentDataContainer().get(
                glowKey,
                PersistentDataType.BYTE
        );

        boolean newGlow = currentGlow == null || currentGlow != (byte) 1;

        meta.getPersistentDataContainer().set(
                glowKey,
                PersistentDataType.BYTE,
                newGlow ? (byte) 1 : (byte) 0
        );

        meta.setEnchantmentGlintOverride(newGlow);
        item.setItemMeta(meta);

        player.sendMessage(
                color(newGlow
                        ? "&d&lSPEAR GLOW &7» &aEnabled"
                        : "&d&lSPEAR GLOW &7» &cDisabled")
        );
    }

    private void sendHelp(Player player) {
        player.sendMessage(color("&5&lSpearEvolution Extras"));
        player.sendMessage(color("&d/spear glow &7- Toggle Spear glow"));
        player.sendMessage(color("&d/spear powers &7- View Spear powers"));
        player.sendMessage(color("&d/spear powers <power> &7- Use a power"));
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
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
            completions.add("glow");
            completions.add("powers");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("powers")) {
            completions.add("fireball");
            completions.add("lightning");
            completions.add("wind");
            completions.add("shadow");
            completions.add("fly");
            completions.add("wither");
            completions.add("teleport");
        }

        String input = args[args.length - 1].toLowerCase();

        completions.removeIf(value -> !value.startsWith(input));

        return completions;
    }
}
