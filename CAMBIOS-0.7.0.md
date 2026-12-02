# 0.7.0 — Industrial Laboratory experimental

Actualización acumulativa sobre 0.6.4; reúne avances de Resource Intelligence, Engineering Library, Connected Engineering y un primer laboratorio industrial abstracto.

## Biblioteca
- Pantalla independiente con búsqueda, orden alfabético o por fecha, lista sin el tope anterior de 500 y detalles de esquemas locales y de Create.
- Duplicación sin sobrescribir, eliminación por confirmación a `.logbook-trash` dentro de la carpeta correspondiente, restauración con sufijo en caso de colisión. No hay borrado permanente ni carpetas anidadas.
- La lectura y la importación conservan los límites y validaciones NBT existentes. Los proyectos modificados requieren guardar antes de abrir otro.

## Recursos y laboratorio
- Inventario principal por identificador de objeto, sin cofres, accesorios, fluidos ni discriminación de componentes. Requisitos, cantidades disponibles y faltantes. Optimización optativa por faltantes externos, con las preferencias manuales preservadas; captura de sesión, no se guarda en el libro.
- Coproductos garantizados por proceso y rendimientos esperados del objetivo. Las salidas aleatorias no se contabilizan como garantizadas.
- Simulación secuencial de operaciones en lotes, con inventario independiente, estaciones virtuales, tiempos estimados, pausa y avance de 10 segundos. Se bloquea ante falta de suministro; no modifica el mundo. No modela transporte físico, ejecución de máquinas de Create, filtros, tuberías ni resultados aleatorios reales.
- Comparador de equipo requerido frente a colocado y diferencias de materiales respecto al esquema cargado (referencia en memoria). No calcula producción física de la instalación ni un gemelo digital completo.

## Publicación
Icono y licencia conservados. Versión 0.7.0 experimental, no estable. Sin dependencias nuevas. Pruebas del núcleo y de recursos separadas de la validación de Minecraft/NeoForge.
