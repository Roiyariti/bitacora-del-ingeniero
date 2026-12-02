# 0.4.4 — Procesos y EMI

Base: 0.4.3 Gráfica y Cinética, sin sustituir el modelo 3D ni el taller.

- Diagrama inicialmente compacto. Expandir/Compactar cambia el nivel visual de todas las fichas; Vista conserva el modo de ingeniería. Se reorganiza la vista sin eliminar las posiciones guardadas del plano.
- Fichas expandidas con entradas, salida, iconos grandes de equipo, RPM, ocupación y acceso a la guía. Clic derecho abre la guía en cualquier nivel de zoom.
- Dos barras inferiores: procesos/equipo y materiales externos. Rueda sobre cada barra para desplazar iconos; clic en el título o Ver para abrir listas completas. Clic en iconos consulta EMI.
- Resumen con procesos en orden de dependencias, equipo estimado por estación, multiplicidad de ruedas trituradoras, materiales y sobrantes. Independiente de ramas plegadas. No es una lista completa de bloques para montar la instalación; no incluye toda la transmisión ni equipos adicionales de calor/transporte.
- Guía con cantidades estimadas de equipo y condiciones conocidas de la receta. Consulta EMI por ID exacto, o por coincidencia única de receta respaldada. Si no se encuentra, consulta alternativas del resultado. Se intenta restaurar la pantalla de origen cuando se cierra EMI y vuelve al inventario temporal.
- EMI sigue siendo opcional. El planificador usa las recetas del juego que admite; no importa todas las recetas sintéticas, ni incrusta los widgets animados de EMI. La previsualización usa modelos de ítem, no una simulación 3D del proceso.
- IDs de objetos y formato de datos sin cambios. Java 21, Minecraft 1.21.1, NeoForge 21.1.209 y Create 6.0.10.

## Validación
Se ejecutó test-core.sh con Java 21; todas las pruebas pasaron, incluyendo 31 casos nuevos de resumen y geometría. No se realizó la compilación completa de NeoForge ni pruebas en Minecraft/EMI. Probar con EMI instalado y sin EMI; verificar volver de una receta, barras con rueda, distintos tamaños de GUI, compactar/expandir, y recetas de Create (prensa, mezcla, trituración y fluidos).
