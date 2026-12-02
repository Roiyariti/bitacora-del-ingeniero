# 0.4.8 — Taller cinético y construcción
Base: 0.4.7. Minecraft 1.21.1 / NeoForge / Create 6.0.10.

## Interfaz
- Tipografía propia de la Bitácora aplicada al taller, incluidos los campos editables.
- Barra de herramientas agrupada con símbolos, estados y ayudas; marcador de retorno, zona de mensajes separada.
- Selección explícita, giro de bloques colocados o pincel, capas, encuadre y zoom alrededor del cursor.

## Construcción y prueba cinética
- Clic en dos ejes: selecciona Cinta o el bloque de cinta en el catálogo; ejes horizontales paralelos, recorrido libre, hasta 20 bloques de separación. Tramos horizontales, verticales e inclinados a 45 grados.
- R/Girar alterna ejes X/Z/Y o direcciones válidas. Mayús+clic o modo Seleccionar permite editar bloques colocados.
- Deshacer la conexión de cinta de una vez; borrar un tramo validado elimina la cinta completa en 3D.
- Motor creativo como fuente, cálculo de conexiones de Create, signos de orientación del motor y corrección de transmisión del inversor de giro. Palancas y bloques de redstone adyacentes para embrague e inversor.
- Prueba (T): lingote virtual en cada cinta configurada, usando velocidad y sentido del método nativo de Create. Se reinicia al llegar al extremo. Es una prueba de transporte visual, no un motor de recetas ni una simulación de inventarios.

## Renderizado
- Convención de cámara equivalente al giro y reflexión de Ponder, con profundidad/picking y orden translúcido coherentes.
- Iluminación del nivel virtual explícita; modo de render de SchematicLevel para evitar tierra implícita debajo de la escena; fallback de modelo individual.
- Reloj de animación de Ponder restaurado después de renderizar: no altera su estado de manera permanente.

## Límites y validación
- La escena sigue aislada, no invoca ticks de maquinaria, no simula inventarios, recetas, fluidos dinámicos, brazos, contraptions ni toda la redstone real. El reloj y la prueba visual no sustituyen el motor de servidor. Las cajas de engranajes y dispositivos con reglas dependientes de su fuente aún requieren validación.
- El formato de los planos se conserva. No se modifican las clases de la Bitácora ni su integración EMI.
- Pruebas de Java puro y análisis sintáctico completados (TESTS-0.4.8.txt). No se dispone de compilación completa NeoForge ni ejecución gráfica en el juego en este entorno. Verificar renderizado con shaders/mods y conexión real antes de usar en diseños definitivos.
