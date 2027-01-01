# AetherForge Glizzies 2.1.0 — Paper 26.3

Adds six craftable, edible hotdog variants with custom textures and wildly overpowered buffs.

## Variants

| Variant | Texture theme | Special powers |
|---|---|---|
| Classic | Mustard | Strength, resistance, regeneration, speed, haste |
| Spicy | Hot sauce | Strength, fire resistance, speed, regeneration, instant healing |
| Frostbite | Icy blue | Resistance, regeneration, slow falling, water breathing, dolphin's grace |
| Electric | Golden electric | Extreme speed, haste, jump boost, strength, dolphin's grace |
| Inferno | Magma | Fire resistance, strength, resistance, regeneration, haste |
| Cosmic | Purple/cyan galaxy | Strength, resistance, regeneration, speed, night vision, water breathing, slow falling, luck, conduit power |

Eating any Glizzy:
- Restores full health, hunger, and saturation.
- Grants 40 absorption hearts (20 extra hearts).
- Clears fire and freezing.
- Grants that variant's effects for 10 minutes.

## Crafting

Each recipe uses the same vertical layout:

```
[ ] [Bread]          [ ]
[ ] [Cooked Porkchop][ ]
[ ] [Variant topping][ ]
```

Toppings:
- Classic: Honey Bottle
- Spicy: Blaze Powder
- Frostbite: Packed Ice
- Electric: Redstone Block
- Inferno: Magma Cream
- Cosmic: Amethyst Shard

## Commands

- `/glizzy` — gives one Classic Glizzy.
- `/glizzy <variant> [amount]` — gives you a chosen variant.
- `/glizzy give <target> <variant> [amount]` — gives a chosen variant to one or more online players. Targets accept player names and selectors such as `@s`, `@a`, `@p`, and `@r` (only players receive items).

Valid variants: `classic`, `spicy`, `frost`, `electric`, `inferno`, `cosmic`.

Permissions:
- `glizzies.get` — default: everyone.
- `glizzies.give` — default: operators.

## Resource pack required

The plugin assigns item models in the `glizzies` namespace. Players need the matching **Glizzies Resource Pack for Minecraft 26.3** to see the six custom hotdog textures. Without it, the items still work and provide their powers, but their icons will use the vanilla cooked-porkchop appearance.

The resource pack uses Minecraft Java 26.3 resource pack format 97.1.

## Build

Requires Java 25 and Gradle 8.14+.

Run `gradle build` from this folder. The plugin JAR is written to `build/libs/Glizzies-2.0.3.jar`.


## RPG abilities (2.0 branch)

Sneak + right-click while holding a Glizzy to cast its signature ability. This does **not** consume the item. A normal right-click still eats it and applies the original food effects.

| Variant | Ability | Base cooldown |
|---|---|---:|
| Classic | Second Wind — self-heal, restore hunger, regeneration/resistance, and heal nearby players | 45s |
| Spicy | Rage Mode — strength, speed, fire resistance, and a fiery close-range burst | 60s |
| Frostbite | Absolute Zero — freeze and slow nearby monsters | 45s |
| Electric | Chain Reaction — arcane lightning damage to nearby monsters | 35s |
| Inferno | Hellfire — area damage and burning monsters | 60s |
| Cosmic | Gravity Collapse — pull nearby monsters inward and damage them | 90s |

Each variant has its own persistent cooldown per player. Cooldowns are stored as timestamps in the existing player config and continue through relogs and server restarts. Mastery is tracked separately for each variant, with ten levels and cumulative XP thresholds:

`0, 100, 250, 450, 700, 1000, 1350, 1750, 2200, 2700`

Casting an ability grants 20 mastery XP. Defeating a monster within 30 seconds of casting grants a further 5 XP for that ability. Mastery levels modestly improve ability strength and cooldown time.

### New commands

- `/glizzy abilities` — view all six abilities, cooldowns, and mastery progress.
- `/glizzy mastery <variant>` — view mastery for one variant.
- Existing `/glizzy`, `/glizzy menu`, and `/glizzy journal` remain available.

The ability menu uses a standard inventory and text lore, with no Java-only custom UI dependency. The abilities currently target hostile monsters and nearby players for Classic's healing; they do not damage blocks or players. The existing Glizzy item PDC identifiers and recipes are retained.

## 2.0 implementation notes

This branch adds `GlizzyAbilityManager` and registers it from the existing plugin entry point. Existing player data remains under `players.<uuid>` in config.yml; new mastery and cooldown fields are additive. Build with the Java/Gradle requirements listed above.


## Bosses, rare variants, and adventurer progression

### Boss encounters

Four custom boss encounters can be summoned by an operator with `glizzies.admin`:

| Boss | Base health | Signature attack | Guaranteed variant drop |
|---|---:|---|---|
| The Lost Grillmaster | 500 | Soul-fire and Wither | Ancient Glizzy |
| The Frost King | 420 | Freezing pulse | Holy Glizzy |
| The Infernal Chef | 480 | Fire burst | Toxic Glizzy |
| The Void Devourer | 600 | Gravity pull | Shadow Glizzy |

Bosses have visible names, glowing outlines, boosted damage and resistance, and a repeating signature attack. Defeating one rewards nearby players with 250 adventurer XP and drops its associated rare Glizzy plus a Nether Star trophy.

