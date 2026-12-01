# 0.4.6 — Procesos EMI integrados y compatibilidad con Punchy

Base: 0.4.5. IDs de objetos, datos de planos y almacenamiento en atril sin cambios.

## Vista de receta
- Cada proceso tiene su propio botón + / −. El botón global Vista continúa disponible. La disposición automática usa la altura real de cada nodo y ajusta las conexiones.
- Al expandir una tarjeta y acercar el diagrama (zoom >= 68 %), se invoca la API de widgets de EMI 1.1.24 con la receta exacta. Se conserva la página de la bitácora, y se muestran los widgets originales de la receta, incluyendo los renderizadores de JEI adaptados por TooManyRecipeViewers 0.8.1. No se añade JEI ni se redistribuyen bibliotecas de terceros.
- Resolución por ID, receta subyacente o `TMRVRecipe.originalId`, restringida al producto correspondiente. Si hay ambigüedad, falta la receta o el renderizador falla, se muestra la ficha de ingredientes de respaldo y se registra el fallo. Las recetas sin equivalente no se sustituyen silenciosamente por otras.
- Clic en la vista o en Abrir receta en EMI abre la receta exacta cuando existe; clic derecho mantiene la guía. Las interacciones internas avanzadas de los widgets (transferir, tooltips completos, etc.) no se delegan todavía.
- Animaciones proporcionadas por el proveedor de la receta; no son una simulación física del taller ni reflejan necesariamente sus RPM calculadas.

## Interfaz y modelos
- Compartimento de equipo/materiales separado del diagrama y los botones; alturas adaptativas, márgenes y separadores. Conserva la lista completa y la rueda horizontal.
- Punchy 3.2b usa contexto THIRD_PERSON en su render de primera persona. Se detecta `isCapturingItemRenderer` de forma opcional y se selecciona la variante frontal sin cambiar las transformaciones ni la geometría del libro cerrado original.
- Variante separada para el atril: tapas más gruesas, cantoneras y guías metálicas, escala .84. El modelo abierto en mano no se modifica. No se toca la lógica del atril.

## Validación y límites
- Se inspeccionaron las firmas y el bytecode de EMI, TMRV y Punchy aportados. No se incluyeron sus JAR en el proyecto.
- Pruebas Java puro y validación JSON: ejecutadas; ver TESTS-0.4.6.txt. El entorno no cuenta con Gradle ni dependencias Minecraft/NeoForge descargadas; no se ha compilado ni ejecutado el mod completo aquí.
- Probar en la instalación real: lavado de pepita de hierro, mezclado de tierra, prensado, vista compacta/expandida, zoom, retorno de EMI, Punchy con ambas manos y tercera persona, atril y persistencia. Si falla un renderizador, buscar `engineeringlogbook/emi-preview` en latest.log.
- La compatibilidad con cualquier proveedor EMI, shaders o geometría particular no está garantizada sin pruebas de juego. Las recetas admitidas por el planificador mantienen los límites de versiones anteriores.
