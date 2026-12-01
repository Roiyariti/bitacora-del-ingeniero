# 0.4.1 — Lectura del árbol y taller

Base: 0.4.0. Se conservan el formato de datos del libro y hojas, protocolo de red,
catálogo de recetas, motor Planner, estados de bloques, formato de diseños y exportación NBT.

## Diagrama
- Eliminadas las condiciones que dejaban fichas sin contenido al alejar la vista.
- A partir del 68% se utiliza la representación detallada. Debajo, las fichas
  redistribuyen iconos en filas según el espacio real de pantalla, conservando al
  menos el producto y mostrando máquinas y entradas cuando caben. El signo + abre
  la guía cuando hay más iconos que espacio. Las cantidades y títulos se muestran
  si caben; a escalas extremas se consultan con el cursor. Los textos no pueden
  seguir completamente legibles en una tarjeta de pocos píxeles.
- Las etiquetas de conexiones intentan colocarse a cualquier escala, sin cubrir
  fichas ni otras etiquetas. Cuando no hay hueco, el tooltip de la línea conserva
  sus cantidades y destino.
- Clic derecho en una ficha o botón «Guía del proceso» del panel derecho: abre
  una página independiente desplazable, de solo lectura. Disponible también
  en hojas compartidas. Los iconos de la guía abren recetas en EMI si está instalado.
- La guía utiliza las entradas seleccionadas, cantidades por operación y totales,
  equipo, rendimiento, estrés, coproductos garantizados, notas y pasos orientativos
  según la máquina. No es una simulación ni reemplaza las recetas exactas de EMI.
- Clic izquierdo en el icono sigue consultando EMI; arrastrar una ficha en edición
  sigue moviéndola. Los paneles retráctiles se conservan.

## Taller
- El arrastre interpola las celdas intermedias de una capa. Deshacer/rehacer
  trata el trazo completo como una operación (historial de 128 operaciones).
- Ctrl+Z / Ctrl+Y / Ctrl+S fuera de campos de texto: deshacer, rehacer, guardar.
- F en vista 3D restablece la cámara y el zoom, fuera de campos de texto.
- Los iconos de bloques se muestran también en celdas pequeñas cuando hay espacio.
- Exportación NBT conserva estados y posiciones, no inventarios ni datos especiales
  de entidades de bloque; cintas y máquinas pueden necesitar ajuste posterior.
- No se añade simulación cinética, edición directa en 3D ni hologramas en el mundo.

## Verificación
`bash test-core.sh` pasa en Java 21. Se comprobó sintaxis Java con el analizador de javac,
no resolución de tipos contra Minecraft/NeoForge ni ejecución en el juego.
