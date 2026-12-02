# Bitácora del Ingeniero | Engineer's Logbook

![Project icon](src/main/resources/logo.png)

**Plan. Design. Simulate. Engineer.**

An independent engineering toolkit for Create, combining industrial production planning with a virtual 3D workshop.

## What's new in 0.7.0

- Professional schematic library with search, sorting and duplication.
- Recoverable trash for schematic management.
- Inventory-aware production planning.
- Guaranteed byproducts and expected-yield reports.
- Experimental sequential batch production simulator.
- Workshop material and equipment comparison.
- Create schematic import and export.
- Improved EMI recipe previews and alternative processes.

[Full changelog](CHANGELOG-0.7.0-en.md) |
[Documentation](docs/Manual-0.7.0.md)

## Features
- Interactive production trees, material and equipment requirements, and estimated production rates.
- Optional EMI recipe integration.
- Virtual kinetic networks, smart placement, gears, shafts, belts, encased mechanisms and assisted windmill assembly.
- Rotational speed and mechanical stress estimates, diagnostics, group selection and blueprint export.
- Custom 3D logbook, lectern support, project saving and automatic draft recovery.
- English, Spanish and Brazilian Portuguese localization, with regional variants.

## Requirements
Minecraft 1.21.1, Java 21, NeoForge 21.1.x (development: 21.1.209), Create 6.0.10 (declared range: [6.0.10,6.1)), optional EMI 1.1 or newer. JEI is not required.

## Installation
Place the mod JAR in the `mods` folder alongside Create. Do not install multiple versions of this mod together. Select your language in Minecraft's language settings and reopen the logbook.

## Workshop quick start
Open the workshop, select Windmill or press Ctrl+W, place or select a bearing, add the hub, and use the symmetric template or sail brush. Press Assemble or Ctrl+E over the rotor. P resumes a paused simulation; F1 opens the shortcut guide. Back up important projects before experimenting.

## Build (Linux)
Requires JDK 21, curl, unzip, sha256sum, Python 3 and internet access for Gradle/NeoForge dependencies.

```bash
chmod +x build.sh test-core.sh
./build.sh
python3 tools/test-models.py
python3 tools/test-localization.py
```

Output: `build/libs/bitacora-del-ingeniero-neoforge-1.21.1-0.7.0.jar`.

## Status and support
Experimental alpha. Mechanical simulation is an approximation, not a full Create world simulation. Some add-ons, rendering paths and multiplayer interactions require additional testing. Report bugs through the project issue tracker with game/mod versions and a redacted log.

## License and artwork
All Rights Reserved for original project material, subject to existing grants and third-party rights. See [LICENSE](LICENSE), [previous license notice](docs/licenses/previous-MIT.txt), and [asset notes](docs/ASSETS.md). The project icon is an AI-generated promotional illustration, not an in-game screenshot. This project is independent and is not affiliated with the Create team.

## Español
Herramienta de planificación industrial y laboratorio virtual para Create. Incluye árboles de recetas, estimaciones cinéticas y de estrés, planos, guardado de proyectos y montaje asistido de molinos. Versión alpha experimental. Consulta F1 dentro del taller para ver los controles.
