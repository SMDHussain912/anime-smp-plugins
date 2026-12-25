package dev.arc.anime;

import org.bukkit.Particle;

/** One skill, fully described by the season file. */
public record Move(String id, String name, String type, double damage, int cooldown,
                   double range, double power, Particle particle) {
}
