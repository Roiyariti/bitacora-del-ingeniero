# 0.5.8 — Asistente de montaje de molinos

Actualización acumulativa sobre 0.5.7.

## Objetivos
- Hacer mucho más intuitiva la construcción de molinos en el taller.
- Evitar que `Ctrl+E` copie visualmente el bloque al preparar una interacción.
- Guiar la colocación de velas desde el bearing y el bloque de unión.
- Mantener un acceso directo claro a la guía de atajos.

## Cambios principales
- Las velas ahora usan colocación inteligente también cuando el cursor apunta al `windmill bearing` o al bloque de unión del molino.
- El primer conjunto de velas puede sugerirse alrededor del bloque de unión incluso antes de que exista un rotor válido.
- `Ctrl+E` y `Mayús+clic` sobre una parte del molino priorizan la interacción del bearing, sin convertir ese bloque en el pincel activo.
- Si el molino no está listo para arrancar, el mensaje muestra una guía resumida de montaje: bearing → bloque de unión → velas → Ctrl+E.
- El panel derecho muestra una pista contextual cuando el pincel activo es una pieza de molino.
- Los avisos del botón `Activar` ahora mencionan explícitamente los molinos.

## Limitaciones
- Sigue siendo un ensamblado planar del rotor, no un sistema libre 3D.
- La validación visual sigue dependiendo de pruebas dentro del juego.
