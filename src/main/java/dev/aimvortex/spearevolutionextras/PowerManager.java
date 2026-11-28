
package dev.aimvortex.spearevolutionextras;

import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.SmallFireball;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PowerManager {

    private final SpearEvolutionExtras plugin;
    private final NamespacedKey spearKey;
    private final NamespacedKey killsKey;

    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();

    public PowerManager(SpearEvolutionExtras plugin) {
        this.plugin = plugin;
        this.spearKey = new NamespacedKey(plugin, "spear");
        this.killsKey = new NamespacedKey(plugin, "kills");
    }

    public void activate(Player player, String power) {
        String path = "powers." + power;

        if (!plugin.getConfig().getBoolean(path + ".enabled", true)) {
            player.sendMessage(color("&cThis power is disabled."));
            return;
        }

        if (!isHoldingSpear(player)) {
            player.sendMessage(color("&cHold your Evolution Spear in your main hand."));
            return;
        }

        int kills = player.getPersistentDataContainer().getOrDefault(
                killsKey,
                PersistentDataType.INTEGER,
                0
        );

        int requiredKills = plugin.getConfig().getInt(
                path + ".unlock-kills", Integer.MAX_VALUE
        );

        if (kills < requiredKills) {
            player.sendMessage(color(
                    "&cLocked! You need &f"
                            + (requiredKills - kills) + " &cmore kills."
            ));
            return;
        }

        if (isOnCooldown(player, power)) {
            long remaining = getRemainingCooldown(player, power);
            player.sendMessage(color(
                    "&cPower cooldown: &f" + remaining + "s"
            ));
            return;
        }

        boolean success = switch (power) {
            case "fireball" -> useFireball(player);
            case "lightning" -> useLightning(player);
            case "wind" -> useWind(player);
            case "shadow" -> useShadow(player);
            case "fly" -> useFly(player);
            case "teleport" -> useTeleport(player);
            case "wither" -> useWither(player);
            default -> false;
        };

        if (!success) {
            return;
        }

        int cooldown = plugin.getConfig().getInt(
                path + ".cooldown-seconds", 5
        );

        setCooldown(player, power, cooldown);

        player.sendMessage(color(
                "&d&lSPEAR POWER &7» &aActivated: &f"
                        + formatPower(power)
        ));
    }

    private boolean isHoldingSpear(Player player) {
        if (player.getInventory().getItemInMainHand().getType().isAir()) {
            return false;
        }

        var meta = player.getInventory().getItemInMainHand().getItemMeta();

        if (meta == null) {
            return false;
        }

        Byte tag = meta.getPersistentDataContainer().get(
                spearKey,
                PersistentDataType.BYTE
        );

        return tag != null && tag == (byte) 1;
    }

    private boolean useFireball(Player player) {
        SmallFireball fireball = player.launchProjectile(SmallFireball.class);
        fireball.setIsIncendiary(false);
        fireball.setYield(1.0F);
        return true;
    }

    private boolean useLightning(Player player) {
        Block target = player.getTargetBlockExact(30);

        if (target == null) {
            player.sendMessage(color("&cLook at a block within 30 blocks."));
            return false;
        }

        player.getWorld().strikeLightning(target.getLocation().add(0.5, 1, 0.5));
        return true;
    }

    private boolean useWind(Player player) {
        Vector direction = player.getLocation().getDirection().normalize();

        for (Entity entity : player.getNearbyEntities(5, 4, 5)) {
            if (entity.equals(player)) {
                continue;
            }

            Vector push = direction.clone().multiply(1.5);
            push.setY(1.1);
            entity.setVelocity(push);
        }

        player.setVelocity(direction.multiply(-0.4).setY(0.7));
        return true;
    }

    private boolean useShadow(Player player) {
        int duration = plugin.getConfig().getInt(
                "powers.shadow.duration-seconds", 120
        );

        player.addPotionEffect(new PotionEffect(
                PotionEffectType.INVISIBILITY,
                duration * 20,
                0,
                false,
                false,
                true
        ));

        return true;
    }

    private boolean useFly(Player player) {
        if (player.getGameMode() == GameMode.CREATIVE
                || player.getGameMode() == GameMode.SPECTATOR) {
            player.sendMessage(color("&cFlight power is unnecessary in this game mode."));
            return false;
        }

        int duration = plugin.getConfig().getInt(
                "powers.fly.duration-seconds", 15
        );

        player.setAllowFlight(true);
        player.setFlying(true);

        plugin.getServer().getScheduler().runTaskLater(
                plugin,
                () -> {
                    if (!player.isOnline()) {
                        return;
                    }

                    player.setFlying(false);
                    player.setAllowFlight(false);
                    player.sendMessage(color("&cYour Spear flight has ended."));
                },
                duration * 20L
        );

        return true;
    }

    private boolean useTeleport(Player player) {
        Block target = player.getTargetBlockExact(30);

        if (target == null) {
            player.sendMessage(color("&cLook at a block within 30 blocks."));
            return false;
        }

        Block destination = target.getRelative(BlockFace.UP);

        if (!destination.isPassable()
                || !destination.getRelative(BlockFace.UP).isPassable()) {
            player.sendMessage(color("&cThe destination is not safe."));
            return false;
        }

        Location location = destination.getLocation().add(0.5, 0, 0.5);
        location.setYaw(player.getLocation().getYaw());
        location.setPitch(player.getLocation().getPitch());

        player.teleport(location);
        return true;
    }

    private boolean useWither(Player player) {
        Block target = player.getTargetBlockExact(30);

        if (target == null) {
            player.sendMessage(color("&cLook at a block within 30 blocks."));
            return false;
        }

        Location spawnLocation = target.getLocation().add(0.5, 2, 0.5);

        player.getWorld().spawnEntity(
                spawnLocation,
                EntityType.WITHER
        );

        return true;
    }

    private void setCooldown(Player player, String power, int seconds) {
        cooldowns.computeIfAbsent(
                player.getUniqueId(),
                key -> new HashMap<>()
        ).put(power, System.currentTimeMillis() + seconds * 1000L);
    }

    private boolean isOnCooldown(Player player, String power) {
        return getRemainingCooldown(player, power) > 0;
    }

    private long getRemainingCooldown(Player player, String power) {
        Map<String, Long> playerCooldowns =
                cooldowns.get(player.getUniqueId());

        if (playerCooldowns == null) {
            return 0;
        }

        Long endTime = playerCooldowns.get(power);

        if (endTime == null) {
            return 0;
        }

        return Math.max(0, (endTime - System.currentTimeMillis() + 999) / 1000);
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
}
