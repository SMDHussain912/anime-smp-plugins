# AnimeCore

The engine every season reuses. It knows nothing about any particular anime.

## Packages

```
core/src/main/java/.../core/
  AnimeCorePlugin.java
  api/        Skill, SkillRegistry, Faction, BossDefinition, events
  data/       PlayerData, PlayerRepository (SQLite)
  faction/    FactionService (with demon cap)
  downed/     DownedService, DownedListener
  skill/      SkillService, CooldownService, SkillListener
  boss/       BossService
  progress/   RankService, MasteryService
  command/    AnimeCommand
```

## Public API

```java
public interface Skill {
    String id();
    int cooldownSeconds();
    boolean canUse(Player player);
    void cast(Player player);
}

public interface SkillRegistry {
    void register(Skill skill);
    Optional<Skill> find(String id);
}
```

Core registers it in `onEnable`:

```java
getServer().getServicesManager()
        .register(SkillRegistry.class, registry, this, ServicePriority.Normal);
```

An add-on reads it and declares `depend: [AnimeCore]` in `plugin.yml`.

## Data (SQLite)

| Table | Columns |
| --- | --- |
| players | uuid, name, faction, rank, xp, state, spectate_until, season |
| mastery | uuid, skill_id, uses, level |
| history | id, uuid, event, detail, created_at |

- All database work runs on one background thread.
- Load a player in `AsyncPlayerPreLoginEvent`, save on change and on quit.
- Never call the Bukkit API from the database thread.

## Downed state

| State | Next |
| --- | --- |
| ALIVE | lethal hit from a demon: DOWNED |
| DOWNED | choose demon: ALIVE as demon |
| DOWNED | choose death, timeout or logout: DEAD |
| DEAD | spectator wait ends: ALIVE, fresh character |

Implementation notes:

- Listen to `EntityDamageEvent` at `HIGHEST` with `ignoreCancelled = true`.
- Lethal means `event.getFinalDamage() >= player.getHealth()`.
- Skip `VOID` and `KILL` causes, and let a held totem work as normal.
- While downed: no damage, no movement, no items, no commands except `/anime choose`.
- Save `DOWNED` to the database so a restart cannot be used to escape.
- A server shutdown is not a player logout: do not kill players for it.
- Show the choice as clickable chat that runs `/anime choose demon` or `/anime choose death`.

## Skills

- A skill item carries the style id in its persistent data container.
- Right click casts. Sneak and right click switches the move.
- Handle only the main hand, so one click casts once.
- The action bar shows the cooldown.

## Bosses

- Vanilla mob as the body, resized with `Attribute.GENERIC_SCALE`.
- Health scales with nearby players.
- Damage cap per hit, phases at health thresholds, boss bar.
- Tag boss entities so they can be cleaned up after a restart.

## Commands

| Command | Who |
| --- | --- |
| `/anime stats` | everyone |
| `/anime choose <demon\|death>` | downed players |
| `/anime admin reset <player>` | `animecore.admin` |
| `/anime admin boss spawn <id>` | `animecore.admin` |
| `/anime admin event start <id>` | `animecore.admin` |

## Config

```yaml
downed:
  choice_seconds: 30
factions:
  demon_cap_percent: 30
death:
  spectate_hours: 48
  final_week_permanent: true
```

These values are proposals. Tune them after testing.
