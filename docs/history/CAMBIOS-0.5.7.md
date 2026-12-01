# 0.5.7 — Molinos ensamblables

Actualización acumulativa de 0.5.6 (Minecraft 1.21.1, NeoForge, Create 6.0.10).

- Un molino nuevo empieza detenido. Coloca el bloque central completo en la cara frontal (opuesta a la salida de eje), luego velas en su plano. Se admiten bloques sólidos completos vanilla y carcasas de andesita/latón/cobre como centros. La orientación inteligente de las velas conserva el plano; Tab alterna las alternativas si se apunta a la cara ancha de una vela.
- Ctrl+E sobre un mecanismo compatible (o sobre la selección si no hay mecanismo apuntado) es la interacción común. E sobre la selección y Mayús+clic siguen disponibles. F1 documenta el control. Selecciona el soporte del molino para detenerlo con fiabilidad.
- Molino: el núcleo recorre las velas contiguas por caras en el plano del centro. Cuenta las etiquetas de Create y los bloques estándar de vela/marco/lana. Rechaza centros ausentes, rotores compartidos y cantidades insuficientes. Lee `minimumWindmillSails` y `windmillSailsPerRPM` de la configuración de Create (valores por defecto 8 y 8). La salida es 1–16 RPM según las velas válidas y el sentido; las unidades de esfuerzo se calculan mediante el sistema de redes existente. O invierte un molino activo; K ya no permite forzar RPM del molino.
- Los estados del diseño permanecen en la cuadrícula y los modelos del centro y las velas se transforman juntos alrededor del eje mediante la fase cinética del soporte. Pausar la simulación detiene la fase; al desactivar, el rotor vuelve a la posición de montaje. No se crean contraptions en el mundo del jugador. El inspector indica el número de velas, RPM posibles y SU cuando están disponibles.
- La configuración de actividad/sentido reutiliza el almacenamiento de fuentes, historial y borradores. Un valor no nulo de diseños 0.5.6 se interpreta como solicitud de activación en ese sentido, no como RPM; solo genera si el rotor es válido. Un molino nuevo inicia con cero.

## Alcance y limitaciones

Es un ensamblaje virtual planar (un centro y velas adyacentes); no reproduce todavía brazos de varios bloques de madera, superpegamento, contraptions tridimensionales arbitrarias, colisiones durante el giro ni selección de la geometría rotada. La selección y exportación usan las posiciones de montaje. Detén el molino antes de editar el rotor. Los valores de SU dependen del registro/configuración de Create y la integración existente. No se ha verificado el aspecto de las velas en Minecraft, las sombras, la exportación con el cañón o el resultado de la transmisión de este molino en el juego. No se ha ejecutado la compilación completa de NeoForge por falta de Gradle y dependencias en el entorno. No requiere una dependencia nueva.

## Prueba en juego

1. Colocar un soporte de molino y orientar la cara de montaje hacia el espacio disponible.
2. Seleccionar un bloque completo (por ejemplo piedra o carcasa de andesita) y colocarlo en la cara delantera.
3. Seleccionar vela blanca y colocar ocho velas contiguas al centro, idealmente dos en cada uno de los cuatro brazos. Verificar que la previsualización conserva el plano. Con siete velas, Ctrl+E debe indicar que falta una (configuración por defecto).
4. Apuntar al soporte y Ctrl+E: 1 RPM para 8 velas, 2 RPM para 16, etc. Acoplar un eje en la cara posterior. Verificar SU en inspector y funcionamiento de ejes y engranajes.
5. O invierte el sentido; P pausa; Ctrl+E desactiva y devuelve las velas a sus coordenadas de montaje. Guardar, cargar y comprobar los datos. Probar los controles previos y las redes de ruedas hidráulicas/cintas.
