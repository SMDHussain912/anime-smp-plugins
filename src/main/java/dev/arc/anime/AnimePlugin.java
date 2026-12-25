package dev.arc.anime;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;

public final class AnimePlugin extends JavaPlugin {

    private Season season;
    private LifeManager life;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Season.saveDefaults(this);
        season = Season.load(this, getConfig().getString("season", "demon_slayer"));

        life = new LifeManager(this);
        SkillListener skills = new SkillListener(this);
        BossManager bosses = new BossManager(this);

        getServer().getPluginManager().registerEvents(life, this);
        getServer().getPluginManager().registerEvents(skills, this);
        getServer().getPluginManager().registerEvents(bosses, this);

        AnimeCommand command = new AnimeCommand(this, skills, bosses);
        getCommand("anime").setExecutor(command);
        getCommand("anime").setTabCompleter(command);

        getServer().getScheduler().runTaskTimer(this, life::tick, 20L, 20L);
        getLogger().info("Loaded season: " + season.name());
    }

    public Season season() {
        return season;
    }

    public LifeManager life() {
        return life;
    }

    public NamespacedKey key(String name) {
        return new NamespacedKey(this, name);
    }

    public void useSeason(String id) {
        getConfig().set("season", id);
        saveConfig();
        season = Season.load(this, id);
        getServer().getOnlinePlayers().forEach(life::syncSeason);
    }

    public void reloadAll() {
        reloadConfig();
        season = Season.load(this, getConfig().getString("season", "demon_slayer"));
    }
}
