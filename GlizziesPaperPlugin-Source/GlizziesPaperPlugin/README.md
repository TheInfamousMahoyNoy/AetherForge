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
