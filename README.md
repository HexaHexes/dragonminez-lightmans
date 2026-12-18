# DragonMine Z: Lightman's Currency Support

DragonMine Z: Lightman's Currency Support gives the Dragon Ball side of your
pack a working economy by wiring it into Lightman's Currency. The traders in
Namek, at Capsule Corp and in the Demon World - and DMZ Sparking's saga
merchants - stop asking for plain emeralds and take coins instead, your
balance is counted in Zeni the way the series counts it while Dokuro and Pol
cover their own worlds, and the enemies you fight drop those same coins when
you take them down.

## What it does

**Trades take coins instead of emeralds.** Every DragonMine Z and DMZ
Sparking trade that costs or pays emeralds now costs and pays Lightman's
Currency coins at a merchant's spread - 800 Zeni per emerald when you buy,
500 when you sell - paid out in mixed denominations (an emerald block is
nine emeralds' worth). Prices follow the Japanese yen, the zeni's
real-world basis: where the pack's yen table prices an item (a diamond at
25,000, a ship kit at 51,200) that figure decides the trade, and the
emerald count decides it everywhere else - on both what you hand over and
what you receive - in whichever currency the merchant's region uses,
described below. Anything a trade asks for in other items is left exactly
as it was.

**Which currency follows where.** The ladder is decided by where the merchant
stands: Namek, Namek Origin, New Namek and the Demon Realm pay in Dokuro; Vegeta, New
Vegeta, Frost Origin, Space and the Ship Interiors pay in Pol; the
Overworld, the Nether, the End, Future Earth and every other dimension pay
in Zeni. The same rule decides which coins a kill drops in each region.

**Your money reads as Zeni.** Balances show up as Zeni totals with the
currency name after the amount: this pack's Zeni ladder prints as
24,000,000 Zeni, Dokuro as 300 Dokuro and Pol as 45,000 Pol, and the
totals group their thousands the way the series prints them - 24,000,000
Zeni - whatever locale the server and the client run. One copper coin is
worth one Zeni, and every step up the ladder is worth a hundred of the
step below - iron 100, gold 10,000, all the way to netherite at
10,000,000,000 - with Lightman's coin list re-pinned to match on every
server start. Lightman's own coins, blocks and piles read stock (his
chain is legacy money: still depositable, still re-pinned, never
renamed - issue #55 dropped the last storage-form wording), while this
pack's coins and storage carry their names natively. The naming is on by
default behind `zeniNaming`, `dokuroNaming` and
`polNaming`.

**Only humanoid monsters drop coins.** By default the coin drops are
restricted to a humanoid roster: vanilla's zombies, skeletons, spiders and
pillagers, DragonMine Z's bandits, Red Ribbon soldiers and Frieza's troops,
and the humanoid fighters in DMZ Sparking all pay out - while beasts,
dinosaurs, dragons and other monsters drop nothing. Flip the switch and
Lightman's Currency's own drop lists decide who drops coins with no
humanoid filter; the region and Frieza coin rules still apply either way.
Which mobs count as humanoid lives in the datapack tag
`#dragonminez_lightmans:coin_drop_humanoids`, so a pack can add or remove
entries without waiting for a mod update.

**Frieza's forces pay their own way.** Soldiers, the Ginyu Force and the
army's bosses are the one exception to the region rule. In Namek, Namek Origin, New Namek
or the Demon Realm they drop a fifty-fifty mix of Dokuro and Pol by value -
an odd coin goes to Dokuro - and everywhere else, the Overworld included,
they drop Pol alone, boss pools included. Each half follows its own switch:
turn Pol off and the Pol half becomes Zeni, a Dokuro and Zeni blend in
Namek; turn both off and the mix is plain Zeni.

Drops otherwise follow Lightman's Currency's usual rules: a player has to
land the killing blow for ordinary mobs (boss pools pay out regardless), and
spawner-farmed or automated fake-player kills answer to that mod's own
settings. One rule this mod adds on top: a qualifying kill never comes up
empty. Lightman's pools roll on chance, so ordinary kills can perfectly
well pay nothing at all - instead, a roll that produced no money still
drops one coin of that mob's own tier, worth and all, denominated through
the region and Frieza rules exactly like a rolled stack. Boss pools are
always paid, and stock stances (`zeniEnabled` or `zeniDrops` off) keep
Lightman's chance behaviour untouched.

