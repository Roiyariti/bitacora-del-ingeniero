# Engineer's Logbook | Bitácora del Ingeniero

<p align="center"><img src="src/main/resources/logo.png" width="160" alt="Engineer's Logbook promotional artwork"></p>

**Plan. Design. Simulate. Engineer.**

Design your factory before placing the first block. Engineer's Logbook is an independent engineering toolkit for Create, combining industrial planning, free-form production networks, a virtual 3D workshop and an engineering library in an interactive notebook.

[CurseForge](https://www.curseforge.com/minecraft/mc-mods/engineers-logbook) · [Releases](https://github.com/Roiyariti/bitacora-del-ingeniero/releases) · [Report an issue](https://github.com/Roiyariti/bitacora-del-ingeniero/issues)

## 0.8.29 — Direct Belt Geometry (experimental alpha)

The 0.8 series expands the planning engine, the workshop and its user interface. Version 0.8.29 introduces an independent player render layer for the Curios belt accessory, direct rendering of the original 3D book geometry, revised positioning and diagnostics. In-game visibility with different mod combinations still needs validation.

**Repository synchronization:** this overview describes the 0.8.29 source package. The source and downloadable release on this repository are still at 0.7.9 until the new source and compiled JAR are uploaded. For the latest available game file, check CurseForge.

## Main features

| System | Features |
|---|---|
| Industrial planning | Interactive dependency graphs, recipe alternatives, inventory-aware materials, estimated production rates, RPM, stress and machine capacity. |
| Free creation | Manually design production networks, reuse compatible processes, route coproducts and batch surplus to consumers, compare material use and configure storage nodes with projected 27-slot chest capacity. |
| Virtual engineering workshop | Original Create models, smart placement, kinetic networks, group editing, region construction, camera presets, layer tools, timeline controls and experimental processing and logistics. |
| Industrial laboratory | Review required and missing resources, inspect virtual inventories, estimated workloads and process outputs. |
| Recipe integration | Optional EMI previews, supported recipe automation including eligible manual applications converted to deploying; unsupported recipes remain consultation-only. |
| Library and guidance | Save engineering projects, import/export compatible Create schematics, follow manufacturing sheets and access Remache's contextual guidance. |
| Immersive interface | Original 3D book, lectern support, optional Curios belt equipment, grouped controls and expandable inspectors. |

## Requirements

- Minecraft 1.21.1, NeoForge 21.1.x and Java 21.
- Required: Create 6.0.10 (declared range `[6.0.10,6.1)`).
- Optional: EMI 1.1+ and Curios `[9.5.1,10)`. JEI is not required.

Install compatible versions on client and server; remove older copies of the mod. Back up worlds and engineering projects before updating. J opens the notebook when available; F1 opens the workshop shortcut guide.

## Build from source (Linux)

Use JDK 21, curl, unzip, sha256sum, Python 3 and network access to Gradle/NeoForge dependencies.

```bash
chmod +x build.sh test-core.sh
./build.sh
```

The output JAR version corresponds to the checked-out source. See the build and test scripts for dependency configuration and regression checks.

## Development status

Experimental alpha, currently undergoing refinement. Planning results are estimates; probabilistic outputs are not guaranteed. The workshop is an isolated approximation of supported Create mechanics, not a full Minecraft world. Native productive ticks, full fluid transfer and all moving mechanisms are not simulated. Some virtual inventories and active simulation states do not fully persist. The belt render and performance improvements need in-game validation; no measured FPS or RAM gains are claimed.

English, Spanish and Portuguese, with regional localization variants.

## License and credits

All Rights Reserved for original project material, subject to existing grants and third-party rights. See [LICENSE](LICENSE) and [previous license notice](docs/licenses/previous-MIT.txt). Promotional artwork is not an in-game screenshot. Independent community project; not affiliated with the Create team.