Commands:
- `/glizzy bosses` — list boss encounters and summon identifiers.
- `/glizzy boss summon <grillmaster|frost_king|infernal_chef|void_devourer>` — summon a boss (admin).
  
### Four additional Glizzy variants

| Variant | Ability | Recipe topping |
|---|---|---|
| Shadow | Umbral Drain — invisibility, strength, and nearby damage | Ink Sac |
| Toxic | Plague Bloom — poison and slow nearby monsters | Spider Eye |
| Holy | Sanctuary — heal and shield yourself and nearby allies | Golden Apple |
| Ancient | Chrono Break — haste and speed while slowing nearby monsters | Echo Shard |

All four use the same Glizzy item identity keys and custom item-model namespace. Their recipes follow the original bread + cooked porkchop + topping layout. Bosses also drop their associated rare variant.

Admin grant command: `/glizzy variant <shadow|toxic|holy|ancient> [amount]`.

### Adventurer leveling (1–50)

A separate player-wide RPG level is stored under the existing `players.<uuid>.rpg` data path. XP sources:
- Defeat a hostile monster: 10 XP.
- Cast a Glizzy ability: 15 XP.
- Defeat a boss: 250 XP for each nearby player.

The cumulative XP requirement for level N is `50 × N × (N - 1)`. Each level increases maximum health by 0.2 hearts (up to +10 hearts at level 50). The player's health bonus is restored when they rejoin.

- `/glizzy rpg` — show adventurer level, XP, and health bonus.
- Existing per-variant mastery remains separate from adventurer level.


## Glizzy Gun

The Glizzy Gun is a custom-model spyglass-based weapon that launches the actual Glizzy item as a custom projectile. It has no arrow ammunition and does not fire a vanilla arrow or trident. Each shot consumes one Glizzy from the player's inventory, and the projectile's variant determines its impact effect.

| Ammunition | Projectile effect |
|---|---|
| Classic | Damage and strong knockback |
| Spicy | Fire damage and burning |
| Frostbite | Freeze and heavy slowness |
| Electric | Lightning visual and chain damage |
| Inferno | Fire damage and a small explosion (no block damage) |
| Cosmic | Heavy damage and levitation |
| Shadow | Blindness and Wither |
| Toxic | Poison and nausea |
| Holy | Glowing, self-regeneration, and extra damage to undead |
| Ancient | Heavy slowness and weakness |

### Glizzy Gun crafting recipe

```
[Iron Ingot] [Redstone]   [Iron Ingot]
[Iron Nugget] [Crossbow]  [Iron Nugget]
[   Empty   ] [Cooked Porkchop] [Empty]
```

The gun uses the custom item model `glizzies:glizzy_gun`. Add that model to the Glizzies resource pack for its intended appearance. The plugin still functions without the custom model, but it will look like a crossbow.


### Charging and shot animation

Hold right-click with the Glizzy Gun to charge, then release to fire. Switching hotbar slots or swapping hands cancels the charge. Charge takes up to 60 ticks (3 seconds), with a live action-bar meter, rising charge sounds, muzzle particles, and a full-charge flash. The Glizzy Gun uses the spyglass aiming/use pose while charging. It does not use a bow or crossbow, so it never requires arrows and cannot show a vanilla arrow in the draw animation. Releasing the aim fires the custom Glizzy projectile. The spyglass base is only used to provide a reliable right-click hold/release state; the custom Glizzy model supplies the weapon appearance.

Shot damage and effect duration scale with charge, up to 2.5× at full charge. Projectile speed and range increase with charge; Glizzy projectiles fly in a straight line without gravity. A shot charged to at least 75% also creates a small impact blast that damages and knocks back nearby enemies. The blast does not break blocks. **2.0 surprise — Golden Toast:** reach 100% charge to trigger a radiant bonus burst on impact, dealing extra splash damage, briefly glowing nearby enemies, and adding a special golden particle-and-sound payoff. It never breaks blocks. One matching Glizzy is consumed when the shot is released.

Commands:
- `/glizzy gun` — gives an admin a Glizzy Gun for testing.
- Crafting the recipe is available in the recipe book once discovered through crafting.


## 2.1.0 — Contracts, co-op and player utilities

- Daily rotating contracts: defeat hostile mobs, craft Glizzies, or cast abilities. Claim RPG XP and a Forge Token with `/glizzy quest claim`.
- Party synergy: players within 10 blocks holding different Glizzy variants receive a short Strength and Resistance buff.
- Glizzy Vault: `/glizzy stash` opens a persistent 54-slot personal stash.
- Loadout presets: `/glizzy loadout save <name>` and `/glizzy loadout load <name>` save and restore inventory layouts.
- Condiment coatings: `/glizzy coat <ketchup|mustard|relish|hot_sauce>` consumes Red Dye, Yellow Dye, Slime Ball, or Blaze Powder and marks the next Glizzy Gun round.
- `/glizzy systems` lists the new commands.

Player systems data is stored in the existing plugin configuration so upgrades retain the established player data path. Daily contract rotation uses UTC dates.


Build note: condiment slow effects use the Paper API `PotionEffectType.SLOWNESS` constant.
