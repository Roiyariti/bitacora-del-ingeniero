package io.github.engineeringlogbook.client;
import java.util.List;
/** General operating instructions; actual quantities/recipe conditions are supplied by the selected recipe. */
final class ProcessGuide {
 static List<String> steps(String machine){return switch(machine){
 case "Mezclador + cuenco"->List.of("Coloca un cuenco y un mezclador mecánico centrado encima. Conecta el mezclador a una red de rotación.","Introduce los ingredientes y fluidos de la receta en el cuenco. Comprueba en EMI si requiere calentamiento o supercalentamiento.","Mantén la velocidad requerida por el mezclador y retira los productos por una salida adecuada.");
 case "Prensa + cuenco"->List.of("Coloca la prensa sobre el cuenco y conecta su eje a la red cinética.","Introduce los ingredientes indicados; comprueba los requisitos de calor en EMI.","Recoge el resultado del cuenco y vuelve a suministrar ingredientes.");
 case "Prensa"->List.of("Monta una prensa mecánica sobre un depósito o cinta a la altura correcta.","Conecta la rotación y coloca el ingrediente bajo la prensa.","Retira el resultado o envíalo a la siguiente etapa mediante una cinta.");
 case "Molino"->List.of("Conecta el molino a una red cinética.","Introduce el material en el molino mediante su entrada superior.","Extrae los resultados del inventario del molino; comprueba en EMI si existen salidas aleatorias.");
 case "Trituradoras"->List.of("Coloca dos ruedas trituradoras enfrentadas, con un espacio de procesamiento entre ellas.","Conecta ambas a una transmisión que haga girar las ruedas en sentidos opuestos, hacia el interior.","Introduce el material en el hueco y recoge las salidas debajo. Comprueba las probabilidades de la receta en EMI.");
 case "Ventilador: lavado"->List.of("Conecta un ventilador revestido a una red cinética y orienta el flujo hacia la zona de procesamiento.","Haz pasar la corriente de aire a través de agua. Coloca los ingredientes en el aire de lavado.","Espera la transformación y recoge los productos antes de alimentar la siguiente etapa.");
 case "Ventilador: almas"->List.of("Conecta y orienta el ventilador hacia la zona de procesamiento.","Haz pasar el aire por fuego de almas compatible. Introduce el ingrediente de la receta.","Recoge el producto transformado; comprueba los requisitos exactos en EMI.");
 case "Sierra"->List.of("Instala la sierra mecánica y conecta su eje a una red de rotación.","Suministra los objetos; configura el filtro si la receta tiene varias salidas posibles.","Retira los productos y comprueba que el transporte no bloquee la salida.");
 case "Surtidor"->List.of("Coloca un surtidor sobre un depósito o cinta y conecta el suministro del fluido.","Introduce el objeto y mantén disponible la cantidad de líquido indicada.","Recoge el objeto llenado cuando finalice el proceso.");
 case "Desagüe"->List.of("Coloca el desagüe y conecta una salida de fluido a un almacenamiento apropiado.","Introduce el recipiente o material que se debe vaciar.","Recoge los objetos resultantes y el fluido separado.");
 case "Taladro mecánico"->List.of("Prepara el generador del material indicado y orienta el taladro hacia el bloque renovable.","Conecta la rotación y mantén los materiales de preparación disponibles.","Recoge los bloques extraídos. La regeneración puede limitar el rendimiento real.");
 case "Ensamblaje secuencial"->List.of("Repite los pasos de la receta en orden, manteniendo la pieza incompleta entre estaciones.","Usa Autoensamblar para preparar una fila de prueba; suministra los ingredientes y devuelve la pieza al inicio cuando haya más ciclos.","Consulta en EMI las probabilidades finales y recoge los resultados después del último ciclo.");
 case "Aplicador"->List.of("Orienta el aplicador hacia el objeto y conecta la rotación.","Suministra el ingrediente de aplicación y el objeto base según EMI.","Comprueba si el útil se consume o se reutiliza.");
 case "Horno","Alto horno","Ahumador","Hoguera"->List.of("Prepara el equipo de cocción indicado y el combustible cuando corresponda.","Introduce el ingrediente y espera a que termine el procesamiento.","Retira el resultado; el plan no contabiliza todo el combustible ni el transporte.");
 case "Manual"->List.of("Abre la receta exacta en EMI para consultar la disposición de ingredientes.","Reúne las entradas y fabrica los lotes indicados. Comprueba recipientes devueltos o útiles reutilizables.");
 case "Cortapiedras"->List.of("Introduce el material en el cortapiedras.","Selecciona el resultado indicado y recoge la cantidad necesaria.");
 default->List.of("Consulta la receta exacta en EMI y comprueba los requisitos de la máquina.","Suministra los ingredientes indicados y recoge el resultado antes de continuar.");};}
 private ProcessGuide(){}
}
