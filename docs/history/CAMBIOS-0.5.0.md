# 0.5.0 — Redes de transmisión

Base: 0.4.9. Minecraft 1.21.1, NeoForge 21.1.209 como objetivo de compilación y Create 6.0.10. No modifica la Bitácora de recetas, EMI ni Punchy.

## Uso
- Enlace inteligente (G): al colocar transmisiones encajonadas o reguladores de cadena lado a lado, se proponen los ejes compatibles. Tab alterna las orientaciones. Los tramos se recalculan al colocar, girar, quitar, cargar o exportar.
- Cadenas encajonadas: puedes usar ejes de rotación distintos en dos piezas siempre que ambos sean perpendiculares al recorrido de la cadena. Un tramo es recto; no se crean bifurcaciones ficticias.
- Cadena (C): selecciona dos bloques `create:chain_conveyor`. Repite el enlace para quitarlo. Se usa distancia, pendiente y máximo de enlaces de Create; si la configuración no está disponible, se usan 32 y 4 (valores predeterminados verificados en 6.0.10). Ctrl+Z/Y conserva los enlaces y quitar un extremo los elimina.
- Cinta (B): sigue uniendo ejes. Con Enlace inteligente activo y un eje como pincel, apunta a una cara lateral axial de una cinta intermedia completa para insertar la polea dentro de la cinta.
- L: alterna iluminación normal y plana de inspección. V conserva el modo de compatibilidad de renderizado anterior.
- P inicia/para; O cambia RPM del motor creativo. Selecciona una pieza para consultar enlaces y velocidad.

## Inventario técnico (código de Create 6.0.10 y modelos blockstates)
| Familia | Implementación de esta versión |
| --- | --- |
| Ejes, engranajes pequeños/grandes | Conserva geometría 0.4.9; consulta ICogWheel para variantes y puertos nativos IR​​otate. |
| Ejes y engranajes encajonados | Consulta nativa de puertos; no se presupone que las tapas cerradas transmitan energía axial. |
| Transmisión encajonada, regulador de cadena | Normalización inicio/centro/extremo, dirección del tramo; relación 1:1 o relación variable con señal binaria. |
| Caja de cambios | Signos relativos por puerto, con ejes excluidos según la orientación; representación con fuente virtual. |
| Embrague, inversor | Redstone adyacente simplificada; no simulación general de redstone. |
| Cintas | Tramos anteriores más inserción de poleas. |
| Transportador de cadena | Enlaces relativos explícitos en el BE virtual; preparación de geometría nativa; enlaces guardados y recuperados; exportación NBT experimental. |
| Eje de cremallera | Reconstrucción single/start/middle/end; no desplazamiento de carretilla. |
| Controlador de velocidad | Colocación geométrica del engranaje superior; falta resolver su velocidad objetivo absoluta. |
| Ventilador, prensa, mezcladora, ruedas trituradoras, brazo, bombas, sierras, taladros, volantes | Puertos de Create y renderizadores nativos cuando disponibles. No se simulan recetas ni acciones completas. |
| Ruedas hidráulicas, molinos, vapor, manivelas, motores de addons | No se calculan fuentes físicas; motor creativo es la fuente virtual soportada. |
| Secuenciador, contraptions, rodamientos, poleas de cuerda, trenes, distribución de fluidos, paquetes | No se ejecuta su lógica de servidor. |

Los estados y capas de modelo se recalculan después de reconstruir la topología. La previsualización incorpora el entorno local para que el modelo refleje sus vecinos. Las capas de modelo declaradas por los bloques también se incluyen, además de las capas de chunk estándar. No se garantiza que todos los renderizadores de extensiones funcionen con Iris, Flywheel o resource packs.

## Comprobaciones
`./test-core.sh` y `python tools/test-models.py` ejecutados correctamente en Java 21. Análisis sintáctico de Java también realizado. No se compiló con NeoForge ni se ejecutó Minecraft en este entorno. El NBT de exportación de cadenas usa desplazamientos relativos según el formato observado en Create; su importación real debe validarse en juego. Los archivos locales previos sin LogbookChainLinks se admiten. No se ejecutan ticks del mundo ni se envían paquetes para crear conexiones.
