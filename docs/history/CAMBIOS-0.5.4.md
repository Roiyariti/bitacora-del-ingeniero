# 0.5.4 — Engineering Foundation II
Base: 0.5.3. Minecraft 1.21.1 / Create 6.0.10 / NeoForge / JDK 21.

## Energía virtual
- Molino: perfil virtual de 8 RPM inicial, ajustable con O entre 1 y 16 RPM en ambos sentidos (y 0). No requiere velas para probar la transmisión; no simula contraptions, ni calcula el área de velas. El cabezal usa la fase local mediante un mixin opcional y limitado al mundo virtual.
- Vapor: perfil de laboratorio de eficiencia completa, 48 RPM. Según el JAR original, `SteamEngineBlock.getShaftPos` usa dos bloques en dirección de salida y `isShaftValid` exige un eje perpendicular. Colocar un eje compatible convierte su estado efectivo en powered_shaft solo dentro del mundo virtual; no crea un eje que no hayas colocado. Un único motor por eje; los enlaces ambiguos no se energizan. E / Mayús+clic activa o desactiva; O invierte. El estrés usa `PoweredShaftBlockEntity.calculateAddedStressCapacity`. No se simula caldera, agua, calor, combustible, eficiencia parcial ni la capacidad combinada de varios motores de vapor. Exporta el eje normal para que Create lo configure en supervivencia; los perfiles virtuales no afectan al juego real.
- Diagnóstico enumera entidades generadoras nativas/expansiones sin adaptador, cuando heredan GeneratingKineticBlockEntity. No se supone que todas generen energía. Las expansiones siguen necesitando pruebas y adaptadores.

## Construcción
- Ctrl+clic: selección; Ctrl+A: seleccionar todos los bloques visibles. R: giro grupal, Ctrl+J: duplicar. Ctrl+M: espejo X; Ctrl+Mayús+M: espejo Z. Ctrl+flechas: desplazar grupo X/Z; Ctrl+RePág/AvPág: elevar/bajar. H: capas 3D (todas, hasta Y, solo Y); M: dimensiones de selección o diseño. Capas no alteran el cálculo de toda la red.
- Transformaciones validan límites, ocupación, espacio de ruedas, enlaces de cadenas y conservación de cintas completas. Los estados se transforman usando rotate/mirror de Minecraft; extensiones pueden necesitar adaptadores.
- Las RPM ahora son metadatos del historial del diseño: borrar, mover, copiar, deshacer y rehacer mantienen o restauran ajustes. El formato NBT local es compatible con la versión anterior.
- Exportación NBT de ruedas grandes: añade ocho bloques estructurales con orientación nativa y recalcula los límites. La exportación de una rueda obstruida falla explícitamente en lugar de sobrescribir otro bloque. La colocación real por el cañón de esquemas queda por verificar.
- Caché de tipos de renderizado, filtrado visual por capas, fase del cabezal del molino. No se garantiza aumento de FPS. No incluye render volumétrico de agua.

## Pruebas
`test-core.sh`, `tools/test-models.py` y parseo sintáctico Java. El JAR de Create se inspeccionó con javap, sin copiar clases ni incluirlo en la distribución. No se pudo compilar contra NeoForge ni ejecutar Minecraft en este entorno. Confirmar arranque, ruedas, manivelas, molino/eje, vapor/eje perpendicular, sobrecarga, cintas, cadenas, transformaciones, exportación y EMI. Copiar el diagnóstico (Ctrl+D) si hay fallos.

## Pendiente de Engineering Foundation
Compatibilidad específica de fuentes de expansiones, contraptions y calderas, controlador de velocidad absoluta, optimización gráfica profunda, validación real de esquemas y Minecraft, medición de FPS y pruebas de modpacks. No se declara cerrada la etapa.
