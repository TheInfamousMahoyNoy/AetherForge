# Glizzies — Paper 26.3

A small server-side Paper plugin that adds a custom, edible **Glizzy** item.

## Features
- Craftable hotdog: bread + cooked porkchop + honey bottle.
- Edible using the normal Minecraft food system (uses cooked-porkchop food values).
- Custom gold name, lore, and persistent item marker.
- `/glizzy` gives the player one.
- `/glizzy give <player> [amount]` gives glizzies to an online player.
- No client mod or resource pack required.

## Requirements
- Paper 26.3
- Java 25
- Gradle 8.14+ (or a compatible newer Gradle release)

## Build
From this folder, run:

```bash
gradle build
```

The plugin JAR will be at:

```text
build/libs/Glizzies-1.0.0.jar
```

Put that JAR in the server's `plugins` folder and restart the server.

## Commands and permissions

| Command | Permission | Default |
|---|---|---|
| `/glizzy` | `glizzies.get` | Everyone |
| `/glizzy give <player> [amount]` | `glizzies.give` | Operators |

The recipe is shaped vertically:

```text
[ ] [Bread]       [ ]
[ ] [Cooked Pork] [ ]
[ ] [Honey Bottle][ ]
```

The item is based on a cooked porkchop, so Minecraft handles eating and hunger restoration natively. The custom persistent marker distinguishes it from an ordinary cooked porkchop.
