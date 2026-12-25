package dev.arc.anime;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Downed state, the turn-or-die choice, one-life rules and sunlight. */
public final class LifeManager implements Listener {

    private static final String ALIVE = "alive";
    private static final String DOWNED = "downed";
    private static final String DEAD = "dead";

    private final AnimePlugin plugin;
    private final Map<UUID, BukkitTask> timers = new HashMap<>();

    public LifeManager(AnimePlugin plugin) {
        this.plugin = plugin;
    }

    // ---- saved player state ----

    private String read(Player player, String name, String fallback) {
        return player.getPersistentDataContainer()
                .getOrDefault(plugin.key(name), PersistentDataType.STRING, fallback);
    }

    private void write(Player player, String name, String value) {
        player.getPersistentDataContainer().set(plugin.key(name), PersistentDataType.STRING, value);
    }

    public boolean isAlive(Player player) {
        return ALIVE.equals(read(player, "state", ALIVE));
    }

    private boolean isDowned(Player player) {
        return DOWNED.equals(read(player, "state", ALIVE));
    }

    public boolean isTurned(Player player) {
        return "turned".equals(read(player, "faction", "human"));
    }

    public String describe(Player player) {
        Season season = plugin.season();
        String faction = isTurned(player) ? season.turnedName() : season.humanName();
        return season.name() + " | " + faction + " | " + read(player, "state", ALIVE);
    }

    /** A new season, or an admin reset, gives a fresh start. */
    public void reset(Player player) {
        cancelTimer(player);
        write(player, "state", ALIVE);
        write(player, "faction", "human");
        write(player, "season", plugin.season().id());
        if (player.getGameMode() == GameMode.SPECTATOR) player.setGameMode(GameMode.SURVIVAL);
    }

    public void syncSeason(Player player) {
        if (!plugin.season().id().equals(read(player, "season", ""))) reset(player);
    }

