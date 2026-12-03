# Engineer's Logbook | Bitácora del Ingeniero

<p align="center"><img src="src/main/resources/logo.png" width="160" alt="Engineer's Logbook promotional artwork"></p>

**Plan. Design. Simulate. Engineer.**

An independent engineering toolkit for Create: industrial production planning, a virtual 3D workshop, guided manufacturing and a project library in an immersive notebook.

[CurseForge](https://www.curseforge.com/minecraft/mc-mods/engineers-logbook) · [Releases](https://github.com/Roiyariti/bitacora-del-ingeniero/releases) · [Issues](https://github.com/Roiyariti/bitacora-del-ingeniero/issues)

## 0.7.9 — Foundation Final Polish (experimental)

The foundation refinement series improves reliability, interface coherence and performance. Version 0.7.9 introduces a dedicated Curios belt rendering layer, cached graph routes, progressive connection calculation, more selective workshop rendering, EMI reference validation and library refinements. See [the current changelog](CHANGELOG-0.7.9-en.md) and [test report](TESTS-0.7.9.txt). The test report records development-time headless tests; a compiled JAR was subsequently supplied by the project author. In-game rendering and measured performance still need validation.

## Main systems

| System | Features |
|---|---|
| Industrial planning | Dependency graphs, alternative recipes, inventory-aware requirements, estimated yields, mechanical crafting and supported sequenced assemblies. |
| EMI integration | Optional recipe previews, tooltips and references; unsupported recipes may remain consultation-only. |
| Virtual workshop | Smart placement, mechanisms, group editing, layer tools, assisted windmills and kinetic diagnostics. |
| Industrial laboratory | Material availability, estimated workloads, experimental virtual inventories, belts and assembly. |
| Library and guidance | Save and recover drafts, manage schematics, import/export compatible Create designs and follow dependency-ordered engineering sheets. |
| Immersive interface | Custom 3D book and sheet models, lectern support, optional Curios belt equipment and quick access (J). |

## Requirements

- Minecraft 1.21.1, Java 21, NeoForge 21.1.x.
- Required: Create 6.0.10 (declared range `[6.0.10,6.1)`).
- Optional: EMI 1.1+ and Curios `[9.5.1,10)`. JEI is not required.

Install the JAR alongside Create. Remove older copies of Engineer's Logbook. Match client and server versions (protocol 8). Back up your worlds and engineering projects before upgrading. The workshop shortcut guide is available with F1.

## Build from source (Linux)

Use JDK 21, curl, unzip, sha256sum, Python 3 and network access for Gradle/NeoForge dependencies.

```bash
chmod +x build.sh test-core.sh
./build.sh
```

Expected output: `build/libs/bitacora-del-ingeniero-neoforge-1.21.1-0.7.9.jar`.

See the original build and test scripts for dependency configuration and regression checks.

## Development status

Experimental alpha. Simulations are estimates, not a full recreation of the Create world. Some add-on recipes and machine types are unsupported. Virtual inventory contents and active logistics/assembly state do not fully persist. The Curios belt rendering correction and real performance impact require in-game testing. No FPS/RAM gains are claimed.

English, Spanish and Portuguese, with regional localization variants.

## License and credits

All Rights Reserved for original project material, subject to existing grants and third-party rights. See [LICENSE](LICENSE) and [previous license notice](docs/licenses/previous-MIT.txt). The project icon is AI-generated promotional artwork, not an in-game screenshot. Independent community project; not affiliated with the Create team.
