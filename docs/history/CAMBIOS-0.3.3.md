# Bitácora 0.3.3

- Conserva el tema de libro de 0.3.2. No cambia el motor Planner, el protocolo BookNetwork, BookData, las recetas ni las texturas de objetos.
- Fluidos: el icono usa la cubeta registrada por el fluido; agua y lava usan sus propias cubetas. Si no tiene cubeta se muestra una cubeta vacía con una marca, no un fluido equivocado. Los cálculos siguen en mB, sin añadir cubetas a la lista de ingredientes.
- Iconos interactivos en el árbol, equipo, ingredientes, resultados y lista de materiales. En el índice de productos, planos y hojas, Ctrl+clic abre EMI; clic normal mantiene la selección/importación. En los iconos del diagrama o detalles, clic o Ctrl+clic abre recetas. Las tarjetas se siguen seleccionando y arrastrando por el resto de su superficie.
- Tooltips con información normal del objeto, contexto y cantidades, sin inventar descripciones que no proporciona Minecraft. Los fluidos incluyen su nombre real y mB. EMI es opcional; se intenta abrir el fluido directamente mediante la API disponible, con su cubeta como respaldo. Si falta EMI se indica en el libro.
- Tres pestañas independientes: Índice, Detalle y Útiles. Plegarlas amplía el lienzo y mantiene el centro de la vista, el zoom, la selección y el borrador. No se requiere operación de servidor. Los controles principales de cálculo, nombre y guardado permanecen accesibles. También funciona en el visor de hojas.
- Información lateral agrupada en diseño, equipo, capacidad y consumo, velocidad y ajustes, método, entradas, coproductos, resumen, materiales y diagnóstico. Se añade barra de ocupación y ajuste de líneas largas. Se conservan los valores y acciones previos.

## Comprobaciones
- 25 pruebas de Planner, 5 de asignación de maquinaria, 14 de geometría base, 112 combinaciones de plegado: 156 comprobaciones superadas con JDK 21.
- Análisis sintáctico Java 21 de 10 fuentes (sin resolver las dependencias de NeoForge).
- No se ha compilado el mod completo ni arrancado Minecraft en este entorno. La integración con EMI, los iconos de cubetas de mods y el renderizado requieren prueba en el juego.

## Controles de prueba
1. Abre un plano con lava y agua, verifica sus iconos y cantidades.
2. Pasa el cursor por ingredientes, máquinas y resultados. Clic en un icono del árbol; comprueba EMI y el retorno. Ctrl+clic en el índice; clic normal conserva selección.
3. Alterna las tres pestañas, también simultáneamente; comprueba que el nombre, los números, el zoom y las posiciones se conserven. Añadir hojas reabre el índice si estaba plegado.
4. Comprueba guardar/cargar papel/compartir/importar y el visor de hojas como en 0.3.1.
