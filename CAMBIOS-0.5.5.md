# 0.5.5 — Revestimiento, sincronización y guía rápida

Base acumulativa: 0.5.4 Engineering Foundation II. Minecraft 1.21.1 / NeoForge / Create 6.0.10.

## Revestimiento
- Selecciona la carcasa de andesita o latón en el catálogo. En modo Colocar, apunta a un eje o engranaje pequeño/grande existente. El indicador verde «Revestir» y el modelo previsto muestran la transformación en la misma celda. Confirma con clic izquierdo.
- U o el botón Carcasa alternan entre revestimiento asistido y caja libre. En planta, clic sobre una pieza compatible la reviste si el modo está activo. En 3D, caja libre coloca en el espacio adyacente. Clic en espacio vacío siempre coloca una caja normal.
- Se usan seis estados de bloque registrados por Create. Se conserva el eje de rotación y se abren los puertos top_shaft/bottom_shaft si el vecino tiene un puerto compatible, como hace Create al revestir. Los laterales conservan la transmisión de engranajes. Si se necesita un nuevo puerto axial después de revestir, selecciónalo y cambia top_shaft/bottom_shaft en el inspector.
- El revestimiento conserva una sola celda, es reversible mediante Ctrl+Z/Y, se guarda en el NBT habitual y el listado de materiales incluye tanto la carcasa como el mecanismo.

## Fase angular
- Los componentes coaxiales conectados mediante puertos reales y relación 1:1 se sincronizan con el integrante más antiguo al cambiar el diseño. Un eje recién conectado deja de empezar con una fase independiente de sus vecinos. Se conserva la fase al revestir una pieza sin cambiar su eje. Pausar, invertir y cambiar RPM mantienen el acumulador angular.
- No se fuerzan fases iguales entre ejes sin conexión ni engranajes en ejes distintos; se mantienen los offsets nativos de Create. Si se unen dos grupos que ya tenían fases distintas, se reajusta el grupo más nuevo. Los renderizadores especializados que no usan getAngleForBe pueden requerir adaptadores.

## Guía rápida
- Botón Atajos en la cabecera o F1; cuatro secciones, teclas y acciones, navegación con rueda/flechas/RePág/AvPág, F1/Esc o clic fuera para cerrar. Mientras está abierta bloquea la edición del diseño. Estilo de papel y latón existente.

## Validación y límites
- Suites Java puro ejecutadas con JDK 21; 656 nuevas comprobaciones. Incluyen 6 conversiones, historial, materiales, sincronización con nuevos ejes, pausa, inversión y redes independientes. Se verificaron seis blockstates del JAR Create 6.0.10 y los cinco modelos propios. Análisis sintáctico de 65 archivos Java. No equivale a compilación NeoForge.
- Gradle no está disponible en el entorno; la compilación completa y pruebas visuales/funcionales en Minecraft siguen pendientes. La compatibilidad con revestimientos de expansiones no se generaliza. Validar exportación mediante el cañón de esquemas y renderizado de las variantes con el resource pack activo.
- No cambia el formato del libro, protocolo de datos ni ID del mod. Conserva la Bitácora, EMI, modelos, atril, guardado y fuentes virtuales anteriores. Realiza copia de seguridad de los planos antes de instalar una versión experimental.
