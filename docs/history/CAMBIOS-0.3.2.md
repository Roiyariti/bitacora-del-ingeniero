# 0.3.2 — Libro de ingeniería

Rework de presentación sobre 0.3.1, con inspiración visual en el libro abierto de Antique Atlas (archivos de referencia 3.1.2+1.21 y fuentes 1.20). Se inspeccionaron las texturas del libro, marcos, pestañas y estructura de pantalla. No se incorporan archivos, código ni texturas de Antique Atlas; los elementos se dibujan con primitivas gráficas originales.

- Libro abierto con tapa de cuero, canto de papel, costuras, esquinas de latón y lomo entre el índice y el plano desplegable.
- Pergamino claro, texto en tinta oscura, campos de escritura, pestañas con estado activo y controles con foco/hover.
- Diagrama cuadriculado de ingeniería con fichas, iconos de maquinaria, conexiones y colores ajustados al contraste del papel sin alterar los colores guardados.
- Biblioteca, productos y hojas conservan sus funciones. Información detallada y mensajes con tooltip.
- Visor de hoja suelta con marco de papel, sin controles de edición del libro.
- Distribución adaptativa con dos filas de controles en alturas menores de 260 píxeles GUI y tres filas en tamaños mayores. Los textos truncados de botones se muestran al pasar el cursor.
- Sin cambios en el motor, protocolo, inventario, recetas, objetos, formato de guardado o asignación de maquinaria. Se conserva la anulación del desenfoque vanilla.

Validación: 25 pruebas del motor, 5 de maquinaria y 14 casos de geometría de interfaz (libro y hoja), Java 21. La compilación completa con NeoForge y la visualización en Minecraft requieren una prueba real. Si el área de trabajo queda pequeña, reducir la escala de interfaz del juego. No se han agregado hologramas ni edición de estructuras.
