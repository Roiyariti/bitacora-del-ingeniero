package io.github.engineeringlogbook.client;
import java.util.List;
/** Illustrative machine sets, not complete build schematics or simulated recipes. */
final class ProcessVisual {
 static List<String> equipment(String machine){return switch(machine){
 case "Trituradoras"->List.of("create:crushing_wheel","create:crushing_wheel");
 case "Molino"->List.of("create:millstone");
 case "Prensa"->List.of("create:mechanical_press","create:depot");
 case "Prensa + cuenco"->List.of("create:mechanical_press","create:basin");
 case "Mezclador + cuenco"->List.of("create:mechanical_mixer","create:basin");
 case "Sierra"->List.of("create:mechanical_saw");
 case "Aplicador"->List.of("create:deployer","create:depot");
 case "Surtidor"->List.of("create:spout","create:depot");
 case "Desagüe"->List.of("create:item_drain");
 case "Ventilador: lavado"->List.of("create:encased_fan","minecraft:water_bucket");
 case "Ventilador: almas"->List.of("create:encased_fan","minecraft:soul_campfire");
 case "Taladro mecánico"->List.of("create:mechanical_drill");
 case "Horno"->List.of("minecraft:furnace");
 case "Alto horno"->List.of("minecraft:blast_furnace");
 case "Ahumador"->List.of("minecraft:smoker");
 case "Hoguera"->List.of("minecraft:campfire");
 case "Cortapiedras"->List.of("minecraft:stonecutter");
 case "Elaboración mecánica"->List.of("create:mechanical_crafter");
 case "Manual"->List.of("minecraft:crafting_table");
 default->List.of();};}
 static int color(String machine){return switch(machine){case "Surtidor","Desagüe","Ventilador: lavado"->0xff64c7ee;case "Horno","Alto horno","Ahumador","Hoguera","Ventilador: almas"->0xffe0a16f;case "Manual","Cortapiedras"->0xffab9574;case "Taladro mecánico","Molino","Trituradoras"->0xff929ca0;case "Mezclador + cuenco"->0xffb57d47;case "Prensa","Prensa + cuenco"->0xffd5a443;default->0xffd0b578;};}
 private ProcessVisual(){}
}
