# 0.4.7 — Pulido visual y navegación

Compilar con Java 21: `bash build.sh 2>&1 | tee compilacion.log`. Ver `CAMBIOS-0.4.7.md` y `TESTS-0.4.7.txt`. JAR: `build/libs/engineering-logbook-neoforge-1.21.1-0.4.7.jar`.

# 0.4.6 — Procesos EMI integrados

Compilar con Java 21: `bash build.sh 2>&1 | tee compilacion.log`. Ver `CAMBIOS-0.4.6.md` para detalles y límites.

# 0.4.5 — Encuadernación y atril

Compilar con Java 21: `bash build.sh 2>&1 | tee compilacion.log`. Ver `CAMBIOS-0.4.5.md` para cambios, controles y limitaciones.

# 0.4.4 — Procesos, materiales y navegación EMI

Compilar con Java 21: `bash build.sh 2>&1 | tee compilacion.log`. Ver `CAMBIOS-0.4.4.md`.

# 0.4.3 — Edición gráfica y laboratorio cinético experimental

Compilar: `bash build.sh 2>&1 | tee compilacion.log`. Java 21, NeoForge 21.1.209, Minecraft 1.21.1, Create 6.0.10. Sustituye el JAR anterior; conserva los IDs de objetos y los planos. Ver `CAMBIOS-0.4.3.md`.

# 0.4.2 — Reconstrucción revisada del taller 3D

Ver `RECONSTRUCCION.md` para el estado recuperado, y `CAMBIOS-0.4.2.md` para controles y límites. Compilar con `bash build.sh`. JAR esperado: `build/libs/engineering-logbook-neoforge-1.21.1-0.4.2.jar`. No se ha ejecutado el build de NeoForge en este entorno.

# 0.4.1 — Diagrama legible y guías de proceso

Ver `CAMBIOS-0.4.1.md` para las mejoras de zoom, guías y taller.

# 0.4.0 — Taller de ingeniería

Ver `CAMBIOS-0.4.0.md` para controles y límites. El resto de la Bitácora conserva la base 0.3.4.

# Actualización 0.3.4: claridad del árbol, tipografía y navegación

Ver `CAMBIOS-0.3.4.md` para todos los cambios, controles y límites. Es acumulativa sobre 0.3.3.

# Actualización 0.3.3: iconos de fluidos, EMI y paneles plegables

Ver `CAMBIOS-0.3.3.md`. Incluye el tema de libro de 0.3.2 y las funciones de versiones anteriores.

# Actualización 0.3.2: interfaz de libro

Ver `CAMBIOS-0.3.2.md` para el rework visual y las pruebas. Se mantienen las instrucciones y funciones de 0.3.1 descritas abajo.

# Actualización 0.3.0

Consulta CAMBIOS-0.3.0.md para las novedades y las pruebas recomendadas. La documentación de la versión anterior se conserva a continuación como referencia.

# Bitácora del Ingeniero 0.2.1 — reconstrucción funcional independiente

Minecraft 1.21.1 · NeoForge 21.1.209 · Java 21 · Create 6.0.10. EMI opcional. No incluye código, texturas ni bibliotecas de Cretania. Sustituye la 0.1.0; no instales ambas versiones a la vez. Las recetas y las API se adaptan a Minecraft 1.21.1, no a la versión de Minecraft de Cretania.

## Compilar en Linux

```bash
bash build.sh 2>&1 | tee compilacion.log
```

El script requiere Java 21, curl, unzip, sha256sum e internet. Ejecuta primero las pruebas del motor y después Gradle 8.12.1/NeoForge. Si termina con BUILD SUCCESSFUL, instala `build/libs/engineering-logbook-neoforge-1.21.1-0.2.1.jar` en tu instancia de pruebas (cliente y servidor si juegas en multijugador). El JAR aún no se ha compilado en este entorno: no hay Gradle instalado ni se ha validado la integración de Minecraft. Haz copia de seguridad de tu mundo antes de probar esta versión experimental.

## Corrección 0.2.1: interfaz nítida

- Se anula `renderBackground` únicamente en LogbookScreen: la pantalla ya dibuja su propio fondo opaco, por lo que no necesita el desenfoque vanilla.
- Botones con aspecto propio y estados de foco, puntero y desactivación; se conserva la entrada y narración de Button.
- Campos de texto con fondo, borde y colores integrados.
- No se modifica el motor de cálculo, el protocolo de red, los identificadores de objetos ni el formato de los planos de 0.2.0. Sustituye el JAR anterior, no instales ambos. La corrección gráfica requiere comprobación dentro del juego.

## Cambios respecto a la 0.1.0

