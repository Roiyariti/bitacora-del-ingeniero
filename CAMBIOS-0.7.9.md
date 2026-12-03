# 0.7.9 — Foundation Final Polish (experimental)

Base: 0.7.8. Minecraft 1.21.1, NeoForge 21.1.209, Create 6.0.10, Java 21.

## Modelo y compatibilidad visual
- Capa independiente de jugador para ambos tipos de piel, instalada solo con Curios. Sustituye la inscripción anterior en el registro de renderizadores de Curios para el libro.
- Lee el cinturón real, ranuras activas, visibilidad y sustitución cosmética; evita renderizar dos libros. Mantiene el acceso con J y el protocolo 8. No hace falta modificar inventarios ni datos.
- Modelo temático montado en la zona frontal del costado, rotación del engranaje hacia fuera y separación adicional al llevar armadura. Usa el modelo cerrado propio como respaldo si falta el específico del cinturón. Respeta la invisibilidad. Diagnóstico de fallo de la capa en latest.log.

## Rendimiento y consolidación
- Rutas del gráfico almacenadas en coordenadas locales: el desplazamiento no invalida las rutas. Cálculo escalonado de nuevas rutas (máximo 8 por fotograma, presupuesto orientativo de 4 ms antes de iniciar búsquedas adicionales); se muestran puertos provisionales si una ruta aún no está disponible. No se cambia la semántica de las dependencias.
- Taller con revisión monotónica de diseño, invalidada al editar bloques, RPM, enlaces, deshacer, rehacer y cargar. Omite comparaciones completas en sincronizaciones repetidas sin cambios. Reutiliza capas visibles, evita transformaciones de modelos en pasadas innecesarias y ordena solo los bloques con capa translúcida.
- EMI: verifica resultado y categoría de referencias directas; reutiliza métodos de consulta y limpia el catálogo al salir del mundo. Se mantienen vistas alternativas y protección contra recetas ambiguas.
- Búsquedas tokenizadas una vez por consulta; biblioteca con filas coherentes, desplazamiento proporcional y recorte de lista.
- Se conservan identificadores, formato NBT, protocolo, modelos, traducciones, icono, núcleo de fabricación y funciones anteriores.

## Estado y límites
- Pruebas de lógica, geometría analítica del cinturón, recursos y dobles de prueba superadas. No se ha verificado la composición real de la capa con las animaciones de Minecraft, Curios, Punchy, armaduras o shaders. Los límites geométricos se comprueban contra el volumen de referencia del torso, no contra todos los modelos de armadura. No se han medido FPS ni RAM reales del juego.
- No se ha compilado NeoForge: Gradle ausente y error DNS al consultar services.gradle.org. No se certifica ausencia de errores de compilación ni compatibilidad universal. El proyecto sigue experimental. Pendientes persistencia completa de inventarios virtuales, simulación industrial y verificación de las recetas especiales en el modpack.
