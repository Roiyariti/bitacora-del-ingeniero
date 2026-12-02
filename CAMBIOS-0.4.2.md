# 0.4.2 — Taller 3D interactivo (experimental)

Base exacta: Bitácora 0.4.1. Se mantienen recetas, diagrama de instrucciones, guías, datos del libro, protocolo, formatos NBT y límite de 4096 bloques/32³. No instalar ambas versiones simultáneamente.

## Controles
- Abre directamente en 3D. Clic izquierdo: colocar en la cara de la celda apuntada o en el plano Y activo cuando no hay un bloque delante. Contorno turquesa: destino; marrón: bloque apuntado; dorado: selección. La selección utiliza cajas de celda de 1×1×1, no las geometrías exactas de cada máquina.
- Clic derecho: borrar; arrastre derecho: orbitar. Central: copiar estado/seleccionar bloque. Shift+R: girar el seleccionado; R o Girar: rotar pincel. Shift sobre un bloque: tooltip.
- Rueda: zoom. Flechas: desplazar cámara. F: encuadrar el diseño. Y−/Y+: cambiar altura del plano. Planta/3D: vista auxiliar del mismo diseño; conserva pintura por arrastre en planta. Ctrl+Z/Y/S: deshacer/rehacer/guardar.
- La cámara no se reencuadra automáticamente al colocar cada bloque. Cuadrícula en perspectiva ortográfica. Sin cambios de bloques en el mundo real.

## Renderizado
Se conserva el modelo de bloque y se añade un nivel aislado de Ponder, construido a partir de los estados reales de cada celda; no se ejecutan ticks. Se consultan los datos del modelo y se intenta renderizar cada entidad de bloque con su renderer registrado. No se incluyen ni duplican binarios de Create/Ponder. La integración con Ponder es reflectiva para mantener el proyecto sin dependencia de compilación adicional. Si falla, conserva los modelos base cuando sea posible y muestra contornos de diagnóstico naranja; el error se registra en latest.log. El nivel se recrea cuando cambia el diseño, no al girar o acercar la cámara.

## Límites de esta revisión
No es una simulación cinética ni crea conexiones de cintas automáticamente; las máquinas con NBT especial, multibloques, fluidos y extensiones de terceros pueden seguir incompletas. Las propiedades siguen siendo manuales. Los contornos son de celda, no de colisión exacta. No se ha compilado contra NeoForge ni probado dentro de Minecraft con Create/Flywheel/Iris: la mejora visual es una hipótesis de integración que requiere prueba real. Si falla, conservar el JAR 0.4.1 y enviar latest.log y compilacion.log.

## Revisión de reconstrucción
- Seleccionar un bloque con clic central permite editar sus propiedades directamente en el inspector; al seleccionar otro material del catálogo se vuelve al pincel. Las ediciones entran en el historial.
- Encuadrar (F o botón Encuadrar/escala en 3D) calcula las ocho esquinas de la caja del diseño con el ángulo actual de cámara. La tecla de dirección se procesa antes de la navegación de widgets cuando no se escribe en un campo.
- El nivel de Ponder se comprueba antes de usarlo. Las entidades compatibles con VirtualBlockEntity se marcan explícitamente como virtuales; se guardan referencias por celda y se ajusta iluminación de Ponder. Si una entidad o el proveedor de ModelData falla, el resto de las celdas sigue disponible; se conserva el modelo base si falla la consulta de ModelData. El diagnóstico naranja es por celda y los mensajes repetidos se limitan por tipo de error/estado.
- Se mantienen exactamente los archivos de datos, red, cálculo, recetas, exportación e interfaces ajenas al taller de 0.4.1. No se ha probado la integración del juego. No se incorporan recursos ajenos nuevos.
