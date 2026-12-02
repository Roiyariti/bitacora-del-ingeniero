# Bitácora del Ingeniero 0.7.0 — Industrial Laboratory (experimental)

Minecraft 1.21.1 · Java 21 · NeoForge 21.1.209 (desarrollo) · Create 6.0.10 · EMI opcional.

Actualización acumulativa sobre 0.6.1, con selector visual de procesos alternativos, vista EMI y preferencia automática por materiales ordinarios. Conserva la fuente pixelada nativa y planificación por objetivos. El montaje asistido se conserva. El nombre visible y el archivo JAR pasan a español. Se conserva `engineeringlogbook` como identificador de mod, los registros de objetos y el directorio de proyectos. No instales simultáneamente los dos JAR. Haz una copia de tu mundo y de `engineering-logbook` antes de probar.

## Novedades 0.7.0

- Taller > Abrir: biblioteca de esquemas locales y Create, búsqueda, orden por nombre/fecha, detalles NBT, duplicación y papelera recuperable. La eliminación requiere confirmación y nunca borra permanentemente. Los originales no se sobrescriben.
- Bitácora > Recursos (o Ctrl+Mayús+L): requisitos frente al inventario principal, coproductos y resultados esperados. Optimizar inventario usa una captura de recursos externos disponibles para seleccionar recetas; no consume objetos, no modifica el NBT y no descuenta los materiales del grafo bruto.
- Recursos > Simulación: procesamiento secuencial por lotes con estaciones, tiempos estimados y consumo de entradas; usa inventario virtual. Actualizar reinicia la sesión con inventario real; Suministro virtual completa los requisitos externos planificados. No es una simulación física ni modela logística o probabilidades reales. Los datos de componentes de ítems no se distinguen.
- Taller > Proyecto: comparación del equipo requerido y materiales añadidos/retirados desde la carga de un esquema. Referencia de sesión, no historial persistente. Ctrl+Mayús+L abre el comparador.
- Conserva la metadata, icono, idiomas, licencia, EMI y modId de 0.6.4. Sin dependencias nuevas.

## Idiomas

Selecciona el idioma en Opciones > Idioma de Minecraft. Español, inglés y portugués brasileño incluidos; otras variantes comparten traducción y los idiomas no cubiertos usan inglés. Cierra y vuelve a abrir la Bitácora después de cambiarlo. Consulta `CAMBIOS-0.6.0.md` y `tools/localization-source.json`.

## Uso rápido

1. Abre el Taller y pulsa Molino o Ctrl+W.
2. Coloca un soporte o pulsa sobre uno existente. La orientación se cambia desde el panel; para una plantilla vertical eleva el soporte si está cerca del suelo.
3. Pulsa Añadir unión de andesita, o coloca manualmente un bloque sólido compatible en la celda frontal resaltada.
4. Pulsa Plantilla simétrica para colocar las velas en cruz, o Pincel de velas y haz clic sobre las casillas azules. Si las velas existentes no coinciden con el plano, usa Alinear velas existentes.
5. Pulsa Ensamblar molino (botón fijo inferior) o Ctrl+E apuntando al soporte/rotor. Si el banco está pausado, P lo reanuda. Pulsa otra vez para desensamblar. El cálculo de estrés sigue activo.

Los contornos dorados indican el soporte y unión, verdes las velas conectadas y azules las posiciones sugeridas. El panel derecho se desplaza con la rueda. Ctrl+Z / Ctrl+Y deshacen y rehacen la plantilla o reparación en una operación.

## Compilación Linux

```bash
chmod +x build.sh test-core.sh
set -o pipefail
./build.sh 2>&1 | tee compilacion.log
```

Requiere JDK 21, curl, unzip, sha256sum y acceso a internet para resolver Gradle 8.12.1 y NeoForge. JAR esperado: `build/libs/bitacora-del-ingeniero-neoforge-1.21.1-0.7.0.jar`.

## Validación

`CAMBIOS-0.6.4.md` documenta novedades y límites. `TESTS-0.6.4.txt` contiene resultados locales. Los archivos anteriores se conservan como historial. No se ejecutó Minecraft ni se compiló el JAR completo en este entorno (Gradle no disponible); las pruebas de lógica no comprueban la integración gráfica.

## Planificación inteligente

Pulsa Modo en la Bitácora para elegir Equilibrado (método anterior), Menos materiales, Menos trabajo, Menos estrés, Menos máquinas o Manual. Selecciona un proceso del diagrama antes de pulsar Modo para comparar sus recetas; los indicadores comparan el plano completo manteniendo las recetas actuales de las demás etapas cuando sigan siendo alcanzables. Elegir fija una receta; Automático elimina esa elección. Los cambios se guardan con el plano al pulsar Guardar. La búsqueda es limitada y no garantiza óptimo global. El tiempo es trabajo acumulado, no duración real de una fábrica.

## Procesos alternativos
Pulsa Alternativas (N) en una ficha o Mayús + clic derecho sobre ella. Selecciona un método en la lista; Datos alterna entre vista gráfica y métricas en pantallas pequeñas. Usar este proceso fija su receta; Automático retira la selección explícita y el suministro externo elegido. Volver no cambia el plano. EMI abre la receta exacta si está disponible.

## Importar esquemas de Create
Usa Esquema y pluma en el mundo y guarda el archivo. Abre Taller > Abrir > Create. Selecciona el NBT y confirma Importar copia. Guarda el diseño previo si hay cambios. Amplía el diseño y usa Exportar NBT para producir otro archivo en `schematics/`; el original no se sobrescribe. Límite de 32³ y 4096 bloques editables (8192 experimental). El aire no ocupa espacio. Se recuperan los estados de bloques, las RPM de motores creativos y reguladores si están presentes y los enlaces internos de transportadores de cadena compatibles. No se importan inventarios, filtros, entidades, contraptions ensambladas ni otros datos NBT arbitrarios. Los esquemas antiguos no se migran automáticamente; los bloques desconocidos provocan rechazo.

Prueba manual: copia `tests/fixtures/logbook_import_demo.nbt` a la carpeta `schematics/` de la instancia; el ejemplo sintético contiene 5 bloques editables, un motor a 64 RPM, tres ejes, una piedra y una celda de aire explícita. La lectura real dentro de Minecraft no ha sido ejecutada en este entorno.

## Publicación
La metadata y licencia del JAR de publicación se conservan, con descripción actualizada e icono oficial. `docs/licenses/previous-MIT.txt` conserva los permisos previos. EMI sigue siendo opcional.
