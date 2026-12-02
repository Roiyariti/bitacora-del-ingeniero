# 0.4.9 — Enlace inteligente y montaje cinético

Base: 0.4.8, con la interfaz de la Bitácora, EMI, atril, modelos y cintas preservados.

## Uso del taller
- Enlace inteligente activo de forma predeterminada. Seleccionar una pieza del catálogo y señalar una cara de un bloque ya colocado.
- El modelo orientado se muestra en la escena antes del clic; el contorno verde y la guía punteada identifican una conexión prevista. Azul: colocación libre. Rojo: destino inválido. La previsualización es un modelo normal con contorno, no una transparencia real.
- En la cara ancha de un engranaje, apuntar al centro para apilar axialmente y hacia un borde para buscar acoplamiento de dientes. Tab recorre las alternativas válidas y bloqueadas disponibles; clic izquierdo confirma la misma decisión usada por el renderizador.
- G o Enlace alterna entre colocación inteligente y manual. R gira el bloque seleccionado o el pincel; si gira el pincel, entra en modo manual. G vuelve a activar la orientación inteligente.
- Mayús + clic o clic central selecciona una pieza ya colocada. El inspector muestra RPM y enlaces detectados; líneas azules para conexiones sin giro, verdes para piezas con velocidad calculada.
- Conservar B para unir dos ejes paralelos en una cinta. P marcha/pausa, O RPM del motor creativo, T prueba visual de transporte.

## Arquitectura
- KineticPlacement: geometría pura de ejes y engranajes estándar, relaciones recíprocas, límites y validación básica de superposiciones.
- WorkshopPlacement: una decisión compartida entre previsualización y clic; consulta de IRRotate.hasShaftTowards y CogWheelBlock.isValidCogwheelPosition sobre Ponder, sin tocar el mundo real; las máquinas compatibles se orientan por sus puertos expuestos. No simula todas las reglas de colocación de las expansiones.
- WorkshopPreview: un segundo mundo Ponder aislado representa solamente el candidato, reconstruido al cambiar posición/estado; el mundo del diseño no se modifica por mover el cursor.
- WorkshopMechanics: vecindad basada en puertos, vecinos potenciales nativos y geometría básica exacta. Conserva las cintas validadas y expone enlaces incluso a 0 RPM. Para ejes/engranajes estándar las relaciones siguen la geometría de Create 6.0.10; para otros bloques se consulta su propagador nativo.
- WorkshopDesign: trazos en planta no sustituyen bloques existentes; historial anterior conservado.

## Alcance y validación
- Se inspeccionó el bytecode de Create 6.0.10 (IRotate, CogWheelBlock, RotationPropagator). La previsualización usa una adaptación de su geometría y puertos, no el PlacementHelper de jugador completo.
- TESTS-0.4.9.txt contiene resultados de Java puro, parseo sintáctico y modelos. No se ha compilado NeoForge ni iniciado Minecraft en este entorno. Verificar el renderizado de la previsualización y las conexiones con el modpack real.
- Fuente de RPM virtual: motor creativo. Los enlaces pueden existir a 0 RPM. No es todavía un servidor cinético completo; estrés, brazos, procesamiento, fuentes ambientales y comportamiento de expansiones requieren trabajo adicional.
