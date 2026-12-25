# Season-DemonSlayer

Season 1 add-on. Depends on AnimeCore.

## Slayers

Start with one water style and three moves.

| Move | Effect | Damage | Cooldown |
| --- | --- | --- | --- |
| Surface Cut | forward slash in an arc | 6 | 8 s |
| Water Wheel | jump and spin | 7 | 14 s |
| Flowing Step | short dash | 0 | 10 s |

Add flame and thunder styles only after the first playtest.

## Demons

- Speed and Strength at night.
- Burn in daytime under open sky (not in rain or shade). Check once per second.
- One blood art each, built on the same `Skill` interface.

## Bosses

- Two Upper Moons at launch, then more.
- A strong demon player can challenge one and take its rank.
- Demon king finale: unlocks after the Upper Moons fall, has phases, and can only be finished at sunrise.

## Events

- **Blood Moon:** stronger demons, double rewards.
- **Blue Spider Lily:** hidden item that lets one demon walk in sunlight. It drops on death.

## Resource pack

- 2 sword models, 1 lily item, a few sounds.
- Pack format 34, using `custom_model_data` on vanilla items.
- Only art made by the team or used with permission.

## Config

```yaml
moves:
  surface_cut:
    damage: 6
    cooldown: 8
    range: 5
sunlight:
  fire_ticks: 40
```

## Done when

- [ ] All three moves work and respect cooldowns
- [ ] Demons burn by day and not in shade
- [ ] A second move was added without editing AnimeCore
- [ ] 5-6 testers want to play again
