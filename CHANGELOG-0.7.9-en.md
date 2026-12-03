# 0.7.9 — Foundation Final Polish (experimental)

- Dedicated normal/slim player render layer for the Curios belt book, respecting active slots, cosmetic overrides and visibility. Outward-facing emblem, armor clearance and closed-book fallback. Preserves keybind and server access.
- Cache graph routes independently of panning; progressively compute new routes with a bounded per-frame count and soft time budget.
- Revision-aware workshop synchronization, cached layer-filtered views, fewer model transforms, and translucent-only sorting.
- Validate direct EMI references by output/category; reuse lookup methods and release catalog on logout. Compile search queries once per search.
- Refine library list styling, clipping and scrollbar. Preserve protocol 8, data formats, existing models, icon and translations.
- Headless regression tests passed. Full NeoForge build, in-game belt render and performance measurements still pending; no claim of full compatibility or measured FPS gains.
