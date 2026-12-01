# 0.3.1 — Biblioteca y hojas de bitácora

Basado en 0.3.0; mantiene el árbol visual, cálculo y formato de datos existente.

- Biblioteca «Planos»: lista filtrable por nombre y producto, objetivo y tiempo, selección directa. El guardado se realiza en CUSTOM_DATA del ejemplar, no en una carpeta. Guardar actualiza el plano seleccionado; Guardar copia añade otro. Nuevo comienza un borrador. Se advierte antes de descartar cambios.
- «Cargar papel»: mueve papel normal de tu inventario al libro, hasta 64. «Compartir»: crea una hoja con los parámetros del plano actual, incluso si es un borrador, usando una unidad de papel. «Añadir hojas»: lista de hojas válidas del inventario, permite seleccionar una o importar todas; la importación consume las hojas y respeta el límite de 20. Se verifica en servidor la ranura y los datos originales al importar una sola hoja.
- Visor de hojas de solo lectura: nombre, objetivo, materiales, árbol, detalles, zoom, modos de vista, recetas en EMI y copia de guía. No muestra controles de guardado, papel ni importación. La hoja del creativo está vacía por definición; las hojas útiles se generan al compartir. Textura nueva y descripciones en los tooltips.
- Se mantienen los paquetes de confirmación correlacionados de 0.3.0. Protocolo de red 4: actualizar tanto cliente como servidor si juegas en multijugador. No se modifica el formato de los objetos guardados.
- Las hojas contienen la configuración del proyecto, no una copia de todas las recetas; el árbol se reconstruye con las recetas disponibles en el mundo receptor. Colgar hojas en paredes sigue pendiente.

## Prueba manual recomendada
1. Crear una bitácora, elegir un producto, escribir un nombre y Guardar. Abrir Planos, cerrar y volver a abrir el libro. Verificar nombre, objetivo y árbol.
2. Guardar copia con nombre distinto; comprobar dos entradas. Abrir cualquiera por nombre. Cambiar el borrador y probar la advertencia local antes de salir.
3. Llevar papel normal. Cargar papel, comprobar cantidad y reducción de papel normal. Compartir, comprobar que se genera la hoja y consume una unidad.
4. Abrir la hoja con clic derecho: verificar que hay árbol, materiales, detalles, zoom y copia de guía. Abrir una hoja de creativo: debe decir que está en blanco.
5. Abrir otra bitácora, Añadir hojas, seleccionar una hoja. Comprobar que se consume la hoja correcta y se añade el plano. Repetir con libro lleno y sin papel: debe mostrarse un error sin consumir objetos.
6. Reiniciar el mundo y comprobar persistencia. Repetir con cliente y servidor actualizados en multijugador.

## Validación
El motor y los mapeos visuales conservan 30 pruebas Java 21 existentes. Las pruebas de pantalla, paquetes de red, inventario y compilación de NeoForge requieren la instalación real; no se consideran superadas por esas pruebas unitarias.
