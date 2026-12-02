# 0.6.2 — Procesos alternativos
Base: 0.6.1, Minecraft 1.21.1 / NeoForge / Create 6.0.10.

- Botón Alternativas (N) en fichas de producción y suministro que tienen métodos admitidos, también en detalle y Mayús + clic derecho.
- Navegador de recetas con lista desplazable, ingredientes, resultado, vista animada EMI cuando existe una correspondencia exacta, métricas del plano completo y selector Datos/Receta para espacios reducidos. Seleccionar una fila no modifica el proyecto; Usar este proceso aplica el ID y recalcula; Volver cancela; Automático retira el bloqueo y suministro elegido.
- Preferencia de materiales: las recetas exclusivamente dependientes de bloques infestados de Minecraft reciben una penalización de selección inicial; la optimización prioriza menor demanda de esos bloques antes de los criterios de coste. Los ingredientes alternativos ordinarios se prefieren a infestados. Las selecciones manuales prevalecen. No es un modelo general de rareza ni una comprobación del inventario.
- Verificado en el JAR de Create: data/create/recipe/milling/cobblestone.json consume adoquín, entrega una grava garantizada y tiene processing_time 250. El método exacto disponible en cada modpack depende de recetas/datapacks y adaptadores admitidos.
- Vista previa mediante copia de opciones del plan y cálculo con el método fijado, sin modificar el original. Las recetas antiguas fijadas manualmente no se sustituyen silenciosamente. Mantiene el formato del libro y los identificadores internos.
- Conserva las 11 variantes regionales y la fuente de 0.6.1. No cambia el taller, el protocolo de red ni añade dependencias.

## Límites
Solo métodos admitidos en el catálogo; las recetas especiales, botín y resultados exclusivamente probabilísticos siguen sujetos a las limitaciones previas. Las métricas son estimaciones. Las previsualizaciones dependen de EMI y sus adaptadores; hay un resumen de entradas/salidas si no hay vista exacta. Compilación NeoForge y validación gráfica en Minecraft no realizadas en este entorno (Gradle no disponible). Las pruebas Java puro y el análisis sintáctico no sustituyen la integración en juego.
