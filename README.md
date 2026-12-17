# LivingVillages

Autonomous settlements and emergent civilizations for Minecraft.

LivingVillages explores how settlements can develop through the interactions of villagers, local resources, production, transport, exchange, and social organization. The goal is to derive settlement behavior from local conditions rather than assign a predefined development script.

## Development status

The repository has a dependency-free Java 21 simulation core and a server-side Fabric adapter for Minecraft Java 26.4. The adapter currently exposes a command that reads nearby native villagers from the active world. Settlement persistence and simulation behaviors are being connected in subsequent features.

## Modules

- `core`: host-independent economy, production, logistics, trade, population, accounting, and persistence.
- `fabric`: Minecraft server integration; it depends on the core and keeps Minecraft APIs out of core code.

The core models material resources at their actual location, including resources in transit. Production and specialization emerge from local conditions. Native Minecraft recipes, blocks, entities, and navigation are used by the adapter rather than replaced with a parallel game system.

## Build

Use a JDK 25 installation and the included Gradle wrapper:

```sh
./gradlew :core:build
./gradlew :fabric:build
```

The Fabric development server can be launched with:

```sh
./gradlew :fabric:runServer
```

In a running world, `/livingvillages population <radius>` reports nearby villagers by age and profession. Register a settlement at your position with `/livingvillages settlement create <name>` list saved settlements with `/livingvillages settlement list`, remove one with `/livingvillages settlement remove <name>`, inspect one with `/livingvillages settlement show <name>`, rename one with `/livingvillages settlement rename <old> <new>`, move one to your current position with `/livingvillages settlement move <name>`, census villagers around an anchor with `/livingvillages settlement census <name> <radius>`, find nearby anchors with `/livingvillages settlement nearby <radius>`, and travel to an anchor with `/livingvillages settlement visit <name>`.

## Checkpoints

See [logistics checkpoints](docs/checkpoints.md) for inspect and advance commands.

## Contributing

Open a pull request for a coherent feature or bug fix. Describe the behavior and the actual verification performed. Preserve accurate contributor attribution.
