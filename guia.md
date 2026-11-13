# Guía de Kotlin a través del código de ESUCAR

Esta guía es para quienes construyeron **Tutor Virtual ESUCAR**. Ya conocen otros lenguajes (Java, Python, JavaScript, C#…). Lo que todavía no dominan es Kotlin. La guía no es un curso general: cada concepto se explica con **código real del proyecto**, indicando archivo y función para que puedan abrirlo al lado.

> **Contenido provisional.** Las etapas, plazos y FAQ de `Catalog.kt` todavía no son la versión final de los cursos. Esta guía explica **el código**, no el contenido académico. Cuando cambien los textos, la guía sigue siendo válida.

**Cómo leerla**

- Las secciones 2 a 9 cubren el lenguaje. Lean primero lo que les parezca nuevo.
- La **sección 10 (corrutinas y Flow)** es la más importante y la más difícil. Léanla con calma y con `LoginViewModel.kt` y `TutorScreenHost.kt` abiertos.
- El código también tiene comentarios. Cuando un comentario dice `(guía §10.6)`, se refiere a la sección 10.6 de este archivo.
- Al final hay notas de mejora (§12) y preguntas de repaso con respuesta (§13).

---

## Índice

1. [Mapa del proyecto](#1-mapa-del-proyecto)
2. [Lo básico, en rápido](#2-lo-básico-en-rápido)
3. [Null safety: el sistema contra los null](#3-null-safety-el-sistema-contra-los-null)
4. [Clases, objetos y propiedades](#4-clases-objetos-y-propiedades)
5. [Funciones, lambdas y funciones de extensión](#5-funciones-lambdas-y-funciones-de-extensión)
6. [Funciones de alcance: apply, also, let, use](#6-funciones-de-alcance-apply-also-let-use)
7. [`when` y smart casts](#7-when-y-smart-casts)
8. [Colecciones](#8-colecciones)
9. [Errores: require, check y runCatching](#9-errores-require-check-y-runcatching)
10. [Corrutinas y Flow](#10-corrutinas-y-flow)
11. [Recorrido completo: marcar un paso de la lista](#11-recorrido-completo-marcar-un-paso-de-la-lista)
12. [Notas para mejorar](#12-notas-para-mejorar)
13. [Preguntas de repaso](#13-preguntas-de-repaso)
14. [Glosario y referencias](#14-glosario-y-referencias)

---

## 1. Mapa del proyecto

```text
TutorApp.kt                 Application: crea el AppContainer (una vez por proceso)
MainActivity.kt             Hereda de TutorScreenHost (1 línea de código)
di/AppContainer.kt          Construye repositorios y la fábrica de ViewModels
domain/                     Kotlin puro, sin Android: modelos, reglas, validadores, hash
data/                       SharedPreferences, catálogo local y descarga HTTPS
nativo/                     Alarmas, notificaciones, calendario, documentos
ui/navegacion/              Activity anfitriona, render() y TutorViewModel
ui/auth/                    Login: pantalla + LoginViewModel
ui/estudiante|profesor|perfil/   Una función por pantalla
ui/components/              Ayudantes para construir vistas
```

Así viaja la información:

```mermaid
flowchart LR
    Usuario -->|toca / escribe| Pantalla["Pantalla<br/>(funciones de extensión)"]
    Pantalla -->|llama métodos| VM["ViewModel"]
    VM -->|valida| Dominio["domain/<br/>FormValidator, Rules"]
    VM -->|lee / guarda| Store["TutorStore<br/>(Repository)"]
    VM -->|publica estado| Flow["StateFlow"]
    Flow -->|collect| Host["TutorScreenHost"]
    Host -->|render()| Pantalla
```

La idea central (MVVM): **la pantalla no decide nada**. Avisa al ViewModel, el ViewModel calcula un nuevo **estado** y la pantalla se dibuja según ese estado. La sección 10 explica cómo llega el estado de vuelta.

---

## 2. Lo básico, en rápido

### 2.1 `val` y `var`, inferencia de tipos

```kotlin
val value = raw.trim()          // val: no se puede reasignar (como final en Java)
var signature: Triple<String?,Boolean,Boolean>? = null   // var: se puede reasignar
```

- Usen `val` por defecto y `var` solo cuando el valor deba cambiar.
- El tipo se **infiere**: `val value = raw.trim()` ya es `String`. Se escribe el tipo cuando ayuda a leer o cuando el compilador no puede deducirlo (como `signature`, que empieza en `null`).
- El tipo va **después** del nombre: `name: String`, no `String name`.

### 2.2 Funciones

```kotlin
// FormValidator.kt — cuerpo con llaves
fun validate(kind: FieldKind, raw: String): String? { ... }

// Domain.kt — función de expresión única: sin llaves ni return
fun normalize(value: String) = Normalizer.normalize(...).replace(...)
```

**Parámetros por defecto y con nombre.** Reemplazan a la sobrecarga de métodos de Java:

```kotlin
// ViewComponents.kt
internal fun TutorScreenHost.label(value: String, size: Float = 16f, color: Int = ink, bold: Boolean = false)

label("Hola")                    // usa todos los valores por defecto
label("Hola", 20f, bold = true)  // salta `color` nombrando `bold`
```

En el proyecto los argumentos con nombre aparecen sobre todo en `copy(...)`: `it.copy(busy = true, syncMessage = "...")`.

### 2.3 Plantillas de string

```kotlin
"Hola, ${vm.name}"                                       // InicioScreen.kt
"account_$address"                                       // AuthRepository.kt (variable simple: sin llaves)
"Entrega: ${p.date.format(dateFormat)}${if (Rules.overdue(p, LocalDate.now())) " · Vencido" else ""}"
```

Dentro de `${ }` puede ir **cualquier expresión**, incluso un `if/else` (último ejemplo, de `stageCard`).

### 2.4 `if` es una expresión; rangos

En Kotlin `if` **devuelve un valor**. Por eso no existe el operador ternario `cond ? a : b`:

```kotlin
// AuthValidator.kt
fun password(value: String): String? = if (value.length in 8..128) null else "Usa una contraseña de 8 a 128 caracteres."
```

Rangos que aparecen en el proyecto:

| Código | Significado | Dónde |
|---|---|---|
| `8..128` | de 8 a 128, **ambos incluidos** | `AuthValidator.password` |
| `0 until n` | de 0 a n-1 (n excluido) | `Repository.progress` |
| `stage.steps.indices` | `0..size-1` de una lista | `TutorViewModel.check` |
| `x in rango` / `x !in rango` | pertenece / no pertenece | `FormValidator.validate` |
| `x in lista` | equivale a `lista.contains(x)` | `EtapaScreen.detail` |

### 2.5 Convivencia con Java (Android es Java por debajo)

- **Getters y setters como propiedades.** `editor.textSize = 16f` llama a `setTextSize(16f)`; `view.alpha` llama a `getAlpha()`. Por eso casi no verán `set...()` en las pantallas.
- **`Clase::class.java`** obtiene la `Class` de Java que piden APIs como `ViewModelProvider` o `Intent`: `Intent(context, ReminderReceiver::class.java)`.
- **No hay `new`**: `Progress(date = ...)`, `JSONObject()`, `Thread { ... }`.
- **Literales numéricos:** `1_048_576` (los `_` solo ayudan a leer), `6 * 60 * 60 * 1000L` (la `L` lo hace `Long`).

---

## 3. Null safety: el sistema contra los null

En Java cualquier objeto puede ser `null` y el error aparece cuando se ejecuta (`NullPointerException`). En Kotlin **el tipo dice si algo puede ser null**, y el compilador obliga a manejarlo:

```kotlin
val name: String = "Ana"     // nunca null
val session: String? = null  // el ? permite null
session.length               // ERROR de compilación
session?.length              // OK: devuelve Int? (null si session es null)
```

### Los operadores, con ejemplos del proyecto

| Operador | Qué hace | Ejemplo real |
|---|---|---|
| `?.` llamada segura | Si es null, no llama y devuelve null | `task?.interrupt()` en `ContentSyncService.onStopJob` |
| `?:` Elvis | "Si lo de la izquierda es null, usa lo de la derecha" | `ui.drafts[key] ?: fallback` en `TutorViewModel.draft` |
| `?: return` | Salir temprano si es null | `prefs.getString("remote_faq", null) ?: return Catalog.faqs` en `Repository.faqs` |
| `?.let { }` | Ejecutar un bloque solo si no es null | `AuthValidator.email(s.email)?.let { errors["email"] = it }` en `LoginViewModel.submit` |
| `?.takeIf { }` | Conservar el valor solo si cumple una condición | `prefs.getString("session",null)?.takeIf { prefs.contains("account_$it") }` en `AuthRepository.currentEmail` |
| `!!` | "Te juro que no es null". Si lo es, lanza excepción | `prefs.getString("name", "Estudiante")!!` en `Repository` |
| `.orEmpty()` | `String?` null → `""` | `vm.ui.errors["delivery"].orEmpty()` en `EtapaScreen` |
| `.isNullOrBlank()` | true si es null, vacío o solo espacios | `uri.host.isNullOrBlank()` en `FormValidator` |

Una cadena completa, de `ViewComponents.focusFirstError`:

```kotlin
fields.entries.firstOrNull { vm.ui.errors.containsKey(it.key) }?.value?.editor?.requestFocus()
//                          ^ puede ser null            cada ?. corta la cadena si encuentra null
```

### `!!` y los "tipos de plataforma"

¿Por qué `Repository` usa `!!` en `prefs.getString("name", "Estudiante")!!` si hay un valor por defecto? `getString` es un método **de Java**. Kotlin no sabe si devuelve null; en este caso la firma está anotada como `String?`. Nosotros sabemos que con un valor por defecto no nulo no devolverá null, y `!!` se lo dice al compilador. Regla práctica: `!!` es aceptable cuando **ustedes saben algo que el compilador no puede saber**. Si dudan, usen `?:` con un valor alternativo.

### `lateinit var`

```kotlin
// TutorScreenHost.kt
internal lateinit var vm: TutorViewModel
```

`vm` no puede crearse al declarar la clase, porque necesita la Activity ya construida. Se asigna en `onCreate`. `lateinit` evita declararlo como `TutorViewModel?` y tener que escribir `vm?.` en todas partes. A cambio, leerlo antes de asignarlo lanza `UninitializedPropertyAccessException`.

### Convención del proyecto: `String?` como resultado de validación

Todos los validadores (`AuthValidator`, `FormValidator`) devuelven `String?`:

- `null` → el valor es **válido**.
- un texto → es el **mensaje de error** que se mostrará bajo el campo.

Así, `?.let { errors[key] = it }` se lee: "si hay error, guárdalo".

### Smart cast y variables locales

```kotlin
// InicioScreen.kt — home()
val next = vm.next            // Stage?
if (next == null) card { ... }
else stageCard(next)          // aquí next ya es Stage, sin cast
```

Después de comprobar `next == null`, Kotlin **sabe** que en el `else` no es null (*smart cast*). Detalle importante: esto funciona porque `next` es una **variable local**. `vm.next` es una propiedad con getter (§4.5) que podría devolver otra cosa en cada lectura. Si escribieran `if (vm.next == null) ... else stageCard(vm.next)`, el compilador lo rechazaría.

---

## 4. Clases, objetos y propiedades

### 4.1 `data class` y `copy`

```kotlin
// Domain.kt
data class Progress(val status: DeliveryStatus = DeliveryStatus.NOT_STARTED, val date: LocalDate,
    val notes: String = "", val feedback: String = "", val checked: Set<Int> = emptySet(), val attachment: String = "")
```

Con una línea, Kotlin genera:

- `equals()` / `hashCode()` que comparan **todos los campos** (dos `Progress` con los mismos datos son iguales).
- `toString()` legible: `Progress(status=IN_PROGRESS, date=2026-12-01, ...)`.
- `copy(...)`: crea una copia cambiando solo algunos campos.

Todos los campos son `val`, así que el objeto es **inmutable**. Para "modificarlo" se crea otro:

```kotlin
// TutorViewModel.check
store.save(stage, current.copy(checked = if (checked) current.checked + index else current.checked - index))
```

¿Por qué inmutable? Porque los estados de pantalla (`LoginState`, `TutorUiState`) también son data classes, y **StateFlow decide si avisar comparando con `equals`**. Esto es clave para entender `revision` y `messageId` (§10.8).

### 4.2 `enum class` con propiedades

```kotlin
enum class DeliveryStatus(val label: String) {
    NOT_STARTED("Por iniciar"), IN_PROGRESS("En desarrollo"), SUBMITTED("Enviado"), APPROVED("Aprobado")
}
```

- `DeliveryStatus.SUBMITTED.label` → `"Enviado"` (para mostrar).
- `DeliveryStatus.SUBMITTED.name` → `"SUBMITTED"` (para guardar).
- `DeliveryStatus.valueOf("SUBMITTED")` → el enum de vuelta. `Repository.save` guarda `name` y `Repository.progress` usa `valueOf`.

### 4.3 `object` y `companion object`

Kotlin **no tiene `static`**. En su lugar:

**`object`: singleton.** Una sola instancia, creada la primera vez que se usa.

```kotlin
object Rules { fun overdue(progress: Progress, today: LocalDate) = ... }
Rules.overdue(p, LocalDate.now())     // se llama sin crear nada
```

En el proyecto: `Rules`, `FormValidator`, `AuthValidator`, `PasswordHasher`, `Catalog`, `ContentSync`, `Reminders`, `DeviceIntents`, `UiAnimations`, `TutorTheme`. Son "cajas de funciones" o datos fijos, lo que en Java serían clases `Utils` con métodos `static`.

**`companion object`: lo "estático" de una clase concreta.**

```kotlin
// ContentSyncService.kt
class ContentSyncService : JobService() {
    ...
    companion object {
        fun schedule(context: Context) { ... }
    }
}
ContentSyncService.schedule(this)   // sin instanciar el servicio
```

Se usa cuando la función pertenece conceptualmente a la clase pero no necesita una instancia. Lo mismo pasa con `Repository.decodeFaqs`. No crean ustedes el `ContentSyncService`; lo crea Android. Igual necesitan una forma de programarlo.

**`const val`** (en `Reminders`): constante conocida al compilar, solo para `String` y tipos primitivos.

### 4.4 Interfaces con propiedades y el "fake" de pruebas

```kotlin
// TutorStore.kt
interface TutorStore {
    var role: Role          // quien implemente debe dar get y set
    val syncTime: String    // solo get
    fun progress(stage: Stage): Progress
    ...
}
```

Hay **dos implementaciones**:

- `Repository` (app real): lee y escribe en SharedPreferences.
- `MemoryStore` (en `TutorViewModelTest.kt`): guarda todo en `mutableMapOf`.

`TutorViewModel` recibe un `TutorStore` y no sabe cuál de las dos le tocó. Gracias a eso, las pruebas del ViewModel corren con JUnit puro, sin Android ni emulador. `AppContainer` declara `val tutorStore: TutorStore` (tipo interfaz) por la misma razón.

### 4.5 Propiedades con `get()` y `set()`: se recalculan en cada lectura

Esta es una de las diferencias más sutiles con otros lenguajes:

```kotlin
val a = calcular()        // se calcula UNA vez, al crear el objeto, y se guarda
val b get() = calcular()  // NO se guarda nada: se recalcula en CADA lectura de b
```

En el proyecto esto **es parte del diseño**:

```kotlin
// Repository.kt
private val prefs get() = context.getSharedPreferences(fixedDataFile ?: AuthRepository(context).dataFile, Context.MODE_PRIVATE)
```

Cada vez que `Repository` lee `prefs`, pregunta a `AuthRepository` cuál es el archivo de la **cuenta con sesión activa**. Si Ana cierra sesión y entra Luis, el mismo `Repository` (creado una sola vez en `AppContainer`) empieza a leer el archivo de Luis. Si fuera `private val prefs = ...` sin `get()`, se quedaría para siempre con el archivo de quien estaba al crearse. Esto lo verifica la prueba `accountsKeepSeparateProgressAndFirstAccountMigratesLegacyData`.

Otros ejemplos:

```kotlin
// AuthRepository.kt — se recalcula: refleja la sesión actual
val currentEmail: String? get() = prefs.getString("session", null)?.takeIf { ... }

// TutorScreenHost.kt — atajos de lectura
internal val page get() = vm.ui.page

// Repository.kt — get y set personalizados: cada lectura/escritura va al disco
override var role: Role
    get() = Role.valueOf(prefs.getString("role", Role.STUDENT.name)!!)
    set(value) { prefs.edit().putString("role", value.name).apply() }
```

Con el último, `store.role = Role.TEACHER` **parece** una asignación, pero ejecuta código que escribe en disco. En el `set`, `value` es el valor asignado.

### 4.6 `by lazy`: crear al primer uso

```kotlin
// TutorApp.kt
val container: AppContainer by lazy { AppContainer(this) }

// AppContainer.kt
val authRepository by lazy { AuthRepository(context.applicationContext) }
```

`by` indica una **propiedad delegada**: alguien más (aquí `lazy`) maneja cómo se obtiene el valor. `lazy` ejecuta el bloque la primera vez que se lee la propiedad, guarda el resultado y lo devuelve en las lecturas siguientes. Por defecto es seguro entre hilos.

Diferencia con §4.5: `get()` recalcula **siempre**; `by lazy` calcula **una vez, pero tarde**.

### 4.7 Herencia, constructores e `internal`

```kotlin
class MainActivity : TutorScreenHost()               // hereda y llama al constructor vacío
open class TutorScreenHost : ComponentActivity()     // `open` permite heredar
```

- En Kotlin las clases son **final por defecto**. Para heredar de una hay que marcarla `open`. Por eso `TutorScreenHost` es `open`.
- `override` es **obligatorio** al sobrescribir (`override fun onCreate(...)`).

**Constructor primario:** va en la cabecera de la clase.

```kotlin
class AuthRepository(private val context: Context)       // parámetro Y propiedad privada
class AppContainer(context: Context)                      // solo parámetro (sin val)
class ValidatedField(context: Context, title: String, initial: String,
                     multiline: Boolean, private val guidance: String) : LinearLayout(context) {
    init { ... }   // código extra del constructor
}
```

- Con `val`/`var`, el parámetro se convierte en propiedad de la clase.
- Sin `val`, solo existe en los inicializadores y en `init { }`.

**Visibilidad:** `public` (por defecto), `private`, `protected` y **`internal`** (visible en todo el módulo `app`). Casi todo en `TutorScreenHost` es `internal`. La razón está en §5.5.

---

## 5. Funciones, lambdas y funciones de extensión

### 5.1 Lambdas, `it`, `_` y la lambda final

Una lambda es una función sin nombre entre llaves:

```kotlin
{ uri -> vm.attach(stage, uri.toString()) }   // un parámetro con nombre
{ "%02x".format(it) }                          // un parámetro: se llama `it` automáticamente
{ _, shown -> ... }                            // `_` = parámetro que no se usa
{ _, _ -> transition(stage, DeliveryStatus.SUBMITTED) }
```

**Lambda final (trailing lambda).** Si el último parámetro de una función es una función, la lambda puede ir **fuera de los paréntesis**. Si es el único parámetro, los paréntesis desaparecen:

```kotlin
button(box, "Guardar nombre") { if (!vm.saveName()) focusFirstError() }
//     ^ argumentos normales   ^ lambda: el parámetro `action`

stages.count { progress(it).status == DeliveryStatus.APPROVED }   // sin paréntesis
```

Casi todo lo que en el proyecto "parece sintaxis especial" (`card { }`, `apply { }`, `launch { }`, `collect { }`, `viewModelScope.launch { }`) es una función normal que recibe una lambda final.

**El valor de la lambda es su última expresión** (no se escribe `return`):

```kotlin
root.setOnApplyWindowInsetsListener { view, insets ->
    ...
    insets          // esto es lo que devuelve la lambda
}
```

### 5.2 Tipos función

En Kotlin una función es un valor con tipo:

| Tipo | Significado | Dónde |
|---|---|---|
| `() -> Unit` | sin parámetros, no devuelve nada (`Unit` ≈ `void`) | `button(..., action: () -> Unit)` |
| `(String) -> Unit` | recibe un String | `watch(edit, action: (String) -> Unit)` |
| `(LinearLayout) -> Unit` | recibe el contenedor de la tarjeta | `card(..., block: (LinearLayout) -> Unit)` |
| `() -> String` | no recibe nada, devuelve String | `TutorViewModel.synchronize(download: () -> String)` |
| `(TutorUiState) -> TutorUiState` | transforma un estado en otro | `TutorViewModel.update(transform)` |

El último es un patrón muy usado:

```kotlin
// TutorViewModel.kt
private fun update(transform: (TutorUiState) -> TutorUiState) { mutableState.value = transform(ui) }

update { it.copy(course = course) }   // "dame el estado actual (it) y te devuelvo el nuevo"
```

### 5.3 Funciones de orden superior

Son funciones que reciben (o devuelven) otras funciones. `card` es un buen ejemplo:

```kotlin
// ViewComponents.kt
internal fun TutorScreenHost.card(parent: LinearLayout = content, tint: Int = Color.WHITE, block: (LinearLayout) -> Unit) {
    val surface = MaterialCardView(this).apply { ... }
    val box = column().apply { ... }
    surface.addView(box)
    parent.addView(surface, ...)
    block(box)            // <- llama a la lambda que le pasaron, entregándole el contenedor
}

// uso, en EtapaScreen.kt
card { box ->
    addText(box, "01  /  Orientación", 20f, ink, true)
    addText(box, stage.description)
}
```

`card` se encarga de la parte repetitiva (crear la tarjeta, bordes, márgenes) y deja que quien llama decida **qué va adentro**.

### 5.4 Funciones locales

Se pueden declarar funciones **dentro de otras funciones**. Solo existen ahí y ven las variables de alrededor:

```kotlin
// AyudaScreen.kt — faqs()
val results = column(); content.addView(results)
fun fill() {                       // ve `results`, `vm`, etc.
    results.removeAllViews()
    ...
}
fill()                             // se dibuja una vez
watch(search) { vm.setQuery(it); fill() }   // y se redibuja al escribir
```

Otros ejemplos: `field(...)` en `LoginScreen.kt`, `strings(...)` en `TutorScreenHost.onCreate`, `field(key, max)` en `Repository.decodeFaqs`.

### 5.5 Funciones de extensión: la arquitectura de las pantallas

Es probablemente **lo más "Kotlin"** de todo el proyecto. Una función de extensión **agrega un método a una clase existente sin modificarla**:

```kotlin
fun String.gritar() = this.uppercase() + "!"
"hola".gritar()     // "HOLA!"
```

En ESUCAR, cada pantalla es una extensión de la Activity:

```kotlin
// InicioScreen.kt
internal fun TutorScreenHost.home() {
    addText(content, "Hola, ${vm.name}", 28f, ink, true)   // `content`, `vm`, `ink` son de TutorScreenHost
    ...
}

// ScreenNavigation.kt — render()
when (page) {
    "Inicio" -> home()        // se llama como si fuera un método de la Activity
    "Consultas" -> faqs()
    ...
}
```

Dentro de `TutorScreenHost.home()`, **`this` es la Activity**. Por eso se puede escribir `vm`, `content` o `Spinner(this)` directamente.

Esto permite repartir una Activity enorme en muchos archivos pequeños (`InicioScreen.kt`, `GuiaScreen.kt`, `EtapaScreen.kt`…) sin crear una clase por pantalla.

**Lo que hay que saber:**

1. **Una extensión no puede ver miembros `private`** de la clase que extiende, porque técnicamente es una función externa que recibe la Activity como parámetro. Por eso las propiedades de `TutorScreenHost` son `internal` y no `private`.
2. **Se resuelven al compilar** según el tipo declarado, no hay polimorfismo. No se pueden "sobrescribir" en `MainActivity`.
3. Los ayudantes de `ViewComponents.kt` (`dp`, `label`, `button`, `card`, `input`, `watch`, `toast`) siguen el mismo patrón.

### 5.6 `this` con etiqueta: `this@algo`

Dentro de `apply { }` (§6), `this` cambia de significado. Cuando necesitan "el `this` de afuera", lo nombran con una etiqueta:

```kotlin
// AyudaScreen.kt — dentro de TutorScreenHost.faqs()
val spinner = Spinner(this).apply {                    // aquí `this` todavía es la Activity
    adapter = ArrayAdapter(this@faqs, ...)             // dentro de apply, `this` es el Spinner;
}                                                      // this@faqs = la Activity
```

La etiqueta es el **nombre de la función de extensión** en la que están (`faqs`, `settings`) o el nombre de la clase (`this@TutorScreenHost`, usado dentro de los `collect` en `onCreate`, donde `this` es el `CoroutineScope`).

### 5.7 Detalle sutil: los parámetros por defecto se evalúan en cada llamada

```kotlin
internal fun TutorScreenHost.card(parent: LinearLayout = content, ...)
```

`= content` **no** se fija una vez: se evalúa **cada vez que se llama** a `card()`, con el valor que tenga `content` en ese momento. `GuiaScreen.kt` lo aprovecha:

```kotlin
fun fill() {
    stages.removeAllViews()
    val original = content; content = stages          // 1) apunta `content` a la lista de etapas
    vm.stages.filter { ... }.forEach { stageCard(it) } // 2) stageCard -> card() -> parent = content = stages
    content = original                                  // 3) lo restaura
}
```

`stageCard` siempre llama a `card { }` sin indicar `parent`. Cambiando `content` temporalmente, las tarjetas quedan dentro de `stages` en vez de al final de la página. Funciona, pero es un truco que hay que conocer para no romperlo (ver §12).

### 5.8 Expresiones de objeto (clases anónimas)

Cuando una API pide una interfaz o clase abstracta con varios métodos, se crea un objeto en el momento:

```kotlin
// ViewComponents.kt — watch()
edit.addTextChangedListener(object : TextWatcher {
    override fun beforeTextChanged(...) {}
    override fun onTextChanged(s: CharSequence?, ...) { action(s.toString()) }
    override fun afterTextChanged(s: Editable?) {}
})
```

Equivale a `new TextWatcher() { ... }` en Java. Otros: `object : OnBackPressedCallback(true)` (hereda de una clase, por eso los paréntesis), `object : AdapterView.OnItemSelectedListener` y `object : ViewModelProvider.Factory` en `AppContainer`.

Si la interfaz tiene **un solo método** (como `View.OnClickListener`), Kotlin acepta directamente una lambda: `setOnClickListener { action() }`.

---

## 6. Funciones de alcance: apply, also, let, use

Son funciones de la biblioteca estándar que ejecutan un bloque **sobre un objeto**. Confunden al principio porque se parecen. Se diferencian en dos cosas: cómo se llama el objeto dentro (`this` o `it`) y qué devuelven.

| Función | Dentro, el objeto es… | Devuelve | Úsenla para… | Ejemplo en el proyecto |
|---|---|---|---|---|
| `apply { }` | `this` (implícito) | el **mismo objeto** | configurar un objeto recién creado | `TextView(this).apply { text = value; textSize = size }` en `label()` |
| `also { }` | `it` | el **mismo objeto** | hacer "algo más" sin cortar la cadena | `ByteArray(16).also { SecureRandom().nextBytes(it) }` en `PasswordHasher.hash` |
| `let { }` | `it` | el **resultado del bloque** | trabajar con un valor que puede ser null (`?.let`) | `record?.let { JSONObject(it).getString("hash") }` en `AuthRepository.login` |
| `use { }` | `it` (o nombre) | el resultado del bloque | recursos que hay que **cerrar** | `connection.inputStream.use { input -> ... }` en `ContentSync.update` |
| `runCatching { }` | — | un `Result` | ejecutar algo que puede fallar | ver §9 |

**`apply`** es el más común en la UI. Sin él:

```kotlin
val t = TextView(this); t.text = value; t.textSize = size; t.setTextColor(color); return t
```

con él:

```kotlin
TextView(this).apply { text = value; textSize = size; setTextColor(color) }
```

**`also`** se combina mucho con asignaciones en este proyecto:

```kotlin
// LoginScreen.kt
authError = label(state.message, 14f, Color.rgb(160,32,32)).also { it.accessibilityLiveRegion = ...; box.addView(it) }
// crea el label, lo agrega a la tarjeta y lo guarda en authError (also devuelve el mismo label)
```

**`use`** equivale al `try-with-resources` de Java: cierra el `InputStream` aunque ocurra una excepción.

Regla mental: **¿quieren el mismo objeto de vuelta?** `apply` (configurar) o `also` (efecto extra). **¿Quieren un resultado nuevo?** `let`.

---

## 7. `when` y smart casts

`when` es un `switch` con superpoderes. Hay tres formas en el proyecto:

**1. Con argumento, como expresión (devuelve valor):**

```kotlin
// Domain.kt — Rules.canChange
fun canChange(role: Role, from: DeliveryStatus, to: DeliveryStatus, complete: Boolean): Boolean = when (role) {
    Role.STUDENT -> (from == DeliveryStatus.NOT_STARTED && to == DeliveryStatus.IN_PROGRESS) ||
        (from == DeliveryStatus.IN_PROGRESS && to == DeliveryStatus.SUBMITTED && complete)
    Role.TEACHER -> from == DeliveryStatus.SUBMITTED && (to == DeliveryStatus.APPROVED || to == DeliveryStatus.IN_PROGRESS)
}
```

No hay `else`. Como `when` cubre **todos** los valores de `Role`, el compilador lo acepta. Si mañana agregan `Role.ADMIN`, este código **deja de compilar** hasta que decidan qué puede hacer un administrador. Es una red de seguridad gratis; eviten poner `else` en un `when` sobre enums cuando quieran esa protección. `FormValidator.validate` hace lo mismo con `FieldKind`.

**2. Sin argumento: una cadena de `if / else if` más legible:**

```kotlin
FieldKind.NAME -> when {
    value.length !in 2..60 -> "Escribe entre 2 y 60 caracteres."
    !value.any { it.isLetter() } -> "Incluye al menos una letra en el nombre."
    else -> null
}
```

**3. Con `is`: comprobar el tipo + smart cast:**

```kotlin
// AuthRepository.register — migración de datos antiguos
...all.forEach { (k, v) -> when (v) {
    is String -> target.putString(k, v)     // en esta rama v ya es String
    is Boolean -> target.putBoolean(k, v)   // en esta, Boolean
} }
```

`v` llega como `Any?`. Tras `is String ->`, Kotlin lo trata como `String` sin cast explícito: eso es un **smart cast**.

Varias constantes pueden compartir rama: `FieldKind.NOTES, FieldKind.FEEDBACK -> ...`.

---

## 8. Colecciones

### Solo lectura vs. mutables

```kotlin
val stages = listOf(...)                       // List: no tiene add/remove
val fields = mutableMapOf<String, ValidatedField>()   // MutableMap: sí se modifica
```

`List`, `Set` y `Map` son **de solo lectura**. Para modificar hay que pedir explícitamente `mutableListOf`, `mutableMapOf`, etc. Los estados (`TutorUiState`) usan las versiones de solo lectura.

### `+` y `-` crean colecciones nuevas

```kotlin
// TutorViewModel.edit
errors = if (error == null) it.errors - key else it.errors + (key to error)
touched = it.touched + key
```

- `map - key` → un Map **nuevo** sin esa clave.
- `map + (key to valor)` → un Map **nuevo** con esa entrada.
- `set + elemento` → un Set nuevo.
- `lista1 + lista2` → `Catalog.faqs + decodeFaqs(raw)` en `Repository.faqs`.

El original **no cambia**. Por eso encajan con estados inmutables.

### `to`, `Pair`, `Triple` y desestructuración

- `key to error` crea un `Pair(key, error)`. `to` es una **función infija**: se escribe entre sus dos argumentos.
- `Triple(state.session, state.register, state.busy)` agrupa 3 valores (en `TutorScreenHost.onCreate`).
- **Desestructuración:** separar un objeto en variables.

```kotlin
authFields.forEach { (key, field) -> field.showResult(state.errors[key], ...) }
//                   ^ cada entrada del Map se separa en clave y valor
```

### Operaciones que aparecen en el proyecto

| Operación | Qué hace | Dónde |
|---|---|---|
| `map { }` | transforma cada elemento | `all.map { it.category }` (AyudaScreen) |
| `filter { }` | conserva los que cumplen | `vm.stages.filter { course == 0 \|\| it.course == course }` |
| `count { }` | cuenta los que cumplen | `TutorViewModel.approved` |
| `minByOrNull { }` | el menor según un criterio, o null | `TutorViewModel.next` |
| `find { }` / `firstOrNull { }` | primer elemento que cumple, o null | `ReminderReceiver.onReceive` |
| `any { }` | ¿alguno cumple? | `FormValidator.validate` |
| `distinct()` | sin repetidos | categorías de FAQ |
| `forEachIndexed { i, x -> }` | recorrer con índice | checklist en `EtapaScreen` |
| `associateWith { }` | claves → Map con valores calculados | `strings()` en `TutorScreenHost.onCreate` |
| `joinToString("") { }` | unir en un String | `PasswordHasher.hex` |
| `chunked(2)` | partir en trozos de 2 | `PasswordHasher.bytes` |
| `getOrPut(k) { }` | leer o crear si no existe | `MemoryStore.progress` |
| `containsAll(...)` | ¿contiene todos? | `FormValidator.transition` |
| `lines()` | String → lista de líneas | rúbrica en `EtapaScreen` |

Encadenadas se leen de izquierda a derecha, como un pipeline:

```kotlin
val next get() = stages.filter { progress(it).status != DeliveryStatus.APPROVED }.minByOrNull { progress(it).date }
// "de las etapas no aprobadas, la de fecha más cercana (o null si no queda ninguna)"
```

---

## 9. Errores: require, check y runCatching

Kotlin no tiene excepciones verificadas: nadie obliga a escribir `throws` ni `try/catch`. El proyecto usa un patrón consistente: **lanzar en la capa de datos y capturar en el ViewModel**.

### Lanzar: `require` y `check`

```kotlin
// AuthRepository.login
require(hash != null && PasswordHasher.verify(password, hash)) { "Correo o contraseña incorrectos." }
check(prefs.edit().putString("session", address).commit()) { "No se pudo guardar la sesión." }
```

| Función | Si la condición es falsa lanza… | Úsenla para… |
|---|---|---|
| `require(cond) { msg }` | `IllegalArgumentException` | datos de entrada inválidos |
| `check(cond) { msg }` | `IllegalStateException` | estado inesperado (p. ej. no se pudo escribir) |

El mensaje va en una lambda: solo se construye si hace falta.

### Capturar: `runCatching` y `Result`

`runCatching { ... }` ejecuta un bloque y **convierte cualquier excepción en un valor** de tipo `Result`, en vez de dejarla escapar:

```kotlin
// LoginViewModel.submit
val result = withContext(Dispatchers.IO) { runCatching { repository.login(s.email, s.password) } }
mutable.value = if (result.isSuccess) LoginState(session = repository.currentEmail)
                else s.copy(message = result.exceptionOrNull()?.message ?: "No se pudo ingresar.")
```

Recorrido completo de un error, de la capa de datos a la pantalla:

```mermaid
flowchart LR
    A["AuthRepository.login<br/>require(...) lanza<br/>'Correo o contraseña incorrectos.'"] --> B["LoginViewModel.submit<br/>runCatching lo atrapa<br/>en un Result"]
    B --> C["exceptionOrNull()?.message<br/>se copia a LoginState.message"]
    C --> D["StateFlow emite"]
    D --> E["TutorScreenHost: authError.text = state.message"]
```

Métodos de `Result` usados en el proyecto:

| Método | Devuelve | Dónde |
|---|---|---|
| `isSuccess` / `isFailure` | Boolean | `LoginViewModel.submit`, `FormValidator` (fecha) |
| `exceptionOrNull()` | la excepción o null | `LoginViewModel.submit` |
| `getOrDefault(x)` | el valor, o `x` si falló | `PasswordHasher.verify`, `FormValidator` (URL) |
| `getOrElse { }` | el valor, o lo que calcule la lambda | `TutorViewModel.synchronize` |

`runCatching` también sirve como "¿esto lanza excepción?": `runCatching { LocalDate.parse(value) }.isFailure` en `FormValidator` detecta fechas como `2026-02-30`.

---

## 10. Corrutinas y Flow

Es la parte más difícil de Kotlin para quien viene de otros lenguajes. Vamos por partes, siempre con código del proyecto.

### 10.1 El problema: el hilo principal

Android dibuja la interfaz y atiende los toques en **un solo hilo**: el *hilo principal* (o *Main*, o *UI thread*). Si ese hilo se queda esperando algo lento:

- la app se congela (no responde a toques ni anima);
- tras unos segundos Android muestra "La aplicación no responde" (**ANR**);
- y si lo que espera es la red, Android directamente lanza `NetworkOnMainThreadException`.

En ESUCAR hay dos operaciones lentas:

1. **Crear cuenta / ingresar.** `PasswordHasher` usa PBKDF2 con **120.000 iteraciones**. Es lento a propósito, para que adivinar contraseñas por fuerza bruta sea costoso.
2. **Actualizar FAQ.** `ContentSync.update` descarga un JSON por HTTPS.

Las dos deben ejecutarse **fuera** del hilo principal, y su resultado debe volver **al** hilo principal, porque solo él puede tocar las vistas. Las corrutinas resuelven exactamente esto.

### 10.2 ¿Qué es una corrutina? ¿Qué significa `suspend`?

Una **corrutina** es un bloque de código que puede **pausarse sin bloquear el hilo** donde corre y **reanudarse después**, incluso en otro hilo.

Una analogía: en un restaurante, el mesero (el hilo principal) toma su pedido y lo deja en la cocina (el hilo de IO). **No se queda parado en la cocina** esperando el plato. Sigue atendiendo otras mesas (dibujar, responder toques). Cuando el plato está listo, vuelve a su mesa y continúa donde quedó.

- **Bloquear** (`Thread.sleep`, una lectura de red normal) = el mesero se queda parado en la cocina.
- **Suspender** = el mesero anota dónde iba y se va a hacer otra cosa.

Una **función `suspend`** es una función que *puede* suspender. Solo puede llamarse desde una corrutina o desde otra función `suspend`. En el proyecto **no declaran funciones `suspend` propias**, pero usan dos de la biblioteca:

- `withContext(...)`: cambia de hilo, ejecuta un bloque y vuelve.
- `collect { }`: espera los valores de un Flow.

### 10.3 Ámbitos (scopes): quién es "dueño" de una corrutina

Una corrutina siempre se lanza **dentro de un ámbito** (`CoroutineScope`). El ámbito define **cuánto vive**: si el ámbito se cancela, todas sus corrutinas se cancelan. Esto se llama **concurrencia estructurada** y evita corrutinas "huérfanas" que sigan trabajando cuando ya nadie las necesita.

| Ámbito | Dueño | Se cancela cuando… | Hilo por defecto | Dónde se usa |
|---|---|---|---|---|
| `viewModelScope` | un ViewModel | el ViewModel se destruye (`onCleared`), es decir, al cerrar la pantalla definitivamente; **no** al girar el teléfono | Main | `LoginViewModel.submit`, `TutorViewModel.synchronize` |
| `lifecycleScope` | la Activity | la Activity se destruye (`onDestroy`), lo que **sí** pasa al girar | Main | `TutorScreenHost.onCreate` |

Reglas prácticas:

- El **trabajo** (login, descarga) va en `viewModelScope`, porque así sobrevive a girar la pantalla.
- La **observación del estado** (dibujar) va en `lifecycleScope`, porque está atada a las vistas de esa Activity concreta.

### 10.4 `launch`: iniciar sin esperar

```kotlin
viewModelScope.launch {
    // código de la corrutina
}
// esta línea se ejecuta ENSEGUIDA, sin esperar al bloque de arriba
```

`launch` **programa** la corrutina y retorna de inmediato. Por eso `auth.submit()` termina al instante cuando tocan "Ingresar", y la interfaz sigue respondiendo. El resultado llegará más tarde, a través del estado (§10.8).

### 10.5 Dispatchers y `withContext`: en qué hilo corre cada cosa

Un **dispatcher** decide en qué hilo(s) corre una corrutina:

| Dispatcher | Para qué | En el proyecto |
|---|---|---|
| `Dispatchers.Main` | tocar vistas, actualizar estado | por defecto en `viewModelScope` y `lifecycleScope` |
| `Dispatchers.IO` | esperar disco o red | `withContext(Dispatchers.IO) { ... }` |
| `Dispatchers.Default` | cálculo intensivo de CPU | no se usa |

> Técnicamente PBKDF2 es cálculo de CPU, así que `Default` sería lo más preciso para el hash. Pero `register`/`login` también escriben en disco, y `IO` funciona bien para ambas cosas.

`withContext(dispatcher) { bloque }`:

1. **suspende** la corrutina actual (sin bloquear Main);
2. ejecuta `bloque` en el dispatcher indicado;
3. **reanuda** la corrutina en el hilo original, devolviendo lo que retornó el bloque.

Es lo que permite escribir código asíncrono que **se lee como código secuencial normal**, sin callbacks.

### 10.6 Recorrido completo: `LoginViewModel.submit`

```kotlin
fun submit() {
    val s = state.value; if (s.busy) return                              // (1)
    val errors = mutableMapOf<String,String>()
    AuthValidator.email(s.email)?.let { errors["email"] = it }           // (2)
    ...
    if (errors.isNotEmpty()) { mutable.value = s.copy(errors = errors); return }
    mutable.value = s.copy(busy = true, errors = emptyMap(), message = "")   // (3)
    viewModelScope.launch {                                               // (4)
        val result = withContext(Dispatchers.IO) {                        // (5)
            runCatching { if (s.register) repository.register(...) else repository.login(...) }
        }
        mutable.value = if (result.isSuccess) LoginState(session = repository.currentEmail)   // (6)
                        else s.copy(password = "", confirmation = "", message = result.exceptionOrNull()?.message ?: "...")
    }
}                                                                          // (7)
```

1. Toma una "foto" del estado (`s`). Si ya hay una operación en curso (`busy`), no hace nada. Así se evitan dobles clics.
2. Valida en el hilo principal. Es rápido.
3. Publica `busy = true`. La pantalla muestra el spinner y deshabilita los botones.
4. Lanza la corrutina y **sigue de largo**.
5. `withContext(IO)` suspende la corrutina y ejecuta el hash y el guardado en un hilo de IO. Mientras tanto, Main está libre: el spinner gira.
6. El hash terminó y la corrutina **se reanuda en Main**. Ahí es seguro publicar el estado final.
7. `submit()` ya había retornado mucho antes, en el paso 4.

Línea de tiempo por hilo:

```mermaid
sequenceDiagram
    participant U as Usuario
    participant M as Hilo principal (Main)
    participant IO as Hilo de IO
    U->>M: toca "Ingresar"
    M->>M: submit(): valida, publica busy=true
    M->>M: launch { ... } y submit() retorna
    Note over M: Main queda libre:<br/>dibuja el spinner, atiende toques
    M->>IO: withContext(IO): suspende la corrutina
    IO->>IO: PBKDF2 (120.000 iteraciones) + commit()
    IO-->>M: reanuda la corrutina con el Result
    M->>M: mutable.value = estado final
    M->>U: StateFlow emite → render() → pantalla de inicio
```

**¿Por qué `s` se puede usar dentro de la corrutina?** La lambda de `launch` **captura** las variables locales de alrededor (`s`). Como `s` es un `val` y `LoginState` es inmutable, no hay riesgo de que cambie mientras la corrutina espera.

### 10.7 Segundo ejemplo: `TutorViewModel.synchronize` y una función como parámetro

```kotlin
// TutorViewModel.kt
fun synchronize(download: () -> String) {
    if (ui.busy) return
    ...
    update { it.copy(busy = true, syncMessage = "Consultando contenidos…") }
    viewModelScope.launch {
        val result = withContext(Dispatchers.IO) { runCatching(download) }
        val text = result.getOrElse { "No se pudo actualizar. Se conserva la biblioteca local..." }
        update { it.copy(busy = false, syncMessage = text) }
    }
}

// PerfilScreen.kt
button(box, "Actualizar ahora") {
    val appContext = applicationContext
    vm.synchronize { ContentSync.update(appContext) }
}
```

Lo interesante aquí:

- **El ViewModel no sabe descargar.** Recibe una función `download: () -> String` y solo decide **cuándo** ejecutarla y **en qué hilo**. Así el ViewModel no depende de `Context` ni de la red, y se podría probar pasándole `{ "ok" }`.
- `runCatching(download)` es la misma función de §9, pero recibe la función ya hecha en vez de una lambda nueva.
- **¿Por qué `applicationContext` y no `this`?** La lambda queda guardada dentro de una corrutina de `viewModelScope`, que **sobrevive a la Activity** (§10.3). Si capturara la Activity (`this`) y el usuario girara el teléfono, la corrutina retendría una Activity ya destruida (fuga de memoria). El `applicationContext` vive lo mismo que la app, así que no hay problema.

### 10.8 StateFlow: cómo llega el estado a la pantalla

`StateFlow` es un **contenedor observable de un valor**. Siempre tiene un valor actual, y avisa a quien lo observe cada vez que cambia.

**El patrón "backing property"** (propiedad de respaldo), igual en los dos ViewModels:

```kotlin
// TutorViewModel.kt
private val mutableState = MutableStateFlow(TutorUiState())    // privado: solo el VM escribe
val state: StateFlow<TutorUiState> = mutableState.asStateFlow() // público: los demás solo leen
```

- `MutableStateFlow` permite `mutableState.value = nuevo`.
- `asStateFlow()` entrega una vista de **solo lectura**. La Activity puede observar `state` pero no puede asignarle valores, así que el estado solo cambia por los métodos del ViewModel.

**Un estado = un objeto inmutable.** `LoginState` y `TutorUiState` son data classes con **todo** lo que la pantalla necesita: textos, errores, `busy`, página actual… Para cambiar algo se crea una copia (`copy`) y se publica.

#### La regla que explica `revision` y `messageId`

> **StateFlow solo emite si el nuevo valor es distinto del anterior, comparando con `equals`.**

Como los estados son data classes, `equals` compara **todos los campos**. Si publican un estado idéntico al actual, **nadie se entera**. Esto es una optimización, pero trae dos problemas que el proyecto resuelve con contadores:

**Problema 1, forzar un redibujo.** Miren `TutorViewModel.switchRole` (botón "Cambiar a docente (demo)"):

```kotlin
fun switchRole() { store.role = if (role == Role.STUDENT) Role.TEACHER else Role.STUDENT; refresh() }
```

El rol se guarda en el **store** (disco), no en `TutorUiState`. Sin `refresh()`, el estado de UI quedaría idéntico, StateFlow no emitiría y la pantalla seguiría mostrando el modo estudiante. Solución:

```kotlin
private fun refresh() = update { it.copy(revision = it.revision + 1) }
// TutorScreenHost: if (revision != state.revision) { revision = state.revision; render() }
```

Así `revision` cumple **dos funciones**:

1. **Garantiza una emisión** cuando lo único que cambió fue el store.
2. **Es la señal para un `render()` completo.** La Activity no reconstruye la pantalla con cualquier emisión; solo cuando cambia `revision`. Las demás emisiones (errores de campos, spinner, checklist, mensajes) se aplican sobre las vistas que ya existen.

Por eso métodos como `changeDate` o `saveGuidelines` llaman a `refresh()` aunque ya hayan llamado a `message(...)`. `message` también provoca una emisión, pero sin `revision` nuevo la pantalla no se redibujaría y seguiría mostrando la fecha o la pauta antiguas.

**Problema 2, el mismo mensaje dos veces.** Si se muestra "Nombre guardado" y luego se guarda de nuevo, el texto es igual: no habría emisión ni toast. Solución:

```kotlin
fun message(text: String) = update { it.copy(message = text, messageId = it.messageId + 1) }
// TutorScreenHost: if (lastMessage != state.messageId) { lastMessage = state.messageId; toast(state.message) }
```

**Otra propiedad: StateFlow es "conflado".** Si el estado cambia 5 veces muy rápido, un observador lento puede recibir solo el último valor. Para un estado de pantalla es justo lo que queremos: importa cómo está *ahora*, no cada paso intermedio.

### 10.9 Observar desde la Activity: `lifecycleScope` + `repeatOnLifecycle` + `collect`

```kotlin
// TutorScreenHost.onCreate
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        vm.state.collect { state ->
            if (revision != state.revision) { revision = state.revision; render() }
            fields.forEach { (key, field) -> field.showResult(state.errors[key], key in state.touched) }
            syncSpinner?.visibility = if (state.busy) View.VISIBLE else View.GONE
            ...
        }
    }
}
```

Tres piezas, de adentro hacia afuera:

**`collect { state -> ... }`** ejecuta la lambda con el valor actual y luego **con cada nuevo valor**. Es una función `suspend` que **nunca termina por sí sola**: se queda suspendida esperando el siguiente estado. Este es el punto que más confunde. **El código escrito después de un `collect` no se ejecuta** mientras se siga recolectando.

Por eso hay **dos `lifecycleScope.launch` separados**, uno para `auth.state` y otro para `vm.state`. Si estuvieran en el mismo bloque, uno tras otro, el segundo `collect` nunca empezaría:

```kotlin
// MAL: vm.state nunca se observa
repeatOnLifecycle(STARTED) {
    auth.state.collect { ... }   // se queda aquí para siempre
    vm.state.collect { ... }     // nunca llega
}
```

**`repeatOnLifecycle(STARTED) { ... }`** ejecuta el bloque cuando la Activity llega a `STARTED` (visible). Lo **cancela** cuando pasa a `STOPPED` (el usuario salió a otra app) y lo **vuelve a lanzar** al regresar. Así no se actualizan vistas que nadie ve, y al volver se recibe el estado más reciente de inmediato (StateFlow siempre entrega su valor actual al empezar a recolectar).

**`lifecycleScope.launch`** pone todo dentro del ámbito de la Activity, que se cancela al destruirse.

```mermaid
stateDiagram-v2
    [*] --> CREATED: onCreate (se lanza lifecycleScope.launch)
    CREATED --> STARTED: onStart → repeatOnLifecycle INICIA collect
    STARTED --> CREATED: onStop → repeatOnLifecycle CANCELA collect
    CREATED --> STARTED: onStart → vuelve a iniciar collect
    CREATED --> [*]: onDestroy → lifecycleScope se cancela
```

**Detalle del flujo de login.** El collect de `auth.state` no redibuja con cada tecla; solo cuando cambia la `signature`:

```kotlin
val next = Triple(state.session, state.register, state.busy)
if (signature != next) { ...; render() }
authFields.forEach { (key, field) -> field.showResult(...) }   // esto sí, en cada emisión
```

Redibujar todo con cada letra borraría el foco del campo donde se está escribiendo. Por eso solo se reconstruye la pantalla cuando cambia algo estructural (entrar o salir de sesión, cambiar entre login y registro, empezar o terminar `busy`). Los errores por campo se actualizan sobre las vistas que ya existen.

### 10.10 Cancelación: ¿qué pasa si el usuario se va a mitad de algo?

Supongan que tocan "Ingresar" y cierran la app mientras se calcula el hash:

1. El ViewModel se destruye y `viewModelScope` se cancela.
2. **El bloque de `withContext(IO)` no se interrumpe a la mitad.** El hash y `commit()` son código bloqueante normal: siguen hasta terminar.
3. Al terminar, la corrutina intenta reanudarse, ve que fue cancelada y **no ejecuta** el `mutable.value = ...` del paso (6). Nadie queda esperando ese resultado.

La cancelación en corrutinas es **cooperativa**: solo ocurre en puntos de suspensión (`withContext`, `collect`, `delay`…) o si el código pregunta explícitamente (`isActive`, `ensureActive()`). El código bloqueante de Java no se entera.

> Nota avanzada: `runCatching` atrapa **todas** las excepciones, incluida `CancellationException`, que las corrutinas usan para cancelar. Aquí no hay problema porque el bloque dentro de `runCatching` no tiene puntos de suspensión. Si algún día ponen código `suspend` dentro de un `runCatching`, relancen la `CancellationException` en vez de tratarla como un error normal.

### 10.11 Comparación: el `Thread` manual de `ContentSyncService`

`ContentSyncService` (la actualización periódica cada 6 horas) **no usa corrutinas**:

```kotlin
override fun onStartJob(params: JobParameters): Boolean {
    task = Thread {
        val retry = runCatching { ContentSync.update(this) }.isFailure
        if (!Thread.currentThread().isInterrupted) jobFinished(params, retry)
    }.also { it.start() }
    return true
}
override fun onStopJob(params: JobParameters): Boolean { task?.interrupt(); return true }
```

| | `TutorViewModel.synchronize` (corrutina) | `ContentSyncService` (Thread) |
|---|---|---|
| Crear el trabajo | `viewModelScope.launch` | `Thread { }.start()` |
| Cambiar de hilo | `withContext(Dispatchers.IO)` | el Thread entero ya es otro hilo |
| Volver al hilo principal | automático al salir de `withContext` | no hace falta (`jobFinished` acepta cualquier hilo) |
| Cancelar | automático con el ámbito | manual: guardar `task`, `interrupt()`, revisar `isInterrupted` |
| Costo | muy liviano; miles de corrutinas comparten pocos hilos | cada `Thread` es un hilo real del sistema |

Ambas formas son válidas aquí: un `JobService` no tiene `viewModelScope`, y el Thread es simple. Pero la tabla muestra lo que las corrutinas ahorran: la cancelación y el regreso a Main vienen incluidos.

### 10.12 Hilos y datos compartidos

Cuando código de dos hilos toca los mismos datos, puede haber condiciones de carrera. En el proyecto:

- **`@Synchronized`** en `AuthRepository.register` y `login`: solo un hilo a la vez puede ejecutar esos métodos **en la misma instancia**. Como se llaman desde `Dispatchers.IO`, es una protección razonable.
- **`MutableStateFlow.value = ...`** es seguro desde cualquier hilo. Aun así, en el proyecto **todas las asignaciones ocurren en Main**: `launch` corre en Main, y después de `withContext` se vuelve a Main.
- **Las vistas solo se tocan en Main.** Por eso el resultado de la corrutina se publica *después* de `withContext`, nunca dentro.

### 10.13 Probar código con corrutinas

`TutorViewModelTest` prueba casi todo el ViewModel **sin corrutinas**, porque la mayoría de sus métodos son síncronos. `synchronize` no tiene prueba.

`AuthIntegrationTest.registrationUiEntersHomeAndLogoutReturnsToLogin` sí pasa por una corrutina real (`submit`):

```kotlin
click("Crear cuenta")
val deadline = System.nanoTime() + 10_000_000_000L
while (AuthRepository(context).currentEmail == null && System.nanoTime() < deadline) { Thread.sleep(20); idle() }
```

¿Por qué este bucle? `withContext(Dispatchers.IO)` usa un **hilo real**, y en Robolectric el hilo principal solo avanza cuando la prueba llama a `idle()`. La prueba alterna:

- `Thread.sleep(20)`: deja que el hilo de IO avance con el hash;
- `idle()`: deja que Main ejecute la reanudación de la corrutina.

Funciona, pero depende de tiempos. La forma habitual de probar corrutinas es la biblioteca **`kotlinx-coroutines-test`** (no está agregada al proyecto):

- `runTest { }` ejecuta la prueba con un reloj virtual;
- `Dispatchers.setMain(StandardTestDispatcher())` reemplaza Main por uno controlable;
- para controlar también IO, el ViewModel tendría que **recibir el dispatcher por constructor** (por ejemplo `class LoginViewModel(repo, io: CoroutineDispatcher = Dispatchers.IO)`) en lugar de escribir `Dispatchers.IO` dentro.

### 10.14 Errores comunes con corrutinas (lista de control)

- [ ] ¿Hay red o disco lento **fuera** de `withContext(Dispatchers.IO)`? → congela la app o lanza `NetworkOnMainThreadException`.
- [ ] ¿Se tocan vistas **dentro** de `withContext(Dispatchers.IO)`? → excepción por tocar la UI desde otro hilo.
- [ ] ¿Hay código escrito **después** de un `collect`? → nunca se ejecuta.
- [ ] ¿Se usa `GlobalScope.launch`? → la corrutina no tiene dueño y nunca se cancela. Usen `viewModelScope` o `lifecycleScope`.
- [ ] ¿Una lambda que vive en `viewModelScope` captura la Activity? → fuga de memoria; usen `applicationContext` (como en `PerfilScreen`).
- [ ] ¿Se publica un estado "igual" y se espera que la UI reaccione? → StateFlow no emitirá; ver `revision`/`messageId`.
- [ ] ¿Se recolecta con `lifecycleScope.launch { flow.collect {} }` **sin** `repeatOnLifecycle`? → sigue recolectando con la app en segundo plano.

---

## 11. Recorrido completo: marcar un paso de la lista

Para unir todo, esto es lo que ocurre cuando el estudiante marca un checkbox en "03 / Lista de avance":

1. **Vista** (`EtapaScreen.detail`). El `MaterialCheckBox` tiene un listener (lambda `{ _, checked -> ... }`) que llama a `vm.check(stage, i, checked)`.
2. **ViewModel** (`TutorViewModel.check`):
   - `editable(stage)` verifica rol y estado (un estudiante no puede editar un hito ya enviado);
   - `current.copy(checked = current.checked + index)` crea un `Progress` nuevo con un `Set` nuevo;
   - `store.save(stage, ...)` lo persiste.
3. **Datos** (`Repository.save`). Convierte el `Progress` a JSON y lo guarda en SharedPreferences. `prefs` es un getter (§4.5), así que escribe en el archivo **de la cuenta actual**.
4. **Estado.** `update { it.copy(errors = it.errors - "delivery") }` publica un estado sin el error de entrega (si lo había).
5. **De vuelta en la vista.** El listener actualiza el progreso al instante: `checklistProgress?.let { UiAnimations.progress(it, ...) }`. Si el estado cambió, el `collect` de `TutorScreenHost` también refresca `checklistLabel` y `deliveryError`. No hay `render()` completo, porque `revision` no cambió y así no se pierde la posición de desplazamiento.
6. **Más tarde,** al tocar "Marcar como enviado", `TutorViewModel.transition` llama a `FormValidator.transition`, que usa `containsAll(stage.steps.indices.toList())` para confirmar que **todos** los pasos estén marcados.

---

## 12. Notas para mejorar

Ninguna es urgente: el proyecto funciona y tiene pruebas. Son observaciones para cuando tengan tiempo o para entender mejor el código.

1. **Imports repetidos y sin usar.** Los archivos de pantallas (`InicioScreen.kt`, `GuiaScreen.kt`, `EtapaScreen.kt`, `AyudaScreen.kt`, `PerfilScreen.kt`, `RevisionScreen.kt`, `ViewComponents.kt`, `ScreenNavigation.kt`, `TutorScreenHost.kt`) comparten un bloque de unos 40 imports, la mayoría sin uso en cada archivo. No afecta el funcionamiento, pero dificulta ver de qué depende cada pantalla. En Android Studio: *Code → Optimize Imports* (Ctrl+Alt+O).
2. **Nombres completamente calificados.** Hay usos como `cl.esucar.tutor.data.repository.AuthRepository(context)` o `com.google.android.material.button.MaterialButton(this)` en medio del código. Un `import` los haría más legibles.
3. **`update { }` no es atómico.** `TutorViewModel.update` lee `ui` y luego asigna. Si dos hilos lo hicieran a la vez, uno podría pisar el cambio del otro. Hoy no pasa, porque todo ocurre en Main (§10.12). Existe una versión atómica en kotlinx: `import kotlinx.coroutines.flow.update` y luego `mutableState.update { it.copy(...) }`. Ojo: dentro de la clase, una llamada a `update { }` sin receptor sigue llamando al método privado, porque un miembro de la clase gana sobre una extensión.
4. **`@Synchronized` protege por instancia.** Se crean varios `AuthRepository(context)` (en `AppContainer`, en el getter de `Repository.prefs`, en `ContentSync`, en `Reminders`…). `@Synchronized` solo coordina llamadas sobre **el mismo objeto**. Hoy `register`/`login` se llaman solo desde la instancia de `AppContainer`, así que no hay problema; tenerlo en cuenta si eso cambia.
5. **`Repository.prefs` crea objetos en cada acceso.** El getter crea un `AuthRepository` y calcula un SHA-256 cada vez. Es intencional (§4.5) y barato para 6 etapas, pero conviene saber que ocurre.
6. **El truco de `content` en `GuiaScreen.fill`** (§5.7) es frágil: si alguien agrega un `return` o una excepción entre el cambio y la restauración, `content` quedaría apuntando a `stages`. Alternativa: que `stageCard` reciba `parent` como parámetro.
7. **`render()` reconstruye toda la vista.** Es simple y correcto, pero pierde la posición de desplazamiento y el foco. Por eso hay tanto cuidado con `revision` y `signature`. Si la app crece, Jetpack Compose resuelve esto de raíz (dibuja a partir del estado y solo actualiza lo que cambió).
8. **Pruebas de corrutinas.** Ver §10.13: `kotlinx-coroutines-test` y recibir el dispatcher por constructor eliminarían el bucle con `Thread.sleep`.
9. **Navegación por strings.** `"Inicio"`, `"Guía"`, `"Consultas"`, `"Ajustes"` se repiten como texto en varios archivos. Un `enum class Page` haría que un error de tipeo fuera un error de compilación, y permitiría un `when` exhaustivo en `render()` (§7).

---

## 13. Preguntas de repaso

Intenten responder antes de abrir la respuesta.

<details>
<summary><b>1.</b> ¿Por qué <code>Repository</code> usa <code>private val prefs get() = ...</code> y no <code>private val prefs = ...</code>?</summary>

Porque con `get()` se vuelve a calcular en cada acceso y siempre apunta al archivo de la **cuenta con sesión activa**. Sin `get()` se calcularía una sola vez al crear el `Repository` (en `AppContainer`), y al cambiar de cuenta se seguiría leyendo el archivo de la cuenta anterior.
</details>

<details>
<summary><b>2.</b> En <code>LoginViewModel.submit</code>, ¿en qué hilo se ejecuta <code>mutable.value = ...</code> (la última línea dentro de <code>launch</code>)? ¿Por qué importa?</summary>

En el **hilo principal**. `viewModelScope` usa Main por defecto, y al terminar `withContext(Dispatchers.IO)` la corrutina se reanuda en el hilo donde estaba. Importa porque ese cambio de estado termina actualizando vistas, y las vistas solo pueden tocarse desde Main.
</details>

<details>
<summary><b>3.</b> Si en <code>TutorScreenHost.onCreate</code> se recolectaran <code>auth.state</code> y <code>vm.state</code> uno después del otro dentro del mismo <code>repeatOnLifecycle</code>, ¿qué pasaría?</summary>

Solo funcionaría el primero. `collect` es una función suspend que **no termina** mientras el flujo siga activo (y un StateFlow nunca termina), así que la línea del segundo `collect` nunca se alcanzaría. Por eso hay dos `launch` separados.
</details>

<details>
<summary><b>4.</b> ¿Para qué sirve <code>messageId</code> en <code>TutorUiState</code>, si ya existe <code>message</code>?</summary>

StateFlow no emite si el nuevo estado es igual (`equals`) al actual. Si se muestra dos veces seguidas el mismo texto ("Nombre guardado"), el estado sería idéntico y no habría toast. Incrementar `messageId` hace que el estado sea distinto, y la Activity detecta "mensaje nuevo" comparando `messageId`, no el texto.
</details>

<details>
<summary><b>5.</b> ¿Por qué las propiedades de <code>TutorScreenHost</code> son <code>internal</code> y no <code>private</code>?</summary>

Porque las pantallas son **funciones de extensión** declaradas en otros archivos (`TutorScreenHost.home()`, etc.). Una extensión no puede acceder a miembros `private` de la clase que extiende; `internal` las hace visibles en todo el módulo.
</details>

<details>
<summary><b>6.</b> En <code>Rules.canChange</code>, el <code>when (role)</code> no tiene <code>else</code>. ¿Qué pasaría si se agrega <code>Role.ADMIN</code> al enum?</summary>

El código **dejaría de compilar**, porque el `when` usado como expresión ya no cubriría todos los casos. Eso obliga a decidir explícitamente qué puede hacer un administrador, en vez de caer en silencio en un `else` genérico.
</details>

<details>
<summary><b>7.</b> ¿Qué diferencia hay entre <code>apply</code> y <code>also</code>? Den un ejemplo del proyecto de cada uno.</summary>

Ambos devuelven el **mismo objeto**. En `apply` el objeto es `this` (implícito), y se usa para configurarlo: `TextView(this).apply { text = value; textSize = size }`. En `also` el objeto es `it`, y se usa para un efecto extra sin cortar la cadena: `ByteArray(16).also { SecureRandom().nextBytes(it) }`.
</details>

<details>
<summary><b>8.</b> ¿Por qué en <code>PerfilScreen</code> se pasa <code>applicationContext</code> a <code>ContentSync.update</code> en vez de la Activity?</summary>

Porque la lambda queda dentro de una corrutina de `viewModelScope`, que puede seguir viva después de que la Activity se destruya (por ejemplo, al girar la pantalla). Capturar la Activity la retendría en memoria (fuga). El `applicationContext` vive lo mismo que la app.
</details>

<details>
<summary><b>9.</b> ¿Qué devuelve <code>runCatching { LocalDate.parse("2026-02-30") }.isFailure</code> y dónde se usa esa idea?</summary>

`true`: el 30 de febrero no existe y `parse` lanza una excepción, que `runCatching` convierte en un `Result` fallido. Se usa en `FormValidator.validate` para `FieldKind.DATE`.
</details>

<details>
<summary><b>10.</b> ¿Por qué en <code>InicioScreen.home()</code> se escribe <code>val next = vm.next</code> antes del <code>if</code>?</summary>

Para que funcione el **smart cast**. `next` es `Stage?`. Al copiarlo a una variable local, después de `if (next == null)` el compilador sabe que en el `else` es `Stage`. Con `vm.next` (una propiedad con getter que podría devolver otra cosa en cada lectura) el compilador no lo permitiría.
</details>

---

## 14. Glosario y referencias

| Término | Significado corto |
|---|---|
| **Corrutina** | Bloque de código que puede pausarse sin bloquear su hilo y reanudarse después |
| **`suspend`** | Marca una función que puede pausar la corrutina que la llama |
| **Scope / ámbito** | Dueño de corrutinas; al cancelarse, cancela todas las suyas |
| **Dispatcher** | Decide en qué hilo(s) corre una corrutina (Main, IO, Default) |
| **`withContext`** | Ejecuta un bloque en otro dispatcher y vuelve con el resultado |
| **Flow / StateFlow** | Flujo de valores en el tiempo / flujo que siempre tiene un valor actual |
| **`collect`** | Recibir cada valor de un Flow (suspende mientras espera) |
| **Concurrencia estructurada** | Toda corrutina tiene un dueño y no puede quedar "huérfana" |
| **Smart cast** | El compilador deduce el tipo tras un `is` o una comprobación de null |
| **Función de extensión** | Método agregado a una clase existente desde fuera de ella |
| **Lambda final** | Pasar la última función-parámetro fuera de los paréntesis |
| **Data class** | Clase de datos con `equals`, `copy`, `toString` generados |
| **Backing property** | Par `private val _x: MutableX` + `val x: X` de solo lectura |
| **ANR** | "Application Not Responding": el hilo principal estuvo bloqueado demasiado tiempo |

**Para profundizar** (documentación oficial):

- Kotlin, tour básico: <https://kotlinlang.org/docs/kotlin-tour-welcome.html>
- Null safety: <https://kotlinlang.org/docs/null-safety.html>
- Funciones de alcance: <https://kotlinlang.org/docs/scope-functions.html>
- Funciones de extensión: <https://kotlinlang.org/docs/extensions.html>
- Corrutinas, guía oficial: <https://kotlinlang.org/docs/coroutines-guide.html>
- Corrutinas en Android: <https://developer.android.com/kotlin/coroutines>
- StateFlow en Android: <https://developer.android.com/kotlin/flow/stateflow-and-sharedflow>
- `repeatOnLifecycle`: <https://developer.android.com/topic/libraries/architecture/coroutines#restart>
- Probar corrutinas: <https://developer.android.com/kotlin/coroutines/test>

Documentación propia del proyecto: [`docs/ARQUITECTURA.md`](docs/ARQUITECTURA.md), [`docs/PRUEBAS.md`](docs/PRUEBAS.md), [`docs/LOGIN.md`](docs/LOGIN.md).
