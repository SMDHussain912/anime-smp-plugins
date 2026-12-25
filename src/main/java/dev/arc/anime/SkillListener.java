package dev.arc.anime;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Right click casts the selected move. Sneak + right click picks the next one. */
public final class SkillListener implements Listener {

    private final AnimePlugin plugin;
    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Integer> selected = new HashMap<>();

    public SkillListener(AnimePlugin plugin) {
        this.plugin = plugin;
    }

    public ItemStack weapon() {
        Season season = plugin.season();
        ItemStack item = new ItemStack(season.weapon());
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(season.weaponName(), NamedTextColor.AQUA));
        meta.lore(List.of(
                Component.text("Right click: use move", NamedTextColor.GRAY),
                Component.text("Sneak + right click: next move", NamedTextColor.GRAY)));
        meta.getPersistentDataContainer().set(plugin.key("weapon"), PersistentDataType.STRING, season.id());
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler
    public void onUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        String seasonId = item.getItemMeta().getPersistentDataContainer()
                .get(plugin.key("weapon"), PersistentDataType.STRING);
        Player player = event.getPlayer();
        Season season = plugin.season();
        if (!season.id().equals(seasonId) || season.moves().isEmpty()) return;
        if (!plugin.life().isAlive(player)) return;

        int index = selected.getOrDefault(player.getUniqueId(), 0) % season.moves().size();
        if (player.isSneaking()) {
            index = (index + 1) % season.moves().size();
            selected.put(player.getUniqueId(), index);
            player.sendActionBar(Component.text("Move: " + season.moves().get(index).name(), NamedTextColor.AQUA));
            return;
        }

        Move move = season.moves().get(index);
        String key = player.getUniqueId() + ":" + season.id() + ":" + move.id();
        long now = System.currentTimeMillis();
        long readyAt = cooldowns.getOrDefault(key, 0L);
        if (now < readyAt) {
            long seconds = (readyAt - now + 999) / 1000;
            player.sendActionBar(Component.text(move.name() + " ready in " + seconds + "s", NamedTextColor.RED));
            return;
        }
        cooldowns.put(key, now + move.cooldown() * 1000L);
        cast(player, move);
        player.sendActionBar(Component.text(move.name(), NamedTextColor.GREEN));
    }

    private void cast(Player player, Move move) {
        Vector look = player.getLocation().getDirection().normalize();
        switch (move.type()) {
            case "slash" -> {
                puff(player.getEyeLocation().add(look.clone().multiply(2)), move, 40, 1.0);
                hitNear(player, move, move.range(), true);
            }
            case "burst" -> {
                puff(player.getLocation().add(0, 1, 0), move, 80, move.range() / 2);
                hitNear(player, move, move.range(), false);
            }
            case "dash" -> {
                player.setVelocity(look.clone().multiply(move.power()).setY(0.2));
                puff(player.getLocation().add(0, 1, 0), move, 30, 0.5);
                hitNear(player, move, move.range(), true);
            }
            case "leap" -> {
                player.setVelocity(look.clone().multiply(0.4).setY(move.power()));
                puff(player.getLocation(), move, 30, 0.6);
                hitNear(player, move, move.range(), false);
            }
            case "beam" -> beam(player, move, look);
            case "buff" -> {
                int ticks = (int) (move.power() * 20);
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, ticks, 1));
                player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, ticks, 0));
                puff(player.getLocation().add(0, 1, 0), move, 50, 0.8);
            }
            default -> plugin.getLogger().warning("Unknown move type: " + move.type());
        }
    }

    private void puff(Location at, Move move, int count, double spread) {
        at.getWorld().spawnParticle(move.particle(), at, count, spread, spread / 2, spread, 0.02);
    }

    private void hitNear(Player player, Move move, double range, boolean frontOnly) {
        if (move.damage() <= 0) return;
        Vector look = player.getLocation().getDirection().normalize();
        for (var entity : player.getNearbyEntities(range, range, range)) {
            if (!(entity instanceof LivingEntity target)) continue;
            if (frontOnly) {
                Vector to = target.getLocation().toVector().subtract(player.getLocation().toVector());
                if (to.lengthSquared() > 0 && to.normalize().dot(look) < 0.4) continue;
            }
            if (!player.hasLineOfSight(target)) continue;
            target.damage(move.damage(), player);
        }
    }

    private void beam(Player player, Move move, Vector look) {
        Location point = player.getEyeLocation();
        for (double travelled = 0; travelled < move.range(); travelled += 0.5) {
            point.add(look.clone().multiply(0.5));
            if (point.getBlock().getType().isSolid()) return;
            point.getWorld().spawnParticle(move.particle(), point, 3, 0.1, 0.1, 0.1, 0);
            for (var entity : point.getWorld().getNearbyEntities(point, 0.6, 0.6, 0.6)) {
                if (entity instanceof LivingEntity target && !target.equals(player)) {
                    target.damage(move.damage(), player);
                    return;
                }
            }
        }
    }
}
