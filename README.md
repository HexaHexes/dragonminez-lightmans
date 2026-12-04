# DragonMine Z: Lightman's Currency Support

DragonMine Z: Lightman's Currency Support ties DragonMine Z and DMZ Sparking
into Lightman's Currency your pack already runs. The Dragon Ball world gets
an economy: the modded villagers' emerald trades pay in coin items, your
money reads as Zeni the way the series counts it, and the enemies you fight
drop the coins Lightman's Currency's own loot tables hand out.

## What it does

- **Trades pay in coins.** Every DragonMine Z and DMZ Sparking trade that
  costs or pays emeralds costs and pays Lightman's Currency coin items
  instead - the same coin ladder Lightman's Currency uses everywhere else,
  one copper coin to the next denomination up. Trades that use other items
  are untouched: only the emerald side of an offer changes, on both the cost
  and the payout.
- **Money reads as Zeni.** Wallet and terminal totals display as Zeni
  totals: the standard coin ladder reads as Zeni (Ƶ), chocolate coins as
  Choco Zeni (CƵ) and antique coins as Antique Zeni (AƵ). The naming sits
  behind a server config toggle, on by default - switch it off and
  Lightman's Currency's own display comes back unchanged.
- **Enemies drop coins.** DragonMine Z and DMZ Sparking hostile mobs drop
  Lightman's Currency coins on a player kill, in the same tiers and rates
  Lightman's Currency uses for its own drop lists - weak grunts pay small
  change, saga bosses pay like bosses do. The normal Lightman's Currency
  rules still apply: spawner-farmed and fake-player kills follow its config.

The mod is server-authoritative: players do not need it installed to join or
to receive any of the gameplay. A server running DragonMine Z: Lightman's
Currency Support converts the trades, serves the Zeni totals and rolls the
coin drops for everyone connected, and nothing in the mod renders on a client
or asks one to install it.

## Settings

Every value below is server config, so the person running the server owns
them; with [Configured](https://www.curseforge.com/minecraft/mc-mods/configured)
installed they can be edited in-game from the mod list without restarting.

The naming toggle lives in `dragonminez_lightmans-server.toml`:

| Key | Default | What it does |
|---|---|---|
| `zeniNaming` | `true` | Money displays as Zeni totals (Ƶ / CƵ / AƵ); off = Lightman's Currency's own display, unchanged |

Trade coin conversion is not optional - it is what this mod is for - and coin
drops follow Lightman's Currency's own `lightmanscurrency-common.txt` settings.

## Dependencies

The mod runs only beside its integration targets, so all of them are
required:

| | Mod | Why |
|---|---|---|
| Required | Minecraft | 1.20.1 |
| Required | Forge | 47.x - the loader line this mod ships on |
| Required | [DragonMine Z](https://www.curseforge.com/minecraft/mc-mods/dragonminez) | 2.2+ - the trades and hostile roster being bridged |
| Required | [DragonMine Z: Sparking](https://www.curseforge.com/minecraft/mc-mods/dragonminez-sparking) | 1.5+ - the saga trades and bosses being bridged |
| Required | [Lightman's Currency](https://www.curseforge.com/minecraft/mc-mods/lightmans-currency) | 1.20.1-2.3+ - the coins, wallet display and drop tables |

Forge reports any missing dependency cleanly instead of crashing.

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
