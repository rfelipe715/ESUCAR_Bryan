# Guía para la defensa individual · Evaluación Parcial 3

Recorrido sugerido para los nueve pasos obligatorios de la pauta (15 minutos). Cada paso indica qué mostrar en la app y qué archivo abrir. Las rutas son relativas a `app/src/main/java/cl/esucar/tutor/`.

| Paso | IE | Qué mostrar en la app | Dónde está en el código |
|---|---|---|---|
| 1. Entorno | — | Ejecutar en emulador: crear cuenta, ingresar | `app/build.gradle.kts` (minSdk 26, compileSdk 37, versión 1.4.0), `local.properties` con la ruta del SDK |
| 2. Arquitectura | 2.3.2 | — | `di/AppContainer.kt` (inyección manual), `domain/` (sin Android), `data/`, `ui/` |
| 3. Diseño visual | 2.1.2 | Barra inferior de 5 pestañas, sub-páginas que mantienen la pestaña padre, tarjetas, píldoras de estado | `ui/navegacion/ScreenNavigation.kt`, `ui/components/ViewComponents.kt`, `ui/theme/TutorTheme.kt` |
| 4. Formularios | 2.1.1 | Guía → Abrir mis referencias → Nueva referencia → Guardar vacío: error e ícono por campo; corregir: ícono de check | `domain/validacion/ReferenciaValidator.kt`, `ui/components/ValidatedField.kt`, `ui/referencias/ReferenciasScreen.kt` |
| 5. Estado | 2.2.2 | Cambiar tipo de fuente: cambian las etiquetas y se revalidan los campos; la vista previa APA aparece cuando todo es válido | `ui/referencias/ReferenciasViewModel.kt` (`StateFlow<ReferenciasState>`), `ui/navegacion/TutorViewModel.kt` |
| 6. Animaciones | 2.2.2 | Entrada de pantallas, barra de progreso, sacudida del campo con error, tarjetas de preguntas que se expanden | `ui/components/UiAnimations.kt`, `faqCard` en `ViewComponents.kt` (TransitionManager) |
| 7. Persistencia | 2.3.1 | Guardar una referencia, cerrar la app y volver a abrirla; editarla y eliminarla | `data/local/ReferenciasDb.kt` (SQLiteOpenHelper), `data/repository/ReferenciaRepository.kt` (insertar, listar, actualizar, eliminar) |
| 8. Recursos nativos | 2.4.1 · 2.4.2 | Perfil → Tomar foto: permiso de cámara en ejecución; la foto aparece recortada en círculo. Entrega → 04 Evidencia: miniatura con bordes redondeados | `ui/components/PhotoControls.kt`, `nativo/Fotos.kt`, `AndroidManifest.xml` (FileProvider), `res/xml/file_paths.xml` |
| 9. Modificación en vivo | 2.1.1 · 2.2.1 | Ver ejemplos abajo | — |

## Explicaciones breves

**MVVM.** La vista (funciones `TutorScreenHost.xxx()`) solo dibuja y reenvía eventos. El ViewModel guarda borradores, errores y navegación en un `StateFlow` inmutable y decide qué se puede hacer. El repositorio implementa un contrato del dominio (`TutorStore`, `ReferenciaStore`): cambiar SQLite por otro almacenamiento no toca la UI. Las pruebas usan un `MemoryStore` en memoria.

**Persistencia.** Dos mecanismos según el tipo de dato:
- SharedPreferences (`Repository`) para avance, perfil y ajustes: un archivo por cuenta.
- SQLite (`ReferenciaRepository`) para «Mis referencias», que es una tabla con filas que se insertan, actualizan y eliminan. Cada cuenta tiene su propia base. Se usan parámetros `?` y `ContentValues`, nunca SQL concatenado.

**Cámara y galería.**
- Cámara: se pide `CAMERA` en tiempo de ejecución. Si se deniega, se explica el motivo; si se deniega permanentemente, se ofrece abrir Ajustes. La foto se guarda en un archivo temporal compartido por `FileProvider`, sin pedir acceso a almacenamiento.
- Galería: usa el selector de fotos del sistema (`PickVisualMedia`), que no requiere permisos.
- Antes de guardar, `Fotos.guardar` reduce la imagen a 1280 px como máximo, la endereza según EXIF y la copia a la carpeta de la cuenta.
- La interfaz carga una miniatura del tamaño en que se muestra y la presenta con `ShapeableImageView` (círculo en el perfil, 16 dp de radio en las evidencias).

**Otros recursos nativos.** Selector de documentos (Storage Access Framework), notificaciones con AlarmManager (permiso `POST_NOTIFICATIONS` en Android 13+) y calendario mediante un Intent que el usuario confirma.

## Ejemplos de modificación en vivo

- **Nueva validación:** en `ReferenciaValidator.campo`, exigir que el título no termine en punto. Agregar el caso en `ReferenciaValidatorTest` y mostrar el error en el formulario.
- **Nuevo campo:** agregar `PAGINAS("ref_paginas")` a `CampoRef`, validarlo como número y pasarlo a `detalle` en `Apa.referencia`.
- **Nueva columna en SQLite:** subir `ReferenciasDb.VERSION` a 2 y completar `onUpgrade` con `ALTER TABLE referencias ADD COLUMN ...`. Si no se hace, una app ya instalada falla con «no such column». En la demo también sirve desinstalar la app, pero hay que explicar por qué.
- **Nuevo componente:** una función `pill(...)` o `card(...)` reutilizable en `ui/components`, o un contador de referencias por tipo calculado en el ViewModel.
- **Nueva función de almacenamiento:** `ReferenciaRepository.buscar(texto)` con `WHERE titulo LIKE ?`, agregada antes al contrato `ReferenciaStore`.
- **Lógica:** cambiar el umbral de `Rules.countdown` para avisar «Vence pronto» a 3 días.

> La pauta menciona «Screens y Composables». Esta app usa Android Views construidas en Kotlin, sin Compose. Las funciones de pantalla cumplen el rol de los Screens y los constructores de `ui/components` el de los componentes reutilizables. Conviene explicarlo así en la defensa.
