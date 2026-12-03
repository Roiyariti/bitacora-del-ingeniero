# 0.7.9 — Foundation Final Polish

**Minecraft 1.21.1 · NeoForge · Create 6.0.10 · Experimental alpha**

## Highlights
- Reworked Curios belt rendering with a dedicated player layer, armor clearance, cosmetic/visibility support and model fallback. In-game validation is still needed.
- Cached graph routes independently of panning and progressive route calculation to reduce redundant work.
- Revision-aware workshop synchronization, cached visible layers and more selective rendering work.
- Stronger EMI recipe reference checks, catalogue cleanup and optimized searches.
- Refined schematic library presentation, scrolling and clipping.

## Since the earlier public 0.7.x builds
- Guided manufacturing sheets and dependency-ordered progress tracking.
- Expanded mechanical crafting and sequenced assembly planning, recipe alternatives and inventory-aware resource reports.
- Virtual machine buffers, conveyor transport and assisted assembly templates (experimental).
- Refined book-themed interfaces, laboratory resource icons, 3D book/lectern models, and optional Curios equipment with quick access.
- Stronger draft recovery, graph layout and 3D selection.

## Compatibility and known limitations
- Requires Java 21, NeoForge 21.1.x and Create 6.0.10. EMI and Curios 9.5.1–9.x are optional.
- Client and server must use matching versions (network protocol 8). Remove older copies and back up worlds/projects before upgrading.
- Simulation is approximate; virtual inventories and active logistics/assembly state do not fully persist. Some special recipes are consultation-only. Belt rendering and actual FPS/RAM gains remain unverified in-game.

Core regression checks passed during development. The supplied JAR is a compiled 0.7.9 archive; full gameplay validation is not implied.
