# 0.3.4 — Claridad de ingeniería

Actualización acumulativa de 0.3.3 para Minecraft 1.21.1, NeoForge 21.1 y Create 6.0.10.

## Mejoras
- Tipografía: encabezados y pestañas con jerarquía de libro; datos técnicos y etiquetas con la fuente uniforme incorporada en Minecraft. Medición del texto en la fuente que lo dibuja, truncamiento con puntos suspensivos y texto del diagrama alineado a píxeles de la GUI. El nivel de detalle de las fichas disminuye cuando se aleja el zoom para no superponer textos.
- Árbol: flechas hacia el proceso que consume cada material, entradas con puertos separados, rutas ortogonales, colores semánticos (objeto, fluido, suministro, objetivo) y colores personalizados existentes. Etiquetas de cantidad con icono, fondo y borde; se evitan colisiones con fichas y otras etiquetas. Si no hay espacio, se omite la etiqueta, pero al pasar el cursor por la línea se muestran origen, destino, cantidad total y por operación. Ctrl+clic en una etiqueta abre EMI si está instalado y admite el material.
- Foco: al pasar por una ficha se resaltan sus dependencias y sus rutas al objetivo; Foco conserva el resaltado de la ficha seleccionada al apartar el cursor. Se distinguen objetivo, selección, completado, material base, rama plegada, fluidos, recetas alternativas y etapa más ocupada. Esta última es un indicador estimado, no una simulación de cuellos de botella.
- Fichas: icono de resultado más grande, agrupación de equipo, entradas/salida y métricas, barra de ocupación con más contraste. Paleta específica para mezclado, lavado, trituración, prensado, fundición y trabajo manual.
- Barra de herramientas del plano: orientación horizontal/vertical, compactar/expandir espaciado, Foco, centrar selección, leyenda y ordenar. En ventanas estrechas aparecen abreviaturas con ayuda al pasar el ratón. La leyenda se despliega si hay espacio suficiente; pliega paneles o reduce la escala GUI si no cabe.
- La orientación, el espaciado automático y el foco son preferencias temporales de la vista; ordenar no borra las posiciones guardadas. Arrastrar en edición sí guarda la posición del nodo desplazado. Restablecer disposición borra las posiciones manuales, como antes.
- Tooltips de objetos y equipo ampliados con origen del registro, cantidades y contexto, RPM y ocupación. Para conexiones se muestran cantidades por operación y totales, no flujos instantáneos. Cubetas e integración EMI previas conservadas.
- Panel derecho: resumen, equipo, producción, potencia, métodos y acciones, con métricas alineadas y secciones desplazables. Se mantienen alternativas, coproductos, datos de diagnóstico y materiales globales. Visor de hojas conserva su modo de solo lectura y las mejoras gráficas.

## Límites y validación
No se ha modificado el motor de cálculo, registro de recetas, red, guardado ni contenido de los objetos. No se han añadido dependencias de fuentes, EMI ni Antique Atlas. Se usan las fuentes incorporadas en Minecraft, que pueden cambiar con paquetes de recursos.

El grafo usa rutas ortogonales y un algoritmo de ordenación por niveles; no garantiza eliminar todos los cruces en grafos grandes o fichas desplazadas manualmente. Las etiquetas que no caben se omiten y pueden consultarse mediante el tooltip de línea; en zoom extremo se muestra una vista general. El panel lateral mantiene el detalle completo.

Pruebas locales con Java 21: 25 de planificación, 5 de asignación visual, 14 de geometría, 112 combinaciones de paneles y 834 aserciones del grafo (incluidas 224 combinaciones de tamaño/paneles/leyenda). Sintaxis analizada de los 11 archivos Java. No se compiló contra NeoForge ni se ejecutó Minecraft en este entorno; validar los controles y apariencia in-game.
