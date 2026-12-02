# 0.5.2 — Engineering Core

## Almacenamiento y proyectos

- Lectura de planos independiente por registro. Los registros ilegibles no impiden leer los posteriores y se preservan al guardar. No se inventa una recuperación del contenido ilegible.
- Ctrl+Mayús+B en la Bitácora: copia SNBT local de los datos del libro. No es una restauración automática ni un respaldo completo del mundo.
- Borradores locales automáticos del taller cada 100 ticks del cliente y al salir. Escritura temporal, reemplazo atómico cuando el sistema de archivos lo admite, copia anterior `.bak` y conservación de archivos dañados `.corrupt-*`.
- UUID de proyecto y vinculación local con el taller. Guarda el plano del libro para conservar el identificador. No sincroniza borradores entre equipos/jugadores.
- Guardado de cámara, RPM individuales y enlaces del taller. Exportación NBT del valor de velocidad del motor creativo. No se serializan aún todos los parámetros de las entidades de bloque de Create.
- Límite normal: 4096 bloques. Prueba opcional con argumento JVM `-Dengineeringlogbook.workshopLimit=8192` (espacio 32³, 4096–8192 bloques). Un diseño que exceda 4096 necesita el argumento también al reabrirlo. No se amplía el límite de 20 registros físicos ni el máximo de 8192 caracteres por registro, para evitar inflar los ítems y paquetes de red.

## Taller

- Actualización incremental de bloques vecinos y entidades virtuales no afectadas; reconstrucción completa de respaldo cuando es necesario. El grafo cinético aún se recalcula y la escena se dibuja por cuadro.
- Fase angular acumulada por componente, independiente de la velocidad instantánea, conectada al renderizador cinético estándar de Create mediante mixin opcional. Renderizadores especiales pueden necesitar adaptadores.
- Motores creativos con RPM independientes y signo; 0 detiene la fuente. Selecciona un motor y pulsa O o RPM para cambiarlo. Sin selección de motor se cambia el valor inicial de futuras fuentes. P pausa/reanuda.
- Inspector de red con RPM, fuentes, conexiones y estimación de estrés/capacidad basada en los registros de Create. Es diagnóstico, no simulación completa de sobrecarga; no calcula todavía todas las fuentes de energía ni fuerza una parada por estrés.
- Diagnóstico y Ctrl+D para copiar el informe: conteo de redes, entidades, cintas, conflictos, actualizaciones, tiempo de sincronización y errores gráficos.
- Ctrl+clic para selección múltiple; Supr elimina el grupo como una operación de geometría deshacible; Esc limpia la selección. No incluye todavía copiar, mover ni rotar grupos, ni historial completo de configuraciones de motores.
- Proyecto: lista de máquinas requeridas y número colocado. No certifica que la fábrica opere ni que alcance la producción.
- Acceso desde el inventario de supervivencia si existe una Bitácora en inventario o mano secundaria. Selección del libro por ranura; se mantiene el acceso mediante el objeto y atril.

## Planificación

- Crédito conservador de coproductos garantizados contra demandas externas, sin introducir recursos ficticios de recetas circulares. El diagrama conserva las cantidades brutas y la lista de materiales refleja el saldo neto; no es un optimizador global.
- Resultados probabilísticos y operaciones esperadas como información diagnóstica, no promesa de producción ni planificación general de recetas con salidas exclusivamente aleatorias.
- Importación acotada de recetas sintéticas simples de crafting/stonecutting de EMI (hasta 2048), excluyendo casos con probabilidades, catalizadores, remanentes o componentes especiales. No incorpora todas las categorías sintéticas.
- Tiempos todavía estimados. Se conserva la reflexión en integraciones opcionales. No se incluyen JAR de terceros.

## Pruebas

Consultar TESTS-0.5.2.txt. Pasaron las suites existentes de Java puro y 44 comprobaciones nuevas de Engineering Core; se repitió el modelo de taller con el límite experimental. Los 55 archivos Java pasaron el análisis sintáctico, no la comprobación de tipos contra Minecraft. Se validaron cinco modelos JSON. No se compiló NeoForge por falta de Gradle y resolución DNS; no se ejecutó Minecraft.

Pruebas de aceptación en una copia del mundo:
1. Abrir planos anteriores, guardar y reabrir; verificar que los proyectos se conservan y que la copia SNBT se crea.
2. Guardar un plano, abrir su taller, modificarlo, salir y volver a entrar; verificar recuperación, cámara y vínculos.
3. Construir dos redes independientes a distintas RPM, luego conectar tres cintas compatibles a una fuente; pausar, reanudar, cambiar velocidad, invertir y comprobar inspector.
4. Mantener un diseño animado abierto 10–15 minutos y editar un bloque lejano; comprobar que no se congelan las piezas y que los contadores incrementales avanzan.
5. Seleccionar múltiples bloques, borrar y deshacer; revisar el NBT exportado con Create.
6. Abrir una receta expandida de EMI y un proyecto con coproductos; comprobar cantidades y presentación.
7. Abrir desde inventario y atril; guardar sin cambiar de libro durante la operación. En multijugador, verificar ambos extremos actualizados.
8. Comparar estrés estimado con gafas de ingeniero en una instalación de referencia. Probar shaders, Punchy y TooManyRecipeViewers sin cambiar la configuración habitual.