**Dragon ball wishes pay in coins.** Every dragon's list gains one
currency wish next to its stock entries: Shenron's "A Mountain of Zeni"
grants 1,000,000 Zeni as a single emerald coin, Porunga's "A King's
Ransom" 300,000 Dokuro as thirty gold coins, and the Demon Realm's
Porunga pays "Demon Realm Payday", 100,000 Dokuro as ten gold coins - all
in the same hundredfold ladder the pack pays everywhere else. The entries
merge into DragonMine Z's wish lists on every boot, appended only when
missing, so restarts and reloads never duplicate them.

**Coins stack into piles and blocks.** All three chains get Lightman's
full storage ladder: a coinpile of any tier crafts from nine of its coins and
breaks back into them, and four piles in a square press into a block of
coins worth thirty-six - the stock ratios, the stock recipes, the stock
behaviour (piles face the player and sit in water, blocks fall like
gravel) and Lightman's own textures, so a Pol coinpile reads as the same
material as a Zeni one, named for its chain. Everything mines with a
pickaxe, the blocks of coins work as beacon bases, and the gold forms are
loved by piglins - exactly where Lightman's own storage sits.

**Zeni is this mod's own coin.** Behind the two switches described below
(default **on**), every Zeni this pack emits - kills, purses, wishes and
trades, vanilla villagers included - lands as this mod's `zeni_*` coins
rather than Lightman's standard ladder: Lightman's loot tier items are
re-pinned to match on every start (and back to his stock ids when the
drops switch is off), and his own vanilla-trader conversion stands down so
this mod's yen-priced bridge owns those offers. Lightman's chain itself
stays intact and re-pinned, so existing balances, the ATM and his own
mechanisms keep working - the coins simply stop being this pack's.

