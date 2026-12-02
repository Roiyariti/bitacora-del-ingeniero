# 0.6.4 — Publicación e integración EMI

Base acumulativa: 0.6.3. Identificador interno y dependencias conservados.

- Se recuperan la descripción de la publicación 0.6.0 (actualizada), el icono oficial proporcionado por el autor (512×512), la licencia de la publicación y los avisos MIT anteriores. Enlaces a repositorio e incidencias en metadata. No se revocan permisos anteriores.
- Resolución de EMI por categoría real e identidad de receta: ID público, receta subyacente, originalId y convención de identificadores de puentes. Se consultan también las recetas de la categoría, no solo el índice de salidas. Se evita confundir fresado y trituración. Para recetas deterministas simples se permite una coincidencia semántica única y conservadora (categoría, entradas, cantidades y salida); nunca se elige por producto solamente.
- Las vistas fallidas se reintentan tras cinco segundos; la caché se limpia al detectar recarga. Si no hay widget disponible, se dibuja un diagrama local identificado como tal, con las entradas, equipo y salida conocidos. No es la animación de EMI y resume las recetas largas.
- El explorador alternativo se recupera al regresar de EMI; las vistas externas no se amplían más de 2.5 veces para preservar legibilidad.
- No se agregan dependencias ni se modifica el formato de guardado.

## Límites
No se ha ejecutado Minecraft ni compilado NeoForge completo en el entorno (Gradle ausente). La prueba de correspondencia usa datos simulados a partir de las API inspeccionadas. No garantiza que todos los proveedores publiquen widgets válidos, ni amplía el catálogo de planificación a todas las recetas especiales. Es necesario verificar el fresado de adoquín, otras categorías, recarga de recursos y retorno de EMI dentro del juego. La vista local no simula recetas ni inventa animaciones.
