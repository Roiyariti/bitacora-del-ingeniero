#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
javac --release 21 -encoding UTF-8 -d "$TMP" src/main/java/io/github/engineeringlogbook/core/Planner.java tests/PlannerTest.java src/main/java/io/github/engineeringlogbook/client/ProcessVisual.java tests/ProcessVisualTest.java
java -cp "$TMP" PlannerTest

java -cp "$TMP" io.github.engineeringlogbook.client.ProcessVisualTest
javac --release 21 -encoding UTF-8 -d "$TMP" src/main/java/io/github/engineeringlogbook/client/BookLayout.java tests/BookLayoutTest.java
java -cp "$TMP" io.github.engineeringlogbook.client.BookLayoutTest
javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/client/GraphVisual.java tests/GraphVisualTest.java
java -cp "$TMP" io.github.engineeringlogbook.client.GraphVisualTest
javac --release 21 -encoding UTF-8 -d "$TMP" src/main/java/io/github/engineeringlogbook/core/WorkshopDesign.java tests/WorkshopDesignTest.java
java -cp "$TMP" WorkshopDesignTest
javac --release 21 -encoding UTF-8 -d "$TMP" src/main/java/io/github/engineeringlogbook/client/OverviewLayout.java src/main/java/io/github/engineeringlogbook/client/ProcessGuide.java tests/OverviewLayoutTest.java
java -cp "$TMP" io.github.engineeringlogbook.client.OverviewLayoutTest
javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/WorkshopCamera.java tests/WorkshopCameraTest.java
java -cp "$TMP" WorkshopCameraTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/KineticPreviewGraph.java tests/KineticPreviewGraphTest.java
java -cp "$TMP" KineticPreviewGraphTest
javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/client/PlanSummary.java tests/PlanSummaryTest.java
java -cp "$TMP" io.github.engineeringlogbook.client.PlanSummaryTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/client/GraphZoom.java src/main/java/io/github/engineeringlogbook/client/ToolbarLayout.java tests/UiPolishTest.java
java -cp "$TMP" io.github.engineeringlogbook.client.UiPolishTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/BeltPath.java src/main/java/io/github/engineeringlogbook/core/BeltMotion.java tests/BeltPathTest.java
java -cp "$TMP" BeltPathTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/KineticPlacement.java tests/KineticPlacementTest.java
java -cp "$TMP" KineticPlacementTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/TransmissionShape.java tests/TransmissionShapeTest.java
java -cp "$TMP" TransmissionShapeTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/BeltNetwork.java src/main/java/io/github/engineeringlogbook/core/WorkshopClock.java tests/BeltNetworkTest.java tests/WorkshopClockTest.java
java -cp "$TMP" BeltNetworkTest
java -cp "$TMP" WorkshopClockTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/{PlanSlots,AtomicDraft,MotorSettings,SceneDelta,KineticPhase,KineticNetworks}.java tests/EngineeringCoreTest.java
java -cp "$TMP" EngineeringCoreTest
java -Dengineeringlogbook.workshopLimit=8192 -cp "$TMP" WorkshopDesignTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/{PowerSources,WheelSpace,GroupEdit}.java tests/PowerStageTest.java
java -cp "$TMP" PowerStageTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/{SteamLayout,WorkshopView}.java tests/FoundationNextTest.java
java -cp "$TMP" FoundationNextTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/CasingRules.java tests/CasingPhaseTest.java
java -cp "$TMP" CasingPhaseTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/{RegulatedNetwork,WorkshopSelection,WorkshopVisibility}.java tests/EngineeringFoundationIII.java
java -cp "$TMP" EngineeringFoundationIII

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/WindmillAssembly.java tests/WindmillAssemblyTest.java
java -cp "$TMP" WindmillAssemblyTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/WindmillGuide.java tests/WindmillGuideTest.java
java -cp "$TMP" WindmillGuideTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" tests/IntelligentPlannerTest.java
java -cp "$TMP" IntelligentPlannerTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" tests/AlternativeRecipesTest.java
java -cp "$TMP" AlternativeRecipesTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/SchematicImport.java tests/SchematicImportTest.java
java -cp "$TMP" SchematicImportTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/RecipeViewMatch.java tests/RecipeViewMatchTest.java
java -cp "$TMP" RecipeViewMatchTest

javac --release 21 -encoding UTF-8 -cp "$TMP" -d "$TMP" src/main/java/io/github/engineeringlogbook/core/{IndustrialLab,SchematicLibrary}.java tests/{IndustrialLabTest,SchematicLibraryTest}.java
java -cp "$TMP" IndustrialLabTest
java -cp "$TMP" SchematicLibraryTest
