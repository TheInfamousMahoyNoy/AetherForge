# Glizzies — Paper 26.3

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
- `/glizzy give <player> <variant> [amount]` — gives a chosen variant to an online player.

Valid variants: `classic`, `spicy`, `frost`, `electric`, `inferno`, `cosmic`.

Permissions:
- `glizzies.get` — default: everyone.
- `glizzies.give` — default: operators.

## Resource pack required

The plugin assigns item models in the `glizzies` namespace. Players need the matching **Glizzies Resource Pack for Minecraft 26.3** to see the six custom hotdog textures. Without it, the items still work and provide their powers, but their icons will use the vanilla cooked-porkchop appearance.

The resource pack uses Minecraft Java 26.3 resource pack format 97.1.

## Build

Requires Java 25 and Gradle 8.14+.

Run `gradle build` from this folder. The plugin JAR is written to `build/libs/Glizzies-1.0.0.jar`.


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