    // ---- going down ----

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event instanceof EntityDamageByEntityEvent hit
                && hit.getDamager() instanceof Player attacker && isDowned(attacker)) {
            event.setCancelled(true);
            return;
        }
        if (!(event.getEntity() instanceof Player player)) return;
        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.KILL || cause == EntityDamageEvent.DamageCause.VOID) return;
        if (isDowned(player)) {
            event.setCancelled(true);
            return;
        }
        if (!(event instanceof EntityDamageByEntityEvent hit) || !canTurnOthers(hit.getDamager())) return;
        if (isTurned(player) || event.getFinalDamage() < player.getHealth()) return;
        var inventory = player.getInventory();
        if (inventory.getItemInMainHand().getType().name().equals("TOTEM_OF_UNDYING")
                || inventory.getItemInOffHand().getType().name().equals("TOTEM_OF_UNDYING")) return;

        event.setCancelled(true);
        down(player);
    }

    private boolean canTurnOthers(Entity damager) {
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter) {
            damager = shooter;
        }
        if (damager instanceof Player player) return isTurned(player);
        return damager.getPersistentDataContainer().has(plugin.key("boss"), PersistentDataType.BYTE);
    }

    private void down(Player player) {
        write(player, "state", DOWNED);
        player.setHealth(1);
        player.setFireTicks(0);
        offerChoice(player);
    }

    private void offerChoice(Player player) {
        cancelTimer(player);
        int seconds = plugin.getConfig().getInt("downed.choice-seconds", 30);
        player.sendMessage(Component.text("You are down. Choose within " + seconds + " seconds:", NamedTextColor.RED));
        player.sendMessage(Component.text("[Become a " + plugin.season().turnedName() + "]", NamedTextColor.DARK_PURPLE)
                .clickEvent(ClickEvent.runCommand("/anime choose turn")));
        player.sendMessage(Component.text("[Die]", NamedTextColor.GRAY)
                .clickEvent(ClickEvent.runCommand("/anime choose die")));
        timers.put(player.getUniqueId(),
                Bukkit.getScheduler().runTaskLater(plugin, () -> die(player), seconds * 20L));
    }

    public void choose(Player player, boolean turn) {
        if (!isDowned(player)) return;
        if (!turn) {
            die(player);
            return;
        }
        long turned = Bukkit.getOnlinePlayers().stream().filter(this::isTurned).count();
        int percent = plugin.getConfig().getInt("factions.turned-cap-percent", 30);
        long cap = Math.max(1, Bukkit.getOnlinePlayers().size() * percent / 100);
        if (turned >= cap) {
            player.sendMessage(Component.text("That side is full. Only death remains.", NamedTextColor.RED));
            return;
        }
        cancelTimer(player);
        write(player, "state", ALIVE);
        write(player, "faction", "turned");
        player.setHealth(player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).getValue());
        Bukkit.broadcast(Component.text(player.getName() + " became a " + plugin.season().turnedName() + "!",
                NamedTextColor.DARK_PURPLE));
    }

    private void die(Player player) {
        cancelTimer(player);
        markDead(player);
        player.getInventory().clear();
        player.setLevel(0);
        player.setExp(0);
        player.setGameMode(GameMode.SPECTATOR);
        Bukkit.broadcast(Component.text(player.getName() + " has fallen.", NamedTextColor.GRAY));
    }

    private void markDead(Player player) {
        long minutes = plugin.getConfig().getLong("death.spectate-minutes", 2880);
        write(player, "state", DEAD);
        write(player, "faction", "human");
        write(player, "until", Long.toString(System.currentTimeMillis() + minutes * 60_000));
    }

    private void revive(Player player) {
        reset(player);
        player.teleport(Bukkit.getWorlds().get(0).getSpawnLocation());
        player.setHealth(player.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).getValue());
        player.sendMessage(Component.text("You return as a nobody. Make a new name.", NamedTextColor.GREEN));
    }

    private void cancelTimer(Player player) {
        BukkitTask task = timers.remove(player.getUniqueId());
        if (task != null) task.cancel();
    }

    // ---- restrictions while downed ----

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!isDowned(event.getPlayer())) return;
        var from = event.getFrom();
        var to = event.getTo();
        if (from.getX() != to.getX() || from.getZ() != to.getZ() || to.getY() > from.getY()) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (isDowned(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (isDowned(event.getPlayer())) event.setCancelled(true);
    }

    @EventHandler
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (isDowned(event.getPlayer()) && !event.getMessage().startsWith("/anime choose ")) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onTarget(EntityTargetEvent event) {
        if (event.getTarget() instanceof Player player && isDowned(player)) event.setCancelled(true);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        syncSeason(player);
        if (isDowned(player)) offerChoice(player);
        else if (DEAD.equals(read(player, "state", ALIVE))) player.setGameMode(GameMode.SPECTATOR);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        cancelTimer(player);
        // Logging out to dodge the choice counts as death. A server restart does not.
        if (isDowned(player) && !Bukkit.isStopping()) {
            markDead(player);
            player.getInventory().clear();
            player.setLevel(0);
            player.setExp(0);
        }
    }

    // ---- once a second ----

    public void tick() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            String state = read(player, "state", ALIVE);
            if (DEAD.equals(state)) {
                if (System.currentTimeMillis() >= Long.parseLong(read(player, "until", "0"))) revive(player);
                continue;
            }
            if (!ALIVE.equals(state) || !plugin.season().sunlightBurns() || !isTurned(player)) continue;
            if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) continue;
            World world = player.getWorld();
            if (world.getEnvironment() != World.Environment.NORMAL) continue;
            boolean day = world.getTime() < 12300;
            if (day && !world.hasStorm() && player.getLocation().getBlock().getLightFromSky() >= 15) {
                player.setFireTicks(40);
            } else if (!day) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 60, 0));
                player.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 60, 0));
            }
        }
    }
}
