package dev.arc.anime;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Everything that makes one anime season different. */
public record Season(String id, String name, String humanName, String turnedName, boolean sunlightBurns,
                     Material weapon, String weaponName, String bossName, double bossHealth,
                     double bossScale, double bossDamage, double bossHitCap, List<Move> moves) {

    public static final List<String> IDS = List.of(
            "demon_slayer", "solo_leveling", "jjk", "aot", "naruto", "one_piece",
            "sao", "chainsaw_man", "kaiju", "dandadan", "frieren");

    public static void saveDefaults(AnimePlugin plugin) {
        for (String id : IDS) {
            String path = "seasons/" + id + ".yml";
            if (!new File(plugin.getDataFolder(), path).exists()) {
                plugin.saveResource(path, false);
            }
        }
    }

    public static Season load(AnimePlugin plugin, String id) {
        File file = new File(plugin.getDataFolder(), "seasons/" + id + ".yml");
        if (!file.exists()) {
            plugin.getLogger().warning("Season file not found: " + id + ". Using demon_slayer.");
            id = "demon_slayer";
            file = new File(plugin.getDataFolder(), "seasons/demon_slayer.yml");
        }
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);

        List<Move> moves = new ArrayList<>();
        ConfigurationSection section = yml.getConfigurationSection("moves");
        if (section != null) {
            for (String moveId : section.getKeys(false)) {
                ConfigurationSection m = section.getConfigurationSection(moveId);
                if (m == null) continue;
                moves.add(new Move(moveId,
                        m.getString("name", moveId),
                        m.getString("type", "slash").toLowerCase(Locale.ROOT),
                        m.getDouble("damage", 4),
                        m.getInt("cooldown", 8),
                        m.getDouble("range", 4),
                        m.getDouble("power", 1),
                        particle(plugin, m.getString("particle", "CRIT"))));
            }
        }

        Material weapon = Material.matchMaterial(yml.getString("weapon.material", "IRON_SWORD"));
        return new Season(id,
                yml.getString("name", id),
                yml.getString("factions.human", "Human"),
                yml.getString("factions.turned", "Turned"),
                yml.getBoolean("sunlight-burns", false),
                weapon == null ? Material.IRON_SWORD : weapon,
                yml.getString("weapon.name", "Season Blade"),
                yml.getString("boss.name", "Boss"),
                yml.getDouble("boss.health", 100),
                yml.getDouble("boss.scale", 1.5),
                yml.getDouble("boss.damage", 8),
                yml.getDouble("boss.max-damage-per-hit", 12),
                List.copyOf(moves));
    }

    private static Particle particle(AnimePlugin plugin, String name) {
        try {
            Particle particle = Particle.valueOf(name.toUpperCase(Locale.ROOT));
            // Particles that need extra data would throw when spawned.
            if (particle.getDataType() == Void.class) return particle;
        } catch (IllegalArgumentException ignored) {
            // fall through to the warning
        }
        plugin.getLogger().warning("Unsupported particle: " + name);
        return Particle.CRIT;
    }
}
