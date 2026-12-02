# 0.6.3 — Esquemas de Create

- Explorador en Taller > Abrir, con pestañas Locales y Create; detección de NBT en la carpeta schematics de la instancia (no la carpeta uploaded del servidor).
- Selección y ficha previa de dimensiones, bloques y datos detectados, con confirmación explícita. El diseño actual debe guardarse antes de importar.
- Lectura independiente de estructuras nativas: aire y structure_void omitidos, validación de dimensiones, estados, posiciones duplicadas y cantidad de bloques. Primera paleta en estructuras con varias alternativas. No se ejecuta NBT de entidades.
- Recuperación de ScrollValue de motores creativos y controladores, y conexiones relativas de transportadores de cadena compatibles. Los enlaces fuera de la selección se omiten. La representación de ruedas grandes conserva el centro virtual y reserva la estructura para exportación.
- Importación como borrador editable; guardado y exportación con nombre no destructivo. Se conservan los identificadores y el formato de planos locales.
- Límites: 32³, 4096 bloques (8192 experimental), 8 MiB comprimidos, 32 MiB de presupuesto NBT. Sin migración DataFixer; versiones posteriores rechazadas. No importa inventarios, filtros, datos arbitrarios de máquinas, entidades ni estructuras móviles ensambladas. Las propiedades desconocidas provocan rechazo. Los estados de transmisión se normalizan según el taller. No se garantiza una copia exacta de todos los datos del original.
- Se mantienen tres idiomas y 11 archivos regionales. No hay cambios remotos en GitHub.
- Se incluye un esquema sintético para prueba manual. Las pruebas Java puro no comprueban el lector de Minecraft ni el renderizado. No se ha compilado el JAR completo (Gradle no disponible).
