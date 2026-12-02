# 0.4.5 — Encuadernación, hojas técnicas y atril

Base íntegra: 0.4.4 Procesos EMI (Minecraft 1.21.1, NeoForge 21.1.209, Create 6.0.10, Java 21).

- Modelo cerrado original sin cambios. Variante separada para primera persona con las 11 piezas ornamentales reflejadas sobre X=8; misma geometría de tapas, páginas, lomo, esquinas y mismas transformaciones de mano. Tercera persona, inventario y suelo conservan el original.
- Hoja de bitácora basada en el mapa vacío aportado, con sus tres pliegues unidos, grosor físico y textura de papel técnico. Ángulos convertidos a los valores válidos del formato de modelos de 1.21.1.
- Libro abierto inspirado en el modelo de libro y pluma aportado. Cubiertas articuladas, páginas técnicas, metal, cinta, pluma. La geometría se adaptó a los ángulos compatibles, por lo que no es una copia exacta del modelo de origen. Variante local al abrir la bitácora, taller, resumen o guía si se renderiza el objeto en mano; animación de apertura muestra el modelo incluso cuando la interfaz oculta las manos. No sincroniza el estado de lectura en manos de otros jugadores.
- Atril vanilla: clic derecho con bitácora sobre un atril vacío; clic derecho para abrir el planificador; agacharse y clic derecho para recuperarla. Se almacena el ItemStack real. El protocolo de red conserva revisión, papel y planos, comprueba distancia, dimensión, bloque y permiso de modificación. Los dos extremos de una partida multijugador deben utilizar 0.4.5. Se añaden mixins acotados al ítem y al atril; el render original de libros vanilla se conserva. La sincronización del contenido de entidades de atril se habilita para que el cliente pueda identificar el libro.
- Marcadores de tela con colores diferenciados (taller verde petróleo, índice ocre, detalle burdeos y útiles azul). Animación de elevación interpolada en tiempo real y borde dorado para estado activo. Controles y geometría anteriores conservados. Nueva encuadernación, márgenes y detalles de papel compartidos por las pantallas.
- Planificador, EMI, taller cinético y exportación de la 0.4.4 conservados. No se modifica la simulación de Create.

## Validación
`bash test-core.sh` y `python3 tools/test-models.py` completados correctamente. Ver `TESTS-0.4.5.txt`. Las comprobaciones no ejecutan Minecraft. No se pudo ejecutar Gradle completo: no está instalado ni hay acceso DNS a services.gradle.org en este entorno. Verificar compilación, arranque, mixins, orientación real en mano y atril, y conservación de datos en el juego antes de usar con libros importantes. Hacer copia de seguridad del mundo antes de probar el atril. Probar también con shaders y mods de animación: pueden cambiar el render de manos.

## Prueba de atril
1. En mundo de pruebas, guardar un plano en un libro.
2. Colocar en atril, consultar el plano, modificarlo y guardar.
3. Cerrar, guardar y volver a abrir el mundo. Comprobar el modelo abierto y el plano editado.
4. Agacharse y hacer clic derecho; confirmar que se recupera un único libro con sus datos. Comprobar también al romper un atril con libro.
5. Comprobar que los libros normales siguen funcionando. Probar ambas manos y todas las orientaciones del atril.
