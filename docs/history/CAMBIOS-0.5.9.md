# 0.5.9 — Montaje asistido

- Cambio de nombre visible del mod y categoría de teclas a «Bitácora del Ingeniero»; nombre del JAR en español. Sin modificar ID interno, registros, formatos NBT ni dependencias.
- Asistente lateral de molinos, botón Molino y Ctrl+W. Progreso del soporte, unión, velas y validez; RPM potencial y efectiva; acción fija de ensamblaje/desensamblaje.
- Control explícito de orientación del soporte y colocación de unión de andesita. Contornos de soporte, unión, velas conectadas y casillas disponibles.
- Plantilla en cruz adaptada al mínimo configurado de velas; conserva colores/estados de velas existentes salvo orientación, valida límites, colisiones con bloques y reservas de ruedas. Rechaza compartir rotor. Se deshace como una sola acción.
- Colocación manual guiada en el plano correcto a partir de las posiciones contiguas del rotor; previsualización y confirmación de una misma celda. Corrección del caso en que apuntar al soporte sugería una vela fuera del plano del bloque central.
- Reparación explícita de orientación de paneles contiguos en el plano; no mueve velas desconectadas o fuera del plano. No modifica rotores ajenos deliberadamente.
- Ctrl+E tiene prioridad en la escena, separa interacción de pincel y no activa una selección antigua al apuntar a espacio vacío. Selección de rotor en movimiento mediante inversión de la transformación angular. Reconoce pausas globales.
- Se conservan las funciones anteriores de Bitácora, EMI, atril, revestimiento, almacenamiento y taller. No se han ejecutado pruebas de integración en Minecraft.

## Límites

El rotor sigue siendo planar, con un bloque de unión y velas contiguas. No se implementan todavía contraptions 3D libres, superpegamento, colisiones durante el giro ni física del viento. La reparación no puede corregir un rotor construido en un plano diferente al elegido. Se recomienda desensamblar antes de editar con herramientas generales. La plantilla puede no caber cerca de los límites del taller. No modifica el mundo real.

## Pruebas manuales pendientes

- Abrir el asistente en distintas escalas de interfaz y con paquetes de recursos.
- Seleccionar soporte existente y construir en las seis orientaciones, incluida la unión automática.
- Añadir y alinear velas manualmente, usar plantilla, deshacer y rehacer, probar un espacio ocupado.
- Arrancar y detener con botón y Ctrl+E, incluyendo pulsar sobre una vela que está girando.
- Transmitir RPM y estrés a ejes, guardar, volver a abrir y exportar.
- Comprobar que el listado de mods muestra Bitácora del Ingeniero y que los mundos anteriores conservan sus objetos.