**Skills and techniques cost Zeni.** DragonMine Z's skill, form and
technique purchases charge this mod's Zeni instead of training points by
default: the stock training-point price times `zeniPerTp` (default 10, so
a 2,000-TP skill costs 20,000 Zeni) comes out of the buyer's equipped
wallet, with every stock rule - form locks, the nearby-master offer,
quest-locked rows, free rows - unchanged; only the currency moves. One
server switch owns it, `skillPaymentMode`: `zeni` (the shipped default),
`tp`, which restores stock training points exactly, or `material`
(issue #82), which leaves the wallet and prices skills from cultivation's
own datapack rows - the items come straight out of the buyer's
inventory, forms cost nothing at all, and creating a technique spends
cultivation's realm progress plus ki instead of anything else. The menus
grey their buy buttons against the wallet balance, a wallet that cannot
cover the price is refused with DragonMine Z's own not-enough message,
and the money never comes from the bank.

**Existing worlds, handled automatically.** Lightman's saved drop lists
win over this mod's roster whenever they were written first, so on a
world where Lightman's Currency ran before this mod's coin drops existed,
his config would list none of this mod's mobs. The config patch closes
that gap on its own: every server start it folds the roster into
`config/lightmanscurrency-common.txt`, the entity droplist section only,
adding this mod's ids beside whatever is already there - admin entries,
comments and the chest lists are left exactly as they are - and mirrors
the result into Lightman's own options so the merge is live the same
boot. How often it runs is `lightmansConfigPatch` (default **always**):
`once` patches a single time and then switches itself off, `off` never
opens Lightman's file at all. Fresh installs need nothing either way.

The mod runs entirely on the server. Players don't need it installed to join
or to see any of this - a server running DragonMine Z: Lightman's Currency
Support converts the trades, serves the Zeni totals and rolls the coin drops
for everyone who connects.

## Settings

Everything here is server config, so the person running the server owns it;
with [Configured](https://www.curseforge.com/minecraft/mc-mods/configured)
installed, the values can be edited in-game from the mod list without
restarting.

`dragonminez_lightmans-server.toml` holds the pack's switches. Every
currency the pack touches has its own pair - a payment switch saying
whether this mod may emit the chain at all, and a display switch saying
whether its money reads with the pack's name - and a toggle only ever
disables this mod's own behaviour: off means stock Lightman's, never a
change inside Lightman's systems.

Payment:

- `zeniEnabled` (default **on**) - the coin conversion itself: trades
  convert emeralds to ladder coins and drop coins re-denominate into the
  region's ladder. Off, the bridge stands down entirely - trades keep
  their vanilla emeralds and drops pass through exactly as Lightman
  rolled them.
- `dokuroEnabled` (default **on**) - Namek, Namek Origin, New Namek and
  the Demon Realm pay in Dokuro. Turn it off and those trades and drops
  pay Zeni instead - same coins, same amounts - while the Dokuro chain
  stays registered, so coins you already hold remain depositable money.
- `polEnabled` (default **on**) - Vegeta, New Vegeta, Frost Origin, Space
  and the Ship Interiors pay in Pol, falling back to Zeni the same way when
  it is off.
- `chocolateEnabled`, `antiqueEnabled`, `emeraldsEnabled` (all default
  **on**) - Lightman's side chains keep their stock behaviour in drops.
  Turn one off and coins of that chain falling out of a kill re-denominate
  into the region's ladder, worth preserved - Lightman's own sources are
  never touched.

Display (each default **on**):

- `zeniNaming` - this pack's Zeni totals (24,000,000 Zeni). Lightman's
  coins, blocks and piles are never renamed (issue #55), so nothing of
  his rides this switch; Zeni coins keep their own lang names either way.
- `dokuroNaming`, `polNaming` - the totals names 300 Dokuro and 45,000
  Pol (Dokuro and Pol coins keep their own lang names either way).

`humanoidDropsOnly` (default **on**) - only humanoid monsters drop coins,
across DragonMine Z, DMZ Sparking and vanilla mobs alike. Turn it off and
Lightman's Currency's stock drop lists decide who drops coins, with no
humanoid filter; the region and Frieza coin rules still apply.

`lightmansConfigPatch` (default **always**) - how often this mod patches
Lightman's own `config/lightmanscurrency-common.txt`: it re-pins the loot
tier items to the current stance and folds this mod's drop roster into
the entity droplists, touching nothing else in the file. `once` runs the
patch a single time and then sets itself to `off`, and `off` never opens
Lightman's file - his config keeps exactly the values an admin left
there, with none of this mod's patching.

Tournaments:

- `tournamentPurses` (default **baba=1000000, budokai=10000000,
  cell=5000000, otherworld=25000000, TENKAICHI=10000000,
  TOURNAMENT_OF_POWER=10000000**) - what a tournament champion
  wins, as `id=amount` entries. The purse is paid in the venue's own
  currency - the World Tournament ring pays Zeni, a Namek arena would pay
  Dokuro - and shows on the tournament's bracket screen as a
  `Prize: ...` line. Any tournament without an entry pays its
  difficulty stars times `tournamentPursePerStar` (default
  **1,000,000**), so a future tournament is never left empty-handed.

Wishes:

- `moneyWishesEnabled` (default **on**) - each dragon's wish list gains
  this mod's one currency wish: Shenron's "A Mountain of Zeni" pays
  1,000,000 Zeni as a single emerald coin, Porunga's "A King's Ransom"
  300,000 Dokuro as thirty gold coins, and the Demon Realm's Porunga
  pays "Demon Realm Payday", 100,000 Dokuro as ten gold coins. Turn it
  off and DragonMine Z's wish lists load exactly as stock.

Zeni switches (issue #39, both default **on** - the owner's out-of-the-box
ruling):

- `zeniDrops` - drops pay this mod's Zeni chain. Lightman's config loot
  tier items are re-pinned to the pack's `zeni_*` coins while this is on
  and back to his stock ids when it is off (a pristine `.bak` of
  `lightmanscurrency-common.txt` sits beside the file before the first
  change), so kill drops, tournament purses and dragon ball wishes all
  land as the pack's own coins. Off = Lightman's standard coins drop
  exactly as they do without this mod.
- `zeniTrades` - trades pay this mod's Zeni instead of Lightman's coins
  or raw emeralds, and Lightman's own vanilla villager and wandering
  trader conversion is stood down in his config so this mod's yen-priced
  bridge owns those offers (villagers and wandering traders convert with
  the same spread and yen table as the DMZ and Sparking bridges, in the
  trading entity's own dimension). Off = Lightman's conversion keys are
  left untouched, admin edits included.

Side-chain drop suppression (issue #39; chocolate re-ruled default **on**
in #51 - the family rule still holds, off is always stock Lightman's):

- `suppressChocolateDrops` (default **on**) - chocolate coins never drop:
  this mod's kill funnel drops no chocolate stack, and Lightman's event
  loot replacement is disabled in his config, so the seasonal events stop
  paying chocolate into entity and chest loot. Off = Lightman's seasonal
  behaviour is stock. Existing config files keep the value they were
  seeded with, so an older server picks the new default up only by
  flipping the line by hand or deleting the toml to re-seed it.
- `suppressAntiqueDrops` (default **off**) - ancient coins never drop
  from the funnel. A pack-wide scan found antique in no loot table at
  all (its sources are seasonal rewards), so the funnel is the whole
  surface. Off = stock.

Legacy coin migration (issue #39):

- `migrateLegacyCoins` (default **on**) - Lightman's standard coins
  become this mod's Zeni, tier for tier and worth preserved, in a joining
  player's inventory and in any container they open (chests, barrels,
  shulkers, Lightman's own coin chests). Chocolate and antique coins are
  never touched - they belong to the suppression switches above. Off =
  legacy coins stay exactly as they are.

Money surfaces (issue #40):

- `hideBuiltinChains` (default **on**) - Lightman's main and chocolate
  chains leave the ATM exchange pages, so this mod's Zeni is the default
  currency there with Dokuro and Pol beside it, and the ATM's money-type
  dropdowns (withdraw or deposit, balance notification, transfer,
  salaries) list only Zeni, Dokuro, Pol and Emeralds. The account list
  and the wallet's money validity are untouched: money already held
  always comes back out. Off = the surfaces list every chain as stock.
- The wallet and the ATM card accept every registered chain's coins by
  design (a wallet never strands a balance), so Zeni, Dokuro and Pol work
  there the moment they are registered - no switch needed.

- `dropStatScaling` (default **on**) - a kill's coins scale with the
  dying mob's power: DragonMineZ battle power for mobs its systems
  manage, vanilla health and attack otherwise. A 100-power (or 20-health)
  mob drops exactly what it rolls; stronger mobs drop up to six times
  more, weaker ones down to a quarter. The curve runs in two layers: the
  server config's `dropScalingMin` (default **0.25**) and `dropScalingMax`
  (default **6.0**) are the hard clamps no datapack can escape, and
  `data/<namespace>/drop_scaling/*.json` tunes the curve inside them -
  `baseline` (default 100), `stepPerDecade` (default 1) and the `min` /
  `max` band - picked up on `/reload`, in any namespace. With no such
  file the config values are the curve exactly as before. Turn it off and
  Lightman's stock roll stands untouched.

Skill, form and technique prices (issue #80):

- `skillPaymentMode` (default **zeni**) - what DragonMine Z's skill, form
  and technique acquisition costs. `zeni` charges this mod's Zeni from
  the buyer's equipped wallet at `zeniPerTp` per training point of the
  stock price; `tp` restores DragonMine Z's stock training points
  exactly; `material` (issue #82) prices skills from cultivation's
  datapack rows (`TeachingCosts` - the items leave the buyer's
  inventory, with cultivation's own not-enough messages), costs forms
  nothing at all, and makes technique creation spend realm progress
  plus ki. One server-wide switch - there is no per-player choice.
  Every stock rule holds in every mode (form locks, the nearby-master
  offer, race allowlists, quest-locked rows, free rows) - only the
  currency changes - and a wallet that cannot cover the price is
  refused with DragonMine Z's own not-enough message. Money comes from
  the wallet's coins only, never the bank. `material` reads
  cultivation's optional dependency (`dragonminez_cultivation`): with
  no compatible cultivation installed it denies purchases fail-closed
  with one error log, while `zeni` and `tp` are unaffected either way.
- `zeniPerTp` (default **10**, range 1 to 1,000,000) - Zeni charged per
  training point of the stock price: at the default a 2,000-TP skill
  costs 20,000 Zeni and the 104,000-TP top superform 1,040,000, set
  against tournament purses of 1,000,000 to 25,000,000.

Trading in coins isn't optional - that's what this mod is for - and the
humanoid roster itself lives in the
`#dragonminez_lightmans:coin_drop_humanoids` entity tag if a pack wants to
adjust it.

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
