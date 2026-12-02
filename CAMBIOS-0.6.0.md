# 0.6.0 — International Edition (base 0.5.9)

- Localización mediante Language de Minecraft y recursos assets/engineeringlogbook/lang. Español, inglés y portugués brasileño; variantes regionales comparten la traducción principal (pt_pt reutiliza pt_br). Inglés de respaldo para otros idiomas.
- Traducciones de Bitácora, taller, guías, atajos, recetas, mensajes, diagnósticos y ajustes cinéticos. Los nombres de ítems, bloques y fluidos proceden de sus propios mods. Los nombres personalizados de planos se conservan. No es traducción automática de cualquier idioma.
- Los botones conservan la clave de acción original por separado; la etiqueta localizada no cambia la lógica. El protocolo y los registros de 0.5.9 permanecen intactos. Los mensajes antiguos del servidor se traducen en el cliente cuando coinciden con el catálogo.
- Fuente uniforme de Minecraft en campos, títulos, controles y paneles del mod; se retira el bitmap personalizado y se conserva un alias paper para compatibilidad. No se modifica la fuente global. Los paquetes que sustituyan minecraft:uniform también pueden cambiar la apariencia.
- Las traducciones pueden ampliarse con paquetes de recursos. tools/localization-source.json contiene las claves y textos de referencia. Para agregar un idioma, copiar en_us.json, mantener las claves y traducir los valores. Los valores que contienen espacios iniciales/finales forman parte de cadenas compuestas: conservarlos.
- Algunos identificadores técnicos, propiedades de bloques, textos de mods externos y mensajes de excepciones no se traducen. Reabrir la interfaz tras cambiar el idioma; los borradores y nombres existentes no se renombran. pt_pt no es una traducción regional independiente.
- No incluye todavía la renovación del planificador prevista para Intelligent Engineering. Sin dependencias adicionales.
- Pruebas de lógica, sintaxis y recursos realizadas; compilación completa y validación gráfica pendientes.
