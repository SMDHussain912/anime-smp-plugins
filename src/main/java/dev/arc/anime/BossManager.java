package dev.arc.anime;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Husk;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.persistence.PersistentDataType;

/** A simple test boss. Husks do not burn in daylight. */
public final class BossManager implements Listener {

    private final AnimePlugin plugin;

    public BossManager(AnimePlugin plugin) {
        this.plugin = plugin;
    }

    public void spawn(Location location) {
        Season season = plugin.season();
        Husk boss = (Husk) location.getWorld().spawnEntity(location, EntityType.HUSK);
        boss.getAttribute(Attribute.GENERIC_MAX_HEALTH).setBaseValue(season.bossHealth());
        boss.setHealth(season.bossHealth());
        boss.getAttribute(Attribute.GENERIC_SCALE).setBaseValue(season.bossScale());
        boss.getAttribute(Attribute.GENERIC_ATTACK_DAMAGE).setBaseValue(season.bossDamage());
        boss.customName(Component.text(season.bossName(), NamedTextColor.RED));
        boss.setCustomNameVisible(true);
        boss.setRemoveWhenFarAway(false);
        boss.getPersistentDataContainer().set(plugin.key("boss"), PersistentDataType.BYTE, (byte) 1);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBossHurt(EntityDamageEvent event) {
        if (event.getCause() == EntityDamageEvent.DamageCause.KILL) return;
        if (!event.getEntity().getPersistentDataContainer().has(plugin.key("boss"), PersistentDataType.BYTE)) return;
        event.setDamage(Math.min(event.getDamage(), plugin.season().bossHitCap()));
    }
}
