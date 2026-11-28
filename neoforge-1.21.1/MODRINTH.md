# TFC Forge

**Hammer-forged weapons, TerraFirmaCraft style, on a normal Minecraft world.**

TFC Forge brings TerraFirmaCraft's anvil minigame to the weapons of **Epic Knights** and **Epic Fight**, without TFC's total conversion. Put an ingot in the hearth until it glows red, work it on the anvil to shape it into a weapon head, and add a hilt. How well you forge decides how good the weapon is.

It also adds a Create production line for mass-producing heads and reinforcing gear to netherite. If **Iron's Gems 'n Jewelry** is installed, jewelry is forged on the same anvil.

---

## The chain

1. **Furnace.** Ingots come out as usual. TFC Forge uses vanilla metals only: **iron, gold, diamond and netherite**. The diamond ingot is new: a diamond plus an iron ingot at the crafting table.
2. **Hearth.** Heats ingots red-hot, in *heat charges*. It always needs **lava underneath**: without it the hearth stays dark, and with it it lights up and glows. While it heats an ingot, it smokes and crackles like a furnace.
   - On its own: level 1.
   - With a **brick chimney** 3 blocks tall: level 2.
   - With a chimney 6 blocks tall: level 3.

   Iron and gold work at any level, diamond needs level 2 and netherite needs level 3.
3. **Anvil.** The red-hot ingot becomes the **head** of a weapon. Big weapons (greatswords, heavy maces and warhammers, halberds, the Lochaber axe) need a **double ingot**, which you weld on the same anvil from two hot ingots.
4. **Crafting table.** A head plus a hilt makes the weapon, and pole weapons take two hilts. The weapon keeps the head's quality.

There are 26 forgeable heads: 20 from Epic Knights and 6 from Epic Fight. Each is tinted to its metal and drawn from the weapon you actually have installed.

## The anvil minigame

There are eight actions (light, medium and heavy hit, draw, punch, bend, upset, shrink), and each one moves the work bar. Every head has a **target** on the bar that depends on the world seed, plus up to **three order rules** taken from the equivalent TFC piece. For example, a sword blade must end with a hit, and before that a draw.

## Quality

Quality depends on how efficiently you reach the target: the number of hits you used divided by the minimum possible.

| Quality | How | Damage |
|---|---|---|
| Very poor | 10× the minimum hits or more | ×0.75 |
| Poor | 5–10× | ×0.8 |
| Common | 2–5× | ×1 |
| Good | 1.5–2× | ×1.1 |
| Exceptional | under 1.5× | ×1.15 |
| Masterwork | **Create only** | ×1.25 |

Mining speed scales the same way. Durability does too: good pieces can skip wear, and bad ones can take double. The bonuses are small on purpose, so they stack with enchantments without breaking the game.

## Netherite: reinforce, don't craft

Netherite doesn't make heads. It **reinforces** gear. Put any diamond piece (weapon, armor or tool, from vanilla or any mod) on the anvil with a red-hot netherite ingot and forge it again. The netherite version keeps its enchantments and takes the quality of this new forging.

**This is the only way to get netherite gear:**
- Smithing templates are removed from all loot.
- Their duplication recipe is disabled.
- Smithing-table netherite upgrades are disabled, for vanilla and for the supported mods.

## Create: the factory line (optional)

With Create installed:

- **Crushing soul sand** gives glowstone dust (40%) and quartz (25%), and very rarely **netherite scrap** (0.2%).
- **Forge ember** is made by sequenced assembly: ash flour, spout (lava), deployer (quartz) and press, four times, with a 77% success rate.
- **Forge oil** comes from mixing water, an ember and a scrap over a superheated burner.
- **Forging plan**: paper plus a head you forged **by hand**. You have to make something yourself before you can automate it.
- **Pressing**: a plan and an ingot in a heated basin under a press give you a head, and the plan comes back.
- **Netherite reforging** in the same basin keeps the piece's quality, and forge oil raises it one step.

The heat under the basin sets the quality:

| Burner | Quality |
|---|---|
| Smouldering | Common |
| Normal | Good |
| Blaze cake | Exceptional |
| **Blaze cake + forge oil** | **Masterwork** |

An oiled burner burns **black**.

Ponder scenes cover the hearth, the chimney, what quality depends on, and forge oil.

## Jewelry (optional, with Iron's Gems 'n Jewelry)

Jewelry is forged on the anvil, not at the jewelcrafting station. Put a hot ingot at the bottom and a gem at the top. The plan list offers only the rings and amulets you know that fit that metal and that gem.

- **Gems go in one at a time**, and each gem is its own forging with its own heat. The jewel's quality is the average of all its settings.
- **The band's metal decides how strong the jewel is**, and the gem decides what it does. Iron is the weakest and netherite the strongest, and each pattern has a highest metal it accepts.
- Better jewels **hit harder but don't trigger more often**, because cooldowns are fixed by the pattern.
- Basic patterns are known from the start. The rest are dungeon and raid loot.
- The jewelcrafting station and the jeweler villager are removed, and the guide book is rewritten to match.

## Recipes

| Item | Recipe |
|---|---|
| Hammer | 5 iron ingots + 2 sticks |
| Hearth | blast furnace surrounded by 8 bricks |
| Forge anvil | anvil + iron block |

**JEI** shows everything: an anvil tab (heads, welding, reinforcements), all heads in all metals, and info pages for the hearth, the anvil, netherite and the Create items.

## ⚠️ What this mod changes in other mods

TFC Forge is built for a modpack, and it **takes over** some recipes:

- The crafting recipes of **Epic Knights** and **Epic Fight** weapons in iron, gold, diamond and netherite are disabled, because those weapons now come from the anvil. Weapons in other metals (copper, tin, silver, bronze, steel) keep their recipes, and **vanilla weapons are untouched**.
- Netherite smithing upgrades are disabled, and netherite templates are removed from loot (see above).
- With Iron's Gems 'n Jewelry installed, its crafting station, its villager and its material multipliers are replaced.

If you add TFC Forge to an existing world, netherite templates already in chests stay, but they can no longer be used.

## Compatibility

- **NeoForge 1.21.1**
- **Epic Knights**: needed for the hilts, and for its 20 weapons.
- **Epic Fight**: optional, adds 6 more heads (they still use Epic Knights hilts).
- **Create 6**, **Iron's Gems 'n Jewelry** and **JEI**: optional.
- Needed on **both client and server**.

## Credits

- The anvil minigame is based on **TerraFirmaCraft**, and some textures (anvil GUI, hammer, hearth, anvil, ingots and head shapes) come from TerraFirmaCraft under the **EUPL-1.2**.
- The hot-ingot glow comes from **GregTech CEu Modern** under the **LGPL-3.0**.
- Head textures are generated at runtime from the installed Epic Knights and Epic Fight weapons, and none of theirs are shipped.
- The code is MIT.
