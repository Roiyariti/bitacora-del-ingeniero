# 0.6.1 — Intelligent Engineering I

Base: 0.6.0 International Edition. Minecraft 1.21.1 / NeoForge / Create 6.0.10.

- La interfaz usa `minecraft:default` en lugar de forzar `minecraft:uniform`; campos, etiquetas, medición y caret comparten fuente. Se respeta el paquete de recursos activo y la opción Unicode de Minecraft. No se distribuye una fuente externa.
- Modo abre un panel tematizado con objetivos de planificación y comparación de recetas del producto o proceso seleccionado.
- Equilibrado conserva las prioridades de 0.6.0; Manual conserva la selección explícita. Los objetivos nuevos son consumo de objetos externos (fluido como segundo criterio), trabajo de procesamiento acumulado, estrés estimado y número de estaciones. No se suman unidades de ítems y mB.
- Cada objetivo evalúa el grafo completo con búsqueda local de hasta 32 alternativas. Se prefieren planes sin ramas pendientes ni ciclos; los métodos fijados y materiales externos elegidos se respetan. No es un optimizador global ni un simulador de tiempos de fábrica.
- El comparador no cambia el plano hasta elegir un método. Mantiene las recetas actuales de las otras etapas alcanzables. Muestra trabajo acumulado, materiales, fluidos, estaciones y estrés del plano completo. Las recetas nuevas de dependencias pueden seleccionarse automáticamente. Las comparaciones no vuelven a optimizar toda la cadena para cada candidato.
- El objetivo se guarda en el plano. Los planos antiguos sin objetivo conservan Equilibrado y su formato de almacenamiento habitual. No se modifica el ID del mod ni el protocolo.
- Se conservan las once variantes regionales y se incorporan traducciones para los nuevos textos. Se mantiene el respaldo de inglés de la versión anterior.
- Cálculos de reversibilidad sin desbordamiento de productos enteros. No se modifica el renderizador del taller, EMI, el atril ni las mecánicas anteriores.

## Pendiente
- Prueba completa de compilación NeoForge y ejecución gráfica. La fuente depende de los paquetes de recursos y la configuración del juego.
- Optimización global, selección de alternativas de ingredientes por disponibilidad, inventarios, coproductos globales y producción probabilística todavía pendientes. Los tiempos de receta siguen siendo estimaciones de la versión anterior.
- Las cantidades de trabajo no predicen el tiempo real de producción paralela. Un resultado con ramas pendientes no es un plan completo.
