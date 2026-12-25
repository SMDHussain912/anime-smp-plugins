# Anime SMP Plugins

One Paper 1.21.1 plugin, **AnimeCore**, that runs every anime season from a config file. Plugins and a resource pack only, no client mods.

> Status: first engine, not yet tested in game.

## Get the jar

Open the **Actions** tab, pick the latest green **build** run and download the `AnimeCore` artifact. Unzip it and put the jar in the server's `plugins/` folder.

Use a **test server**: choosing death clears that player's inventory and XP.

## Commands

| Command | What it does |
| --- | --- |
| `/anime weapon` | get the season weapon |
| `/anime stats` | your faction and state |
| `/anime boss` | admin: spawn a test boss |
| `/anime season <id>` | admin: switch anime |
| `/anime reset <player>` | admin: fresh start |
| `/anime reload` | admin: reload configs |

## Customising

Edit `plugins/AnimeCore/seasons/<id>.yml`, then run `/anime reload`. Move types: `slash`, `burst`, `dash`, `leap`, `beam`, `buff`. A new anime that only needs these types also needs its id added to `Season.IDS`.

## Test checklist

- [ ] Weapon works, cooldowns show, sneak switches moves
- [ ] Being knocked out by the boss shows the choice
- [ ] Turning, dying and logging out while down all behave
- [ ] Demons burn in sunlight
- [ ] Season switching works

## Plans

The [docs](docs/) folder holds the longer plan. The code now uses one plugin with season files instead of one jar per anime.

Anime is inspiration only. Not affiliated with any anime rights holder, Mojang or Microsoft.