- Receta sin forma con libro, aleación de andesita y engranaje pequeño, equivalentes de los componentes identificados en la receta de Cretania.
- Almacenamiento de proyectos por ejemplar físico mediante datos de ItemStack; 20 planos y 64 papeles por libro. Ya no escribe planos en config. Los guardados locales de la 0.1.0 no se migran automáticamente: conserva esos archivos si los necesitas.
- Guardar, borrar, cargar papel, compartir un plano guardado en una hoja, añadir hojas del inventario. Las operaciones se envían al servidor, que comprueba la mano, revisión, capacidad y consumo de papel. Si se llena el inventario, la hoja se deja caer junto al jugador.
- Las hojas se abren con clic derecho para consultar el proyecto en modo de solo lectura. Importar hojas las consume. El papel almacenado se gasta primero; si no queda, se consume papel del inventario.
- Modo de edición separado; fichas expandidas con iconos de ingredientes, conexiones de colores, disposición automática, contador de procesos completados y sugerencia de la menor RPM que permite completar la etapa con una sola máquina según el modelo actual.
- Dos métodos experimentales de extracción renovable (adoquín y basalto), con tiempo fijo de regeneración separado de la velocidad de taladro y componentes reutilizables. No construyen ni accionan máquinas: son cálculos de planificación.

## Uso

Craftea la Bitácora o búscala en la pestaña de herramientas del creativo. Clic derecho en el aire, o J con el libro en la mano. Busca un producto, indica cantidad, minutos y RPM. Usa Calcular tras cambiar parámetros. Guarda el plano antes de compartirlo. Para cambiar de plano usa Anterior/Siguiente. El panel derecho contiene métodos, materiales base, RPM particulares, progreso, colores y resumen. Rueda sobre el mapa para zoom; arrastra el fondo para desplazarlo. Activa Edición para mover fichas. Cargar papel toma del inventario hasta llenar el libro. Compartir produce una hoja física; Añadir hojas importa las hojas válidas hasta llenar el libro. El cliente espera la confirmación de la revisión del objeto antes de otra operación de guardado.

## Fidelidad y límites

Referencia funcional: `emi-1.0.2.jar` incluido en `Cretania-Investigacion.zip`, en particular sus definiciones de objetos, datos de materiales base y extracción, y claves de interfaz en español. El código Java y la interfaz son propios. La apariencia exacta y las animaciones del cliente original no se han verificado mediante capturas del juego. No incluye traducciones ni arte copiado de Cretania.

El motor usa tiempos aproximados y recetas sincronizadas por Minecraft. No importa todas las recetas sintéticas de EMI, no reproduce aún los modelos específicos por máquina, no descuenta coproductos, no calcula salidas aleatorias y omite recetas especiales sin adaptador. Los componentes reutilizables se muestran en los dos métodos de extracción renovable, no en todos los procesos. Los yacimientos no renovables, la tabla completa de materiales base, las escenas de máquinas trabajando y los planos colgados con dimensiones y zoom ajustables siguen pendientes. El límite técnico de 8192 caracteres por plano es propio de esta implementación y puede impedir guardar grafos muy complejos. Los planos se recalculan al abrirse con el catálogo actual: aún no son instantáneas inmutables de recetas. La interfaz no reproduce la pestaña original de EMI: se abre con el objeto o la tecla J. La integración con Create, EMI, sincronización cliente-servidor, NBT y consumo de inventario necesita pruebas reales de juego. No está verificado que compile el proyecto completo.

## Pruebas realizadas

`bash test-core.sh`: 20 pruebas del motor puro superadas en Java 21. Incluyen sugerencia de RPM, límite de 256 RPM, regeneración independiente de RPM y componentes reutilizables. No son pruebas del juego, del protocolo de red ni de los datos de ItemStack.

Referencias de API: https://docs.neoforged.net/docs/1.21.1/networking/payload/ ; https://mappings.dev/1.21.1/net/minecraft/world/item/component/CustomData.html ; https://github.com/Creators-of-Create/Create/tree/mc1.21.1-6.0.10 .


Actualización 0.3.1: consulta CAMBIOS-0.3.1.md para la biblioteca, papel, visor de hojas y pruebas manuales.

## 0.4.9 — Enlace inteligente
Consulta `CAMBIOS-0.4.9.md` para los controles, los límites y las pruebas de la colocación asistida (G, Tab, R) y la nueva inspección de enlaces cinéticos.

## 0.5.0 — Redes de transmisión
Consulta `CAMBIOS-0.5.0.md`: transmisiones encajonadas, enlaces de transportadores de cadena (C), cajas de cambios, poleas intermedias, y luz de inspección (L). Pruebas: `TESTS-0.5.0.txt`.

## 0.5.1 — Continuidad cinética
Consulta `CAMBIOS-0.5.1.md` y `TESTS-0.5.1.txt`: propagación entre poleas de cintas distintas, reloj local, renderizado virtual aislado de Flywheel, reintentos y diagnóstico de cintas activas.
