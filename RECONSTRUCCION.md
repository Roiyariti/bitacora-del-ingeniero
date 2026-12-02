# Bitácora del Ingeniero — estado recuperado

## Base verificable
Se recuperaron los ZIP originales de 0.4.1 y 0.4.2. Se compararon por ruta y contenido. La revisión aplica los cambios del taller de 0.4.2 sobre la base de 0.4.1 y añade correcciones puntuales. No es una recuperación literal del chat eliminado. Las notas CAMBIOS-0.3.* y CAMBIOS-0.4.* contienen el historial disponible en los archivos. El mod conserva su identificador engineeringlogbook, la licencia MIT y la versión 0.4.2; este ZIP reemplaza al 0.4.2 anterior, no se instala junto con él.

## Entorno
Minecraft 1.21.1, NeoForge 21.1.209 (objetivo de compilación), Java 21, Create 6.0.10, EMI opcional. No se incluyen binarios de esas dependencias. Ponder se obtiene en ejecución desde las dependencias de Create.

## Estado funcional preservado
- Bitácora física, datos por ItemStack, hojas y operaciones servidor/cliente.
- Catálogo de recetas, cálculo de insumos, tiempos, RPM, estrés, métodos renovables aproximados y diagramas de procesos.
- Guías de procesos, paneles e integración opcional con EMI.
- Taller: diseño virtual 32x32x32, máximo 4096 bloques, guardado local, lista de materiales y exportación a NBT de estructura. El archivo de formato WorkshopFiles.java no cambia. Los NBT no guardan datos de entidades de bloque.

## Objetivo actual
Construir el mecanismo directamente en 3D, sin depender de la planta 2D. Conservar planta como vista auxiliar del mismo diseño, no como proyecto separado. Renderizar modelos estáticos y partes dinámicas de Create por medio de entidades de bloque virtuales. No alterar el mundo real ni simular producción.

## Revisión 0.4.2
Consulta CAMBIOS-0.4.2.md para detalles y controles. Se comprobaron las firmas de PonderLevel y VirtualBlockEntity en la rama mc1.21.1/dev de Ponder, no el binario exacto instalado por el usuario. No se garantiza que todos los renderizadores funcionen ni que todos los modelos dinámicos aparezcan: Flywheel, multibloques, fluidos, cintas y entidades con datos especiales pueden requerir adaptadores.
Referencias técnicas:
- https://github.com/Creators-of-Create/Ponder/blob/mc1.21.1/dev/common/src/main/java/net/createmod/ponder/api/level/PonderLevel.java
- https://github.com/Creators-of-Create/Ponder/blob/mc1.21.1/dev/common/src/main/java/net/createmod/ponder/api/VirtualBlockEntity.java

## Compilar y probar
Desde engineering-logbook: `bash build.sh 2>&1 | tee compilacion.log`.
Usar Java 21. El script descarga Gradle si no está disponible; requiere red y las dependencias NeoForge. Instalar solo el JAR nuevo en una instancia de pruebas, guardando el antiguo fuera de mods. Hacer copia del mundo y los planos.

Lista de pruebas manuales:
1. Abrir Bitácora, comprobar recetas, diagrama y guía de proceso.
2. Abrir taller; debe comenzar en 3D en una pantalla nueva. Colocar un eje y un engranaje, colocar un bloque encima y al lado, girar cámara, zoom, F.
3. Probar prensa, mezcladora, ventilador, brazo mecánico y engranajes grande/pequeño; revisar piezas visibles en cada ángulo. Si faltan, enviar vídeo y latest.log. Un contorno naranja indica fallo detectado, pero su ausencia no demuestra que el modelo esté completo.
4. Seleccionar bloque con clic central, cambiar orientación/propiedades en inspector, deshacer/rehacer.
5. Cambiar a planta y volver a 3D; conservar el diseño. Guardar, crear uno nuevo y abrir el NBT guardado. Exportar a schematics y comprobar la estructura en Create.
6. Repetir con shaders desactivados y, si funciona, activados. Comparar errores y rendimiento.

## Límites y próximos pasos
Las pruebas de Java puro y sintaxis están en TESTS.txt. No se realizó compilación NeoForge completa: Gradle no estaba instalado y la red de este entorno no resolvió services.gradle.org. No se ejecutó Minecraft. Si el build falla, enviar compilacion.log antes de modificar dependencias. Si compila pero faltan piezas, identificar cada bloque/estado para adaptar el renderizado. Después de resolver la fidelidad visual: uniones de cintas, ensamblaje contextual, previsualización cinética, cálculo de conexiones y RPM. No son funciones implementadas todavía.
