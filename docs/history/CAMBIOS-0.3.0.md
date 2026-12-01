# 0.3.0 — Fase 1 visual y sincronización
- Base 0.2.1, mismo mod ID, mismos objetos y estructura JSON de guardados.
- Tres modos de tarjetas (Vista): simple, detallada, ingeniería. Técnica selecciona ingeniería. Equipo de estación mediante modelos de ítem del juego, sin simular movimientos reales. Ramas plegables sin alterar el cálculo, cantidades de conexiones por proyecto, colores por ítems/fluidos, coproductos deterministas informativos, ocupación y etapa más ocupada (no simulación de cuellos de botella).
- Compartir crea una hoja del borrador actual, sin necesidad de guardar antes, gastando papel real. Añadir hojas importa al libro. Copiar guía exporta texto al portapapeles local sin petición de red ni papel. Actualizar solicita una instantánea del libro. Las mutaciones físicas siguen verificando el servidor, con respuesta explícita incluso si se rechazan; no hay reintento automático de mutaciones. Un servidor remoto necesita la misma versión del mod (protocolo 3).
- Se conservan las limitaciones de los adaptadores de recetas: se omiten recetas secuenciadas y otras cuyo consumo no está modelado; se omiten resultados probabilísticos. Coproductos no se descuentan de la demanda; tiempos/estrés son estimaciones. Los modelos se dibujan en tarjetas, no escenas Ponder animadas ni hologramas.
- 25 pruebas del motor y 5 del mapeo de equipos ejecutadas con JDK 21. No se ha compilado NeoForge ni probado el protocolo o render dentro de Minecraft en este entorno.

## Pruebas dentro del juego
1. Sustituir 0.2.1 por 0.3.0, no conservar ambas. Usar una copia de un mundo de prueba. Abrir un libro con un plano previo.
2. Crear un plano de aleación de andesita, elegir mezcla, cambiar de Vista. Ver iconos, ingredientes, zoom, ramas, barra de ocupación. Revisar fluidos con una receta admitida de surtidor o mezclador.
3. Cargar papel sin papel: debe aparecer un error inmediato en la barra de estado; añadir papel al inventario y volver a cargarlo. Comprobar contador e inventario.
4. Compartir un borrador: debe descontarse una unidad de papel y entregarse una hoja; abrir hoja, copiar guía, importar al libro. Guardar y reiniciar para verificar persistencia.
5. Probar guardar, anterior, siguiente, expandir/vista y copiar guía. No debe ser necesario cerrar la pantalla. Si no hay respuesta, usar Actualizar y verificar inventario antes de repetir; no se reenvía una mutación por sí sola.
