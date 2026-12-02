# 0.5.3 — Engineering Foundation: energía y construcción

Actualización acumulativa sobre 0.5.2. Conserva el planificador, EMI, atril, modelos, biblioteca, autosave y acceso desde inventario.

## Energía virtual
- Rueda hidráulica pequeña: 8 RPM; grande: 4 RPM, por defecto activas sin agua. Valores comprobados con javap en Create 6.0.10 (WaterWheelBlockEntity.getGeneratedSpeed y LargeWaterWheelBlockEntity.getSize).
- Se alimenta el grafo cinético existente, se configura flowScore virtual y se aplican RPM a las entidades del taller. No se ejecutan ticks de servidor, ni se crean fuentes en el mundo real.
- Manivela de Create: 32 RPM; se consulta getRotationSpeed en variantes derivadas de HandCrankBlock. Las variantes de expansiones que no hereden dicha clase requieren adaptador. Se actualizan inUse, backwards e independentAngle en la escena aislada.
- E, botón Activar o Mayús+clic: conmutar palanca o fuente. O: invertir rueda/manivela, cambiar RPM del motor creativo. P: marcha/pausa general. Las fuentes manuales nuevas se crean apagadas. Configuraciones locales persistentes; no se exporta flujo virtual ni activación manual a supervivencia.
- Estrés por red calculado con BlockStressValues, suma de capacidad y consumo según RPM. La red sobrecargada se detiene; otras redes continúan. I alterna estrés aplicado/informativo. Se respeta disableStress y maxRotationSpeed cuando se puede leer la configuración de Create. Si falta capacidad, se declara desconocida y no se fuerza parada por ese dato. Las reglas de conflictos RPM anteriores siguen vigentes.

## Construcción y gráficos
- Reserva 3x3 para rueda grande, previsualización del espacio y selección del cuerpo de la rueda en modo selección. El diseño conserva solo el bloque central; no se generan automáticamente los bloques estructurales nativos en el NBT exportado. No se borran diseños antiguos que tengan solapamientos.
- Estado extension de ruedas grandes adyacentes, respaldo de conexión axial si los puertos nativos coinciden, reintentos acotados de sincronización y datos gráficos.
- El agua no se simula y se marca con contorno azul cuando carece de modelo; no se clasifica como error de entidad. No es renderizado volumétrico de fluidos. La iluminación oscura de algunos modelos puede persistir; L alterna iluminación y V la ruta gráfica.
- Campos editables del taller usan la fuente de Minecraft como alternativa a la fuente bitmap personalizada; la fuente del resource pack puede influir en el resultado.
- Ctrl+clic para selección múltiple. R gira el grupo 90 grados horizontalmente; Ctrl+J duplica a un lado libre en X. Se validan límites, colisiones de celdas y ruedas; se conservan enlaces internos de transportadores y se rechaza girar un enlace externo o modificar una cinta incompleta. Ctrl+Z deshace la geometría; los ajustes individuales de fuentes no tienen historial de transformaciones completo. Algunos bloques de expansiones no implementan rotación nativa correcta.

## Verificación y alcance
- Pruebas de Java 21 sin Minecraft: suites heredadas y 69 comprobaciones nuevas PowerStageTest; validación de modelos JSON y sintaxis Java.
- No se ha compilado contra NeoForge ni ejecutado Minecraft en este entorno: verificar especialmente la rueda, el render de manivelas y el estrés con la configuración del modpack. El puente usa reflexión aislada y depende de las clases de Create instaladas.
- Primer bloque grande de la etapa 1: energía hidráulica virtual, estrés, fuentes manuales, herramientas de grupos y mejoras incrementales. Aún pendientes molinos y motores de vapor/expansiones, simulación hidráulica real, simetría, herramientas de medición completas, compatibilidad universal y validación en juego. No es una 0.5.9 estabilizada.

## Pruebas en juego sugeridas
1. Rueda grande a Y=2, eje horizontal, sin agua, conectar eje y engranaje; comprobar 4 RPM. Añadir varias ruedas coaxiales con mismo sentido.
2. Rueda pequeña sin agua: 8 RPM. Seleccionar y usar O para invertir y E para detener/activar.
3. Colocar manivela con eje, Mayús+clic; comprobar animación y RPM. E detiene, O invierte. Probar las ruedas de manivela de expansiones y anotar IDs si no se reconocen.
4. Provocar sobrecarga en red A, con red B independiente; consultar inspector, usar I para comparar modo informativo.
5. Guardar, salir y reabrir borrador con fuentes y conexiones. Probar Ctrl+clic, R y Ctrl+J. Confirmar EMI, atril y tres cintas conectadas.
6. Si se reproduce un error, Ctrl+D copia diagnóstico; enviar latest.log y captura. Mantener una copia de seguridad de la instancia.
