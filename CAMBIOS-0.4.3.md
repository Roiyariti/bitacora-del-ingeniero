# 0.4.3 — Edición gráfica y laboratorio cinético

- Modelo 3D del libro basado en la geometría de los dos modelos aportados, con engranaje reducido, cierres, refuerzos y marcapáginas. Textura del libro retocada y atlas de metales original. No incluye las texturas originales de Create. Verifica los derechos del modelo de libro y del diseño derivado antes de redistribuirlo.
- Transformaciones explícitas para primera/tercera persona, GUI, suelo y marcos. Necesitan comprobación visual en juego.
- Tema común de papel marfil, latón y verde técnico. Transición visual de apertura y cambio de página en la ida/vuelta del taller.
- Renderizado por capas de mundo y ModelData, con paso separado de entidades y transparencia, culling de caras y respaldo al modo anterior (V).
- Puente experimental al cálculo de ratios de Create mediante reflexión, sin invocar la propagación de servidor. Un grafo acotado resuelve redes locales, inversiones, conflictos y límite de 256 RPM (límite fijo experimental).
- Conexión de cintas horizontales a partir de dos ejes paralelos, con inicio, fin y controlador virtual. Deshacer como una sola operación. No se simulan cintas inclinadas ni su inventario real.
- Palancas y señal local a embrague/cambio de marcha. Motor creativo como fuente de RPM de prueba. No hay simulación general de redstone, estrés, fuentes de agua/vapor, recetas, fluidos ni transferencia real de objetos o sincronización de brazos.
- No se ejecutan ticks de servidor ni se modifican bloques del mundo real. Los planos siguen almacenando estados de bloques, no NBT de máquinas ni inventarios; la exportación requiere configurar mecanismos después de colocarla.

## Controles
1. Colocar motor creativo y ejes orientados correctamente. P activa/detiene la prueba; O cambia entre 16, 32, 64 y 128 RPM.
2. Para cinta: coloca dos ejes paralelos a igual altura, separados en dirección perpendicular a su eje (1–20 bloques). Clic central en el primero, B, clic izquierdo en el segundo. Escoge otro bloque o pulsa B para cancelar. Ctrl+Z deshace la operación completa.
3. Coloca una palanca al lado de un embrague. Mayús+clic sobre la palanca o clic central y E. La palanca por sí sola no genera energía.
4. Clic central en una máquina: RPM calculadas en inspector. V alterna modo mundo/compatibilidad. Revisa latest.log si hay modelos incompletos.
5. Probar con y sin shaders, con vidrio, bloques vanilla, ejes, engranajes y cintas.

## Validación
Pruebas Java 21 del núcleo ejecutadas correctamente, incluida la nueva prueba de grafo cinético. No se compiló NeoForge ni se ejecutó Minecraft en el entorno de entrega. La API de Create fue contrastada con su rama pública mc1.21.1/dev, no con un JAR local de 6.0.10; el puente reflexivo es experimental. El resultado visual y la compatibilidad con Iris/Flywheel quedan por probar. Si hay fallo de compilación, conservar compilacion.log; si falla el taller, enviar latest.log y vídeo.
