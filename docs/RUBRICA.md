# Cobertura de Evaluación Parcial 2 · DSY1105

Revisión de la versión 1.1.0 contra los siete indicadores del encargo. Este documento distingue implementación, verificación automatizada y requisitos académicos pendientes; no promete una calificación.

| Indicador | Peso | Implementación / evidencia | Estado y comprobación |
|---|---:|---|---|
| IE 2.1.1: estructura visual y navegación | 15% | Inicio, Guía, Consultas, Ajustes, jerarquía de títulos, lectura limitada a 840 dp, desplazamiento y botón Atrás del sistema | Implementado. Integración automatizada de navegación; revisión visual en teléfono/tableta y TalkBack pendiente |
| IE 2.1.2: formularios, iconos y errores por campo | 15% | `ValidatedField`, iconos de edición, éxito y advertencia; campos nombre, notas, fecha, formato, criterios, retroalimentación, URL y búsqueda | Implementado. Pruebas de límites, errores visibles, recuperación al corregir y guardado válido |
| IE 2.2.1: validación desacoplada y estado | 10% | `FormValidator` puro, `TutorViewModel`, `TutorUiState`, `StateFlow` observado con ciclo de vida | Implementado. La Activity no determina reglas de validación; borradores y errores sobreviven recreación |
| IE 2.2.2: animaciones funcionales | 10% | Entrada de pantallas, avance de barras, movimiento breve del campo inválido e indicador de actualización | Implementado. Respeta la desactivación de animaciones de Android; fluidez en hardware pendiente |
| IE 2.3.1: modularidad y persistencia | 15% | Paquetes `domain`, `data`, `di`, `ui`, `nativo`; contrato `TutorStore`; SharedPreferences y documento vinculado por URI | Implementado. Integración de repositorio y persistencia comprobada; conserva las claves de la versión 1.0 |
| IE 2.3.2: colaboración y control de versiones | 20% | Repositorio público, commits técnicos, [tablero Trello](https://trello.com/b/wgburVCk/esucar) y [planificación](PLANIFICACION.md) | Integrantes confirmados; falta asignar responsables y evidenciar aportes reales de los tres. La asistencia automatizada no prueba participación grupal |
| IE 2.4.1: dos o más recursos nativos | 15% | Selector de documentos (SAF), notificaciones locales y calendario del sistema | Tres integraciones. Pruebas de permisos/notificación e intents en Android simulado; interacción real con proveedor de archivos, calendario y alarmas pendiente |

## Formularios y reglas

| Campo | Regla | Respuesta ante error |
|---|---|---|
| Nombre | 2–60 caracteres, al menos una letra | Error junto al campo, icono, no reemplaza el nombre guardado |
| Notas | Opcional, máximo 2000 caracteres | Conserva borrador inválido, mantiene último valor persistido válido |
| Retroalimentación | Máximo 2000; al solicitar correcciones, al menos 10 | Bloquea devolución y explica la corrección necesaria |
| Fecha | Formato AAAA-MM-DD y fecha existente | No guarda fechas inexistentes; ofrece selector de fecha |
| Formato de entrega | 10–2000 caracteres | Impide guardar una pauta incompleta |
| Rúbrica | 1–12 líneas; cada criterio 5–200 caracteres | Valida todos los criterios, no solo el primero |
| URL | Opcional; HTTPS, host, sin credenciales ni fragmentos; máximo 2048 | Rechaza URL inválida y conserva la fuente anterior |
| Búsqueda | Máximo 120 caracteres | Muestra explicación sin ejecutar búsqueda inválida |

Las reglas viven en dominio; `ValidatedField` solamente muestra resultados. Enviar requiere completar la lista; aprobar corresponde al docente demo; los hitos enviados/aprobados no se editan como estudiante.

## Pendientes que no puede sustituir el código

- Integrantes confirmados: Ignacio Moya, Bryan Burgos y Felipe Rios. Número de equipo no informado.
- Asignar miembros a las tarjetas y registrar contribuciones reales, revisiones y acuerdos. No se inventaron responsables ni actividad pasada.
- Validar con el docente el contenido metodológico, los formatos y las fechas de ejemplo.
- Probar en teléfono o emulador habilitado: permisos, proveedor de documentos, calendario, alarmas, fuente grande y TalkBack.
- Comprobar acceso del docente y de los miembros al repositorio/tablero.
- Realizar la entrega grupal en AVA y activar el enlace individual; no se enviaron entregas académicas ni se activaron enlaces desde este proyecto.

El usuario indicó que el profesor no fijó fecha. El equipo debe confirmar y respetar el plazo final antes de entregar; esta versión no constituye una congelación académica automática del repositorio.

## Actualización visual 1.3.0

Se incorporó Material 3 con componentes reales de Google y la identidad visual de referencia. Consulta [DISENO_MATERIAL3.md](DISENO_MATERIAL3.md) para los siete puntos y los recursos institucionales utilizados.

## Evaluación Parcial 3 · versión 1.4.0 (defensa individual, 32 %)

La EP3 evalúa la defensa individual del mismo encargo. Este cuadro indica qué parte de la app sirve de evidencia para cada indicador. El orden recomendado de la presentación está en [DEFENSA.md](DEFENSA.md).

| Indicador | Peso | Evidencia en la app | Verificación |
|---|---:|---|---|
| IE 2.1.1: lógica de validación y cambios en vivo | 20 % | `ReferenciaValidator` (autores APA, año 1800–actual o «s.f.», URL https/DOI, fuente según tipo), `FormValidator`, `AuthValidator`; errores e íconos por campo con `ValidatedField` | `ReferenciaValidatorTest`, `FormValidatorTest`, integración del formulario de referencias |
| IE 2.1.2: diseño visual y navegación | 7 % | Barra inferior de 5 pestañas, sub-páginas (Programa, Calendario, Referencias) con regreso a la pestaña padre, tarjetas M3, píldoras de estado y chips de filtro | Navegación cubierta en `TutorViewModelTest` y pruebas de integración; 14 capturas en `MaterialVisualTest` |
| IE 2.2.1: estructura modular, nuevo componente | 22 % | Capas `domain`/`data`/`ui`/`nativo`; módulos nuevos `domain/apa`, `ui/referencias`, `nativo/Fotos`, `PhotoControls` agregados sin acoplar la UI al almacenamiento | Compilación y lint sin errores |
| IE 2.2.2: estructuras de control y estado | 7 % | `TutorViewModel` y `ReferenciasViewModel` exponen `StateFlow`; `Rules.canChange`, `countdown`, `defaultDate` | `RulesTest`, `TutorViewModelTest` |
| IE 2.3.1: almacenamiento local en vivo | 18 % | SQLite con `SQLiteOpenHelper` (`ReferenciasDb`) y repositorio con insertar, listar, actualizar y eliminar; base por cuenta | `ReferenciasIntegrationTest` (CRUD real en Robolectric) |
| IE 2.3.2: arquitectura y herramientas colaborativas | 7 % | MVVM con inyección manual (`AppContainer`), contratos `TutorStore` y `ReferenciaStore`; GitHub y Trello | La participación de cada integrante debe evidenciarse con sus propios commits y tarjetas |
| IE 2.4.1: permisos y flujo de recursos nativos | 7 % | Permiso `CAMERA` en ejecución con explicación y salida a Ajustes; galería sin permisos (`PickVisualMedia`); `FileProvider`; notificaciones con `POST_NOTIFICATIONS` | `FotosTest` comprueba la solicitud del permiso y la configuración del FileProvider |
| IE 2.4.2: resultado del recurso en la interfaz | 12 % | Foto de perfil circular y evidencia por entrega con bordes redondeados; reducción a 1280 px y rotación EXIF | `FotosTest` comprueba el tamaño final y la carpeta por cuenta |

**Pendiente en hardware:** captura real con la cámara, selector de fotos, calendario y alarmas en un teléfono o emulador con Google Play. Las pruebas automatizadas usan Android simulado.
