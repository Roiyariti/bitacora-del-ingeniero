# 0.5.1 — Continuidad cinética

Base: 0.5.0, Minecraft 1.21.1, NeoForge 21.1, Create 6.0.10.

## Diagnóstico y cambios
- El grafo anterior omitía indiscriminadamente todas las parejas cinta/cinta. Separa las conexiones internas del recorrido de las conexiones axiales entre dos cintas distintas. Los extremos y las poleas intermedias de recorridos completos se conectan a 1:1 si están adyacentes por el mismo eje de rotación. Un segmento central sin polea, una cinta incompleta o una orientación incompatible no transmiten energía por este camino. Se conserva la validación de los puertos nativos de otras máquinas.
- Reloj monotónico propio, con fracciones de tick y un límite de avance por cuadro para evitar saltos grandes. Los mixins opcionales de Catnip y Create se limitan a la escena virtual activa del hilo de renderizado. No modifican el reloj global de Ponder ni la velocidad de entidades del mundo real. El reloj del transporte de prueba comparte el tiempo de la escena.
- Create consulta el estado de congelación del mundo mediante getSpeed(); para la escena virtual se usa la velocidad teórica calculada. Flywheel se mantiene activo fuera del taller, pero dentro de su escena se selecciona la ruta de renderizado convencional, ya que no existe un gestor de visuales Flywheel propio. Los mixins externos usan las firmas verificadas en los JAR aportados (Create 6.0.10, Ponder 1.0.82, Flywheel 1.0.6).
- Reintento de errores de render por intervalo de cuatro segundos, sin recrear el diseño completo. Los errores persistentes conservan el diagnóstico en latest.log y contorno de aviso. El indicador del taller muestra cuántas cintas completas están activas.

## Prueba en juego
1. Crea tres cintas horizontales paralelas, con extremos alineados lateralmente. Coloca un motor creativo con la salida hacia la primera polea. O cambia RPM (16/32/64/128). El indicador debe mostrar cintas 3/3 y cada extremo debe tener las mismas RPM con signo.
2. Desplaza un tramo de forma que no tenga una polea alineada: no debe recibir energía. Inserta una polea intermedia si corresponde. Verifica sentidos de giro e inversión.
3. P detiene y reanuda el banco; T inicia el transporte visual de prueba. Mantén el taller abierto varios minutos y prueba con los shaders habituales. Si alguna pieza se congela, anota RPM, número de cintas activas y modelo; adjunta latest.log.
4. Verifica cadenas, engranajes, cajas de cambios, embragues y los planos guardados de 0.5.0.

## Límites
Se ejecutaron las pruebas Java puras, el parser de Java y la validación de modelos; no se compiló con las dependencias completas de NeoForge ni se ejecutó Minecraft. Las pruebas nuevas no comprueban la aplicación de mixins en tiempo de ejecución. La causa exacta de cada congelación observada todavía debe validarse. La simulación es cinética y visual, no un servidor Create completo: no simula brazos programados, recetas reales, estrés completo ni redes de fluidos. No se agregan dependencias ni se modifica el formato NBT.
