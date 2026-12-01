# 0.4.0 — Taller virtual de ingeniería (primera versión)

Base: 0.3.4, Minecraft 1.21.1, NeoForge, Create 6.0.10, Java 21. Sin nueva dependencia obligatoria. La Bitácora conserva su pantalla, recetas, datos del objeto y protocolo de red; se añade el botón Taller junto a las pestañas superiores. La hoja compartida no es editable.

## Uso
- Busca bloques por nombre o ID de registro. `create:` muestra Create; borra el filtro para ver vanilla y complementos instalados. El registro también puede contener bloques técnicos sin objeto de inventario.
- Construye sobre una capa Y. Clic izquierdo coloca/reemplaza, derecho borra, central copia el bloque y su estado. Arrastra para pintar o borrar. Rueda o Y +/- cambia altura. Flechas desplazan la cuadrícula X/Z. Escala cambia entre 16, 8 y 32 celdas visibles. Si los iconos quedan muy pequeños, usa 8 celdas o reduce la escala GUI de Minecraft.
- El panel derecho permite cambiar las propiedades registradas del pincel: eje, orientación, etc. Girar rota el pincel 90 grados si lo admite. Para editar un bloque existente, cópialo con el botón central, cambia las propiedades y vuelve a colocarlo.
- Capas / 3D alterna entre edición por capas y una vista estática de modelos de bloque. Arrastra para orbitar, rueda para acercar. La vista 3D no permite colocar directamente; vuelve a capas.
- Materiales cuenta bloques colocados, no costes de fabricación. Ctrl+C con el panel de materiales y sin foco en un campo copia la lista.
- Guardar crea una copia local NBT en `engineering-logbook/workshop/` de la instancia. Abrir muestra archivos de esa carpeta. Las copias no sobrescriben archivos existentes. El borrador permanece al volver a la Bitácora mientras la misma pantalla siga viva; guarda antes de cerrar el libro o salir del mundo. No forma parte de los 20 planos físicos del libro ni se comparte con la hoja.
- Exportar NBT guarda una estructura recortada en `schematics/` de la instancia para probarla en la mesa de esquemas de Create. No se coloca nada en el mundo ni se consumen objetos. El archivo no incluye entidades, inventarios ni datos de block entities. La lista de materiales cuenta bloques, no el coste final del cañón de esquemas.
- El límite inicial es 32×32×32, hasta 4096 bloques ocupados; deshacer/rehacer conserva 128 cambios individuales.

## Límites
No es una simulación de Ponder ni del mundo. No calcula conexiones cinéticas reales, RPM de un diseño, colisiones, redstone, funcionamiento de máquinas o transporte. Cintas y otros bloques de Create requieren estados y/o NBT específicos para funcionar al colocarlos; el editor solo conserva BlockState. Renderizadores dinámicos (ejes giratorios, piezas de block entities, fluidos) pueden verse incompletos o no aparecer. No hay holograma en el mundo; la exportación se diseñó conforme al formato de estructura de Minecraft y necesita una prueba real con Create.

## Validación
El script test-core.sh pasa las 990 comprobaciones anteriores y 22 del nuevo modelo virtual. No hay dependencias de NeoForge descargadas en el entorno de desarrollo de esta entrega; no se ha podido compilar el mod completo ni probar OpenGL o la importación dentro de Minecraft. No se garantiza compatibilidad de todos los complementos. Si se produce un fallo, enviar compilacion.log o latest.log y una captura.
