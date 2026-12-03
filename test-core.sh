#!/usr/bin/env bash
set -euo pipefail
if [[ "$(locale charmap 2>/dev/null || true)" != "UTF-8" ]]; then export LC_ALL=C.UTF-8; fi
cd -- "$(dirname -- "$0")"
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
CORE=src/main/java/io/github/engineeringlogbook/core
CLIENT=src/main/java/io/github/engineeringlogbook/client
# Compile all dependency-free classes together; this also catches cross-module signature regressions.
javac --release 21 -encoding UTF-8 -d "$TMP" "$CORE"/*.java "$CLIENT"/{ProcessVisual,BookLayout,GraphVisual,OverviewLayout,ProcessGuide,PlanSummary,GraphZoom,ToolbarLayout,BookHeaderLayout,BookPalette}.java tests/*.java
java -cp "$TMP" PlannerTest
java -cp "$TMP" io.github.engineeringlogbook.client.ProcessVisualTest
java -cp "$TMP" io.github.engineeringlogbook.client.BookLayoutTest
java -cp "$TMP" io.github.engineeringlogbook.client.BookHeaderLayoutTest
java -cp "$TMP" io.github.engineeringlogbook.client.GraphVisualTest
java -cp "$TMP" WorkshopDesignTest
java -cp "$TMP" io.github.engineeringlogbook.client.OverviewLayoutTest
java -cp "$TMP" WorkshopCameraTest
java -cp "$TMP" KineticPreviewGraphTest
java -cp "$TMP" io.github.engineeringlogbook.client.PlanSummaryTest
java -cp "$TMP" io.github.engineeringlogbook.client.UiPolishTest
java -cp "$TMP" BeltPathTest
java -cp "$TMP" KineticPlacementTest
java -cp "$TMP" TransmissionShapeTest
java -cp "$TMP" BeltNetworkTest
java -cp "$TMP" WorkshopClockTest
java -cp "$TMP" EngineeringCoreTest
java -Dengineeringlogbook.workshopLimit=8192 -cp "$TMP" WorkshopDesignTest
java -cp "$TMP" PowerStageTest
java -cp "$TMP" FoundationNextTest
java -cp "$TMP" CasingPhaseTest
java -cp "$TMP" EngineeringFoundationIII
java -cp "$TMP" WindmillAssemblyTest
java -cp "$TMP" WindmillGuideTest
java -cp "$TMP" IntelligentPlannerTest
java -cp "$TMP" AlternativeRecipesTest
java -cp "$TMP" SchematicImportTest
java -cp "$TMP" RecipeViewMatchTest
java -cp "$TMP" IndustrialLabTest
java -cp "$TMP" SchematicLibraryTest
java -cp "$TMP" RecipeIntelligenceTest
java -cp "$TMP" GuideFlowTest
java -cp "$TMP" ProgressiveGraphTest
java -cp "$TMP" CoherentEngineeringTest
java -cp "$TMP" FreeformWindmillTest
java -cp "$TMP" AssemblyLogisticsTest
java -cp "$TMP" WorkshopRefinementTest
java -cp "$TMP" PhysicalTransportTest
java -cp "$TMP" TransportationRefinementTest
java -cp "$TMP" ContinuousTransportTest
java -cp "$TMP" StabilityReviewTest
java -cp "$TMP" ConsolidationTest
java -cp "$TMP" io.github.engineeringlogbook.client.VisualSystemsTest
java -cp "$TMP" io.github.engineeringlogbook.client.FoundationRefinementTest
java -cp "$TMP" io.github.engineeringlogbook.client.FoundationDeepTest
java -cp "$TMP" io.github.engineeringlogbook.client.FoundationFinalTest

# Compile the actual adapter against tiny test doubles, separate from the mod's build.
ADAPTER="$TMP/adapter"
mkdir -p "$ADAPTER"
javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$ADAPTER" $(find tests/adapter -name '*.java') src/main/java/io/github/engineeringlogbook/client/WorkshopTransport.java
java -cp "$ADAPTER:$TMP" io.github.engineeringlogbook.client.WorkshopTransportAdapterTest

# Actual skin classes, using a tiny fill recorder rather than Minecraft's GPU renderer.
VISUAL="$TMP/visual"
mkdir -p "$VISUAL"
javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$VISUAL" $(find tests/visual -name '*.java') "$CLIENT"/{BookSkin,OverlaySkin}.java
java -cp "$VISUAL:$TMP" io.github.engineeringlogbook.client.BookSkinTest
