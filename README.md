# DragonMine Z: Lightman's Currency Support

DragonMine Z: Lightman's Currency Support gives the Dragon Ball side of your
pack a working economy by wiring it into Lightman's Currency. The traders in
Namek, at Capsule Corp and in the Demon World - and DMZ Sparking's saga
merchants - stop asking for plain emeralds and take coins instead, your
balance is counted in Zeni the way the series counts it, and the enemies you
fight drop those same coins when you take them down.

## What it does

**Trades take coins instead of emeralds.** Every DragonMine Z and DMZ
Sparking trade that costs or pays emeralds now costs and pays Lightman's
Currency coins - the same ladder of coins Lightman's uses everywhere else,
from a single copper coin upward. Only the emerald side of a trade changes,
on both what you hand over and what you receive; anything a trade asks for
in other items is left exactly as it was.

**Your money reads as Zeni.** Balances show up as Zeni totals: the standard
coin ladder counts as Zeni (Ƶ), chocolate coins as Choco Zeni (CƵ), and
antique coins as Antique Zeni (AƵ). One copper coin is worth one Zeni. This
naming is on by default, and a single server switch turns it off to put
Lightman's Currency's own display back, untouched.

**Only humanoid monsters drop coins.** By default the coin drops are
restricted to human-shaped foes: vanilla's zombies, skeletons and pillagers,
DragonMine Z's bandits, Red Ribbon soldiers and Frieza's troops, and the
humanoid fighters in DMZ Sparking all pay out - while beasts, dinosaurs,
dragons and other monsters drop nothing. Flip the switch and every mob on
Lightman's Currency's own drop lists pays again, exactly as that mod ships
them. Which mobs count as humanoid is kept in a datapack tag, so a pack can
add or remove entries without waiting for a mod update.

Drops follow Lightman's Currency's usual rules: the kill has to be yours,
and spawner-farmed or automated kills answer to that mod's own settings.

The mod runs entirely on the server. Players don't need it installed to join
or to see any of this - a server running DragonMine Z: Lightman's Currency
Support converts the trades, serves the Zeni totals and rolls the coin drops
for everyone who connects.

## Settings

Everything here is server config, so the person running the server owns it;
with [Configured](https://www.curseforge.com/minecraft/mc-mods/configured)
installed, the values can be edited in-game from the mod list without
restarting.

`dragonminez_lightmans-server.toml` holds two switches:

- `zeniNaming` (default **on**) - money is displayed as Zeni totals
  (Ƶ / CƵ / AƵ). Turn it off and Lightman's Currency's display comes back
  unchanged.
- `humanoidDropsOnly` (default **on**) - only humanoid monsters drop coins,
  across DragonMine Z, DMZ Sparking and vanilla mobs alike. Turn it off and
  Lightman's Currency's stock drop lists decide who drops coins, with no
  humanoid filter.

Trading in coins isn't optional - that's what this mod is for - and the
humanoid roster itself lives in the `#dragonminez_lightmans:coin_drop_humanoids`
entity tag if a pack wants to adjust it.

## Dependencies

The mod only runs beside the mods it bridges, so all of them are required:

| | Mod | Why |
|---|---|---|
| Required | Minecraft | 1.20.1 |
| Required | Forge | 47.x - the loader line this mod ships on |
| Required | [DragonMine Z](https://www.curseforge.com/minecraft/mc-mods/dragonminez) | 2.2+ - whose trades and monsters are being bridged |
| Required | [DragonMine Z: Sparking](https://www.curseforge.com/minecraft/mc-mods/dragonminez-sparking) | 1.5+ - the saga trades and fighters being bridged |
| Required | [Lightman's Currency](https://www.curseforge.com/minecraft/mc-mods/lightmans-currency) | 1.20.1-2.3+ - the coins, the balances and the drop tables |

Forge reports a missing dependency cleanly instead of crashing.

## Credits

- Built on [Forge](https://mcforge.readthedocs.io/).
- Integrates [DragonMine Z](https://www.curseforge.com/minecraft/mc-mods/dragonminez)
  by Yuseix300 & ezShokkoh, DragonMine Z: Sparking, and
  [Lightman's Currency](https://www.curseforge.com/minecraft/mc-mods/lightmans-currency)
  by Lightman314 through their public behaviour and data formats.
- This mod embeds no third-party assets, textures, models or code.

## License

GNU Lesser General Public License v2.1 - see [`LICENSE`](LICENSE).
Copyright (c) 2026 Bitwise Madness.

## AI disclosure

Parts of this project were written with the assistance of AI coding tools.
AI-assisted code, data and documentation ship only after human review by the
maintainers.
