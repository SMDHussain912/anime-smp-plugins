package dev.arc.anime;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

public final class AnimeCommand implements CommandExecutor, TabCompleter {

    private final AnimePlugin plugin;
    private final SkillListener skills;
    private final BossManager bosses;

    public AnimeCommand(AnimePlugin plugin, SkillListener skills, BossManager bosses) {
        this.plugin = plugin;
        this.skills = skills;
        this.bosses = bosses;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) return false;
        switch (args[0].toLowerCase()) {
            case "weapon" -> {
                if (sender instanceof Player player && plugin.life().isAlive(player)) {
                    player.getInventory().addItem(skills.weapon());
                }
            }
            case "stats" -> {
                if (sender instanceof Player player) sender.sendMessage(plugin.life().describe(player));
            }
            case "choose" -> {
                if (sender instanceof Player player && args.length > 1) {
                    if (args[1].equals("turn")) plugin.life().choose(player, true);
                    else if (args[1].equals("die")) plugin.life().choose(player, false);
                }
            }
            case "season" -> {
                if (!admin(sender)) return true;
                if (args.length < 2 || !Season.IDS.contains(args[1])) {
                    sender.sendMessage("Seasons: " + String.join(", ", Season.IDS));
                } else {
                    plugin.useSeason(args[1]);
                    sender.sendMessage("Now running " + plugin.season().name() + ". Player states reset on join.");
                }
            }
            case "boss" -> {
                if (admin(sender) && sender instanceof Player player) bosses.spawn(player.getLocation());
            }
            case "reset" -> {
                if (!admin(sender) || args.length < 2) return true;
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) sender.sendMessage("That player is not online.");
                else plugin.life().reset(target);
            }
            case "reload" -> {
                if (!admin(sender)) return true;
                plugin.reloadAll();
                sender.sendMessage("AnimeCore reloaded.");
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private boolean admin(CommandSender sender) {
        if (sender.hasPermission("anime.admin")) return true;
        sender.sendMessage("You do not have permission.");
        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return List.of("weapon", "stats", "season", "boss", "reset", "reload");
        if (args.length == 2 && args[0].equalsIgnoreCase("season")) return Season.IDS;
        return null;
    }
}
