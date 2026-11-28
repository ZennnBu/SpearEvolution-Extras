
package dev.aimvortex.spearevolutionextras;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class SpearKillStorage {

    private final SpearEvolutionExtras plugin;
    private final File file;
    private final YamlConfiguration data;

    public SpearKillStorage(SpearEvolutionExtras plugin) {
        this.plugin = plugin;

        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }

        this.file = new File(plugin.getDataFolder(), "spearkills.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public int getKills(UUID uuid) {
        return data.getInt("players." + uuid + ".kills", 0);
    }

    public int recordKill(Player player) {
        UUID uuid = player.getUniqueId();

        String path = "players." + uuid;

        int newKills = getKills(uuid) + 1;

        data.set(path + ".name", player.getName());
        data.set(path + ".kills", newKills);

        save();

        return newKills;
    }

    public List<KillEntry> getTopPlayers(int limit) {
        List<KillEntry> entries = new ArrayList<>();

        ConfigurationSection playersSection =
                data.getConfigurationSection("players");

        if (playersSection == null) {
            return entries;
        }

        for (String uuidText : playersSection.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(uuidText);

                String path = "players." + uuidText;

                String name = data.getString(
                        path + ".name", "Unknown"
                );

                int kills = data.getInt(path + ".kills", 0);

                entries.add(new KillEntry(uuid, name, kills));

            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning(
                        "Invalid UUID in spearkills.yml: " + uuidText
                );
            }
        }

        entries.sort(
                Comparator.comparingInt(KillEntry::kills).reversed()
        );

        if (limit > 0 && entries.size() > limit) {
            return new ArrayList<>(entries.subList(0, limit));
        }

        return entries;
    }

    private void save() {
        try {
            data.save(file);
        } catch (IOException exception) {
            plugin.getLogger().severe(
                    "Could not save spearkills.yml: "
                            + exception.getMessage()
            );
        }
    }

    public record KillEntry(UUID uuid, String name, int kills) {
    }
}
