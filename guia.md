# Guía de Kotlin para Android

Guía para quienes ya programan en otros lenguajes y están empezando con **Kotlin**. Se salta lo que funciona igual en todos lados (`if`, `for`, variables, funciones) y se concentra en lo que **Kotlin tiene y otros lenguajes no**, más las bibliotecas que se usan con Kotlin en Android: **corrutinas, Flow, Jetpack Compose, Room, DataStore, Hilt, Retrofit, WorkManager**.

Los ejemplos vienen de dos fuentes:

- **Código real de ESUCAR**: se indica el archivo y la función para que lo abran al lado.
- **`Ejemplo (no está en ESUCAR)`**: fragmentos cortos escritos para esta guía, cuando el proyecto no usa esa característica o no tiene un buen ejemplo.

> **Importante: qué usa y qué no usa ESUCAR.** La app está hecha con **Android Views** (vistas creadas desde código), **SharedPreferences**, `org.json` y `HttpsURLConnection`. **No usa Jetpack Compose ni Room.** Igual se explican en las secciones 14 y 15, porque son el estándar actual en Kotlin para Android, y siempre se compara con lo que hace ESUCAR en su lugar.

Los comentarios del código citan esta guía como `(guía §N)`. El contenido académico de `Catalog.kt` (etapas, plazos, FAQ) es provisional y no afecta a lo que aquí se explica.

---

## Índice

1. [Bibliotecas: las del proyecto y las del ecosistema](#1-bibliotecas-las-del-proyecto-y-las-del-ecosistema)
2. [Null safety](#2-null-safety)
3. [Clases: data, sealed, enum, object, value](#3-clases-data-sealed-enum-object-value)
4. [Propiedades y delegación](#4-propiedades-y-delegación)
5. [Funciones: lambdas, extensiones, receptores, inline](#5-funciones-lambdas-extensiones-receptores-inline)
6. [Funciones de alcance](#6-funciones-de-alcance)
7. [`when`, smart casts y el tipo `Nothing`](#7-when-smart-casts-y-el-tipo-nothing)
8. [Colecciones y secuencias](#8-colecciones-y-secuencias)
9. [Errores sin excepciones verificadas](#9-errores-sin-excepciones-verificadas)
10. [Genéricos: límites, varianza y reified](#10-genéricos-límites-varianza-y-reified)
11. [Anotaciones](#11-anotaciones)
12. [Corrutinas](#12-corrutinas)
13. [Flow, StateFlow y SharedFlow](#13-flow-stateflow-y-sharedflow)
14. [Jetpack Compose](#14-jetpack-compose)
15. [Room y DataStore](#15-room-y-datastore)
16. [Otras bibliotecas habituales](#16-otras-bibliotecas-habituales)
17. [Pruebas en Kotlin](#17-pruebas-en-kotlin)
18. [Notas sobre el código de ESUCAR](#18-notas-sobre-el-código-de-esucar)
19. [Preguntas de repaso](#19-preguntas-de-repaso)
20. [Glosario y referencias](#20-glosario-y-referencias)
- [Apéndice A: mapa del proyecto](#apéndice-a-mapa-del-proyecto)

### Chuleta: lo que ya conocen, escrito en Kotlin

| Concepto | Java / otros | Kotlin |
|---|---|---|
| Constante / variable | `final int x = 1;` / `int y = 2;` | `val x = 1` / `var y = 2` (tipo inferido) |
| Tipo | `String name` | `name: String` (el tipo va después) |
| Crear objeto | `new Progress(...)` | `Progress(...)` (no existe `new`) |
| Ternario | `c ? a : b` | `if (c) a else b` (`if` devuelve valor) |
| `switch` | `switch (x) { case ... }` | `when (x) { ... -> ... }` (§7) |
| `static` | `static void f()` | `object` o `companion object` (§3.4) |
| `void` | `void` | `Unit` |
| Interpolación | `"Hola " + name` | `"Hola $name"` / `"${obj.prop}"` |
| Rango | `for (i = 0; i < n; i++)` | `for (i in 0 until n)`, `1..10`, `lista.indices` |
| Herencia | `extends` / `implements` | `:` en ambos casos |
| Clases | abiertas por defecto | **cerradas** (`final`) por defecto; `open` para heredar |

---

## 1. Bibliotecas: las del proyecto y las del ecosistema

### 1.1 Qué usa ESUCAR (`app/build.gradle.kts`)

| Dependencia | Qué es | Dónde se ve |
|---|---|---|
| `kotlinx-coroutines-android` | Corrutinas y Flow (§12, §13). Biblioteca oficial de JetBrains | `LoginViewModel`, `TutorViewModel`, `TutorScreenHost` |
| `androidx.lifecycle:lifecycle-viewmodel-ktx` | `ViewModel` + `viewModelScope` | ambos ViewModels |
| `androidx.lifecycle:lifecycle-runtime-ktx` | `lifecycleScope` + `repeatOnLifecycle` | `TutorScreenHost.onCreate` |
| `androidx.activity:activity-ktx` | `ComponentActivity`, `registerForActivityResult`, `by viewModels()` | `TutorScreenHost` |
| `com.google.android.material:material` | Componentes Material 3 para **Views** | `MaterialButton`, `MaterialCardView`, … |
| `junit` | Pruebas unitarias | `app/src/test` |
| `robolectric` | Simula Android en la JVM para probar Activities sin emulador | `AuthIntegrationTest`, `AndroidIntegrationTest` |

**¿Qué significa `-ktx`?** Son las "Kotlin extensions" de una biblioteca de Android. Agregan funciones de extensión (§5.5), delegados (§4.4) e integración con corrutinas sobre una biblioteca escrita originalmente para Java. Por ejemplo, `viewModelScope` es una **propiedad de extensión** de `ViewModel` que viene en `lifecycle-viewmodel-ktx`.

### 1.2 El ecosistema habitual y su equivalente en ESUCAR

| Biblioteca común | Para qué | ESUCAR usa en su lugar | Sección |
|---|---|---|---|
| **Jetpack Compose** | UI declarativa en Kotlin | Views creadas por código + `render()` | §14 |
| **Room** | Base de datos SQLite con anotaciones | SharedPreferences + JSON | §15.1 |
| **DataStore** | Reemplazo moderno de SharedPreferences | SharedPreferences | §15.2 |
| **Hilt** | Inyección de dependencias con anotaciones | `AppContainer` (manual) | §16.1 |
| **Retrofit / Ktor** + **kotlinx.serialization** | Clientes HTTP y JSON ↔ clases | `HttpsURLConnection` + `org.json` | §16.2 |
| **WorkManager** | Trabajos en segundo plano garantizados | `JobScheduler` + `Thread` | §16.3 |
| **Navigation** | Navegación entre pantallas | páginas como `String` en `TutorUiState.page` | §16.4 |
| **kotlinx-coroutines-test** | Probar corrutinas con reloj virtual | bucle con `Thread.sleep` | §17 |

### 1.3 Plugins y procesadores de anotaciones (KSP)

En `build.gradle.kts` hay dos bloques:

```kotlin
plugins { id("com.android.application") }        // plugins: cambian cómo se compila
dependencies { implementation("grupo:artefacto:versión") }   // bibliotecas
```

Room, Hilt y Moshi **generan código** a partir de anotaciones (§11.4). Para eso necesitan un plugin extra, **KSP** (Kotlin Symbol Processing), y declarar su compilador con `ksp(...)` en vez de `implementation(...)`. Compose necesita el plugin del compilador de Compose. ESUCAR no usa ninguno de los dos.

---

## 2. Null safety

Es la característica más importante de Kotlin. **El tipo dice si algo puede ser `null`**, y el compilador obliga a manejarlo antes de ejecutar:

```kotlin
val a: String = "hola"    // nunca null
val b: String? = null     // el ? permite null
b.length                  // ERROR de compilación
b?.length                 // OK: Int? (null si b es null)
```

### Operadores

| Operador | Qué hace | En ESUCAR |
|---|---|---|
| `?.` | llama solo si no es null; si no, devuelve null | `task?.interrupt()` — `ContentSyncService.onStopJob` |
| `?:` (Elvis) | valor alternativo si es null | `ui.drafts[key] ?: fallback` — `TutorViewModel.draft` |
| `?: return` / `?: throw` | salir temprano si es null | `... ?: return Catalog.faqs` — `Repository.faqs` |
| `?.let { }` | ejecutar un bloque solo si no es null | `AuthValidator.email(s.email)?.let { errors["email"] = it }` — `LoginViewModel.submit` |
| `?.takeIf { }` | conservar el valor solo si cumple una condición | `AuthRepository.currentEmail` |
| `!!` | "no es null, confía en mí"; si lo es, lanza `NullPointerException` | `prefs.getString("name", "Estudiante")!!` — `Repository` |
| `as?` | cast seguro: null si no es de ese tipo | *Ejemplo:* `val b = view as? Button` |
| `.orEmpty()`, `.isNullOrBlank()` | utilidades para `String?` | `EtapaScreen`, `FormValidator` |

Cadena real, de `ViewComponents.focusFirstError`:

```kotlin
fields.entries.firstOrNull { vm.ui.errors.containsKey(it.key) }?.value?.editor?.requestFocus()
```

### `!!` y los "tipos de plataforma"

Lo que viene de Java (todo el SDK de Android) no trae información de nulabilidad confiable. `SharedPreferences.getString` está anotado como `String?`, aunque con un valor por defecto no nulo nunca devuelva null. Por eso `Repository` escribe `!!`. Regla: usen `!!` solo cuando **sepan algo que el compilador no puede saber**. Ante la duda, usen `?:`.

### Smart cast y por qué importa una variable local

```kotlin
// InicioScreen.kt — home()
val next = vm.next            // Stage?
if (next == null) card { ... }
else stageCard(next)          // aquí next ya es Stage
```

Tras comprobar `next == null`, el compilador "convierte" el tipo a `Stage` en el `else` (**smart cast**). Solo funciona con valores que no pueden cambiar entre la comprobación y el uso: variables locales `val` o propiedades `val` simples. `vm.next` es una propiedad con getter (§4.1) que podría devolver otra cosa en cada lectura, así que `if (vm.next != null) stageCard(vm.next)` **no compila**.

### Convención de ESUCAR

Los validadores (`AuthValidator`, `FormValidator`) devuelven `String?`: `null` significa válido, un texto es el mensaje de error.

---

## 3. Clases: data, sealed, enum, object, value

### 3.1 `data class`

```kotlin
// Domain.kt
data class Progress(val status: DeliveryStatus = DeliveryStatus.NOT_STARTED, val date: LocalDate,
    val notes: String = "", val feedback: String = "", val checked: Set<Int> = emptySet(), val attachment: String = "")
```

En una línea, Kotlin genera:

- `equals()`/`hashCode()` que comparan **todos** los campos;
- `toString()` legible;
- `copy(...)` para crear una copia cambiando solo algunos campos;
- `component1()`, `component2()`… para la **desestructuración**: `val (status, date) = progress`.

Como todos los campos son `val`, el objeto es **inmutable**. Para "modificarlo" se crea otro:

```kotlin
// TutorViewModel.check
store.save(stage, current.copy(checked = current.checked + index))
```

La inmutabilidad + `equals` generado es la base de cómo funciona `StateFlow` (§13.2) y de cómo Compose decide qué redibujar (§14).

### 3.2 `sealed class` / `sealed interface`

*No está en ESUCAR, pero es de lo más usado en Kotlin.* Una jerarquía **cerrada**: todas las subclases se declaran en el mismo paquete y módulo, y el compilador las conoce todas. Sirve para modelar "uno de estos casos, y nada más".

ESUCAR modela una carga con dos campos sueltos: `busy: Boolean` y `syncMessage: String`. Con `sealed` sería:

```kotlin
// Ejemplo (no está en ESUCAR)
sealed interface SyncState {
    data object Idle : SyncState
    data object Loading : SyncState
    data class Success(val message: String) : SyncState
    data class Error(val reason: String) : SyncState
}

fun texto(s: SyncState): String = when (s) {     // sin else: el compilador sabe que son 4
    SyncState.Idle -> "Sin actualizar"
    SyncState.Loading -> "Consultando contenidos…"
    is SyncState.Success -> s.message             // smart cast: s es Success
    is SyncState.Error -> "Falló: ${s.reason}"
}
```

Ventajas frente a `busy` + `message`:

- No pueden existir estados imposibles, como `busy = true` con un mensaje de error.
- Si agregan un caso, todo `when` que no lo trate **deja de compilar**.

`data object` es un singleton con `toString()` legible.

### 3.3 `enum class` con propiedades

```kotlin
// Domain.kt
enum class DeliveryStatus(val label: String) {
    NOT_STARTED("Por iniciar"), IN_PROGRESS("En desarrollo"), SUBMITTED("Enviado"), APPROVED("Aprobado")
}
```

- `SUBMITTED.label` → `"Enviado"`, `SUBMITTED.name` → `"SUBMITTED"`, `DeliveryStatus.valueOf("SUBMITTED")`.
- `DeliveryStatus.entries` es la lista de todos los valores.

**¿`enum` o `sealed`?** `enum` cuando todos los casos tienen **la misma forma** (estados de entrega). `sealed` cuando cada caso lleva **datos distintos** (`Success(message)` vs `Error(reason)`).

### 3.4 `object`, `companion object` y `const`

Kotlin **no tiene `static`**.

**`object` = singleton**, creado la primera vez que se usa. En ESUCAR: `Rules`, `FormValidator`, `AuthValidator`, `PasswordHasher`, `Catalog`, `ContentSync`, `Reminders`, `DeviceIntents`, `UiAnimations`, `TutorTheme`.

```kotlin
object Rules { fun overdue(progress: Progress, today: LocalDate) = ... }
Rules.overdue(p, LocalDate.now())
```

**`companion object`** = miembros "de la clase" dentro de una clase normal:

```kotlin
// ContentSyncService.kt
class ContentSyncService : JobService() {
    companion object { fun schedule(context: Context) { ... } }
}
ContentSyncService.schedule(this)
```

Un uso típico que ESUCAR no tiene es el **método fábrica**:

```kotlin
// Ejemplo (no está en ESUCAR)
class Email private constructor(val value: String) {       // constructor privado
    companion object {
        fun parse(raw: String): Email? = raw.trim().lowercase().takeIf { "@" in it }?.let(::Email)
    }
}
```

`::Email` es una **referencia a función** (aquí, al constructor).

**`const val`** (`Reminders.CHANNEL`): constante de compilación, solo para tipos primitivos y `String`, dentro de un `object`, un `companion` o a nivel de archivo.

**Expresión de objeto** (clase anónima), en `AppContainer`:

```kotlin
val viewModelFactory = object : ViewModelProvider.Factory { override fun <T : ViewModel> create(...): T { ... } }
```

### 3.5 `value class` y `typealias`

*No están en ESUCAR.* En ESUCAR los IDs de etapa son `String` (`"problema"`, `"marco"`). Nada impide pasar por error un correo donde va un ID.

```kotlin
// Ejemplo (no está en ESUCAR)
@JvmInline value class StageId(val value: String)

fun progressOf(id: StageId) { ... }
progressOf(StageId("marco"))      // OK
progressOf("marco")               // ERROR: String no es StageId
```

Una `value class` da **seguridad de tipo sin costo**: al compilar se reemplaza por el `String` de adentro.

`typealias` solo da **otro nombre** a un tipo existente, sin seguridad extra:

```kotlin
typealias Drafts = Map<String, String>    // TutorUiState.drafts podría declararse como Drafts
```

### 3.6 Interfaces con propiedades y "fakes"

```kotlin
// TutorStore.kt
interface TutorStore {
    var role: Role          // la implementación debe dar get y set
    val syncTime: String    // solo get
    fun progress(stage: Stage): Progress
}
```

`Repository` la implementa con SharedPreferences. `MemoryStore` (en `TutorViewModelTest.kt`) la implementa con mapas en memoria. `TutorViewModel` recibe un `TutorStore` y no sabe cuál es, lo que permite probarlo sin Android.

Las interfaces de Kotlin pueden tener **métodos con implementación por defecto**:

```kotlin
// Ejemplo
interface Saludo { val nombre: String; fun saludar() = "Hola, $nombre" }
```

Una **`fun interface`** tiene un solo método y se puede crear con una lambda:

```kotlin
// Ejemplo
fun interface Validador { fun validar(texto: String): String? }
val noVacio = Validador { if (it.isBlank()) "Obligatorio" else null }
```

### 3.7 Herencia, constructores y visibilidad

```kotlin
open class TutorScreenHost : ComponentActivity()      // open: se puede heredar
class MainActivity : TutorScreenHost()                // : hereda y llama al constructor
```

- Las clases y los métodos son **`final` por defecto**. `open` habilita heredar o sobrescribir, y `override` es obligatorio.
- `abstract class` / `abstract fun`: igual que en Java.

**Constructor primario** (en la cabecera) y `init`:

```kotlin
class AuthRepository(private val context: Context)    // parámetro + propiedad privada a la vez
class AppContainer(context: Context)                   // sin val: solo parámetro
class ValidatedField(context: Context, ..., private val guidance: String) : LinearLayout(context) {
    init { orientation = VERTICAL; ... }               // cuerpo del constructor
}
```

**Constructores secundarios** (`constructor(...) : this(...)`) existen, pero casi no se usan, porque los parámetros por defecto los reemplazan (§5.4).

**Visibilidad:** `public` (por defecto), `private`, `protected` e **`internal`** (visible en todo el módulo de Gradle). Casi todo en `TutorScreenHost` es `internal` por las funciones de extensión (§5.5).

---

## 4. Propiedades y delegación

En Kotlin no se escriben getters ni setters a mano: una **propiedad** ya los tiene. Además, los getters y setters de Java se ven como propiedades: `textView.text = "x"` llama a `setText("x")`.

### 4.1 `get()`, `set()` y `field`

```kotlin
val a = calcular()          // se calcula UNA vez y se guarda
val b get() = calcular()    // NO se guarda: se recalcula en CADA lectura
```

En ESUCAR esto es parte del diseño:

```kotlin
// Repository.kt
private val prefs get() = context.getSharedPreferences(fixedDataFile ?: AuthRepository(context).dataFile, Context.MODE_PRIVATE)
```

Cada lectura de `prefs` pregunta cuál es la cuenta con sesión activa. Si cambia la sesión, el mismo `Repository` (creado una vez en `AppContainer`) pasa a leer el archivo de la otra cuenta. Sin `get()` se quedaría con el primero.

Con `get` y `set` personalizados:

```kotlin
// Repository.kt
override var role: Role
    get() = Role.valueOf(prefs.getString("role", Role.STUDENT.name)!!)
    set(value) { prefs.edit().putString("role", value.name).apply() }
```

`store.role = Role.TEACHER` **parece** una asignación, pero escribe en disco.

**`field`** es el "campo de respaldo": la variable real donde se guarda el valor cuando el accesor necesita guardar algo. ESUCAR no lo usa, porque sus propiedades leen del disco.

```kotlin
// Ejemplo (no está en ESUCAR)
var nombre: String = ""
    set(value) { field = value.trim() }    // guarda el valor ya limpio
    // escribir `nombre = value` aquí dentro sería recursión infinita
```

`private set` deja la propiedad pública para leer y privada para escribir: `var contador = 0; private set`.

### 4.2 `lateinit var`

```kotlin
// TutorScreenHost.kt
internal lateinit var vm: TutorViewModel     // se asigna en onCreate
```

Para propiedades que no pueden crearse en el constructor, pero sí antes de usarse. Evita declararla `TutorViewModel?`. Leerla antes de asignarla lanza `UninitializedPropertyAccessException`. Con `::vm.isInitialized` se puede preguntar si ya se asignó. No sirve para tipos primitivos (`Int`, `Boolean`).

### 4.3 `by lazy`

```kotlin
// TutorApp.kt / AppContainer.kt
val container: AppContainer by lazy { AppContainer(this) }
val authRepository by lazy { AuthRepository(context.applicationContext) }
```

Calcula la primera vez que se lee, guarda el resultado y lo reutiliza. Es seguro entre hilos por defecto. Diferencia con §4.1: `get()` recalcula siempre; `lazy` calcula una vez, pero tarde.

### 4.4 Delegados: la palabra `by`

`by` significa "otro objeto se encarga de leer y escribir esta propiedad". `lazy` es uno; hay más:

```kotlin
// Ejemplo (no está en ESUCAR)
import kotlin.properties.Delegates

var nombre: String by Delegates.observable("") { _, viejo, nuevo -> println("$viejo → $nuevo") }

class Config(map: Map<String, Any?>) { val url: String by map }   // lee map["url"]
```

**`by viewModels()`** (de `activity-ktx`, que ESUCAR **ya tiene**): la forma habitual de obtener un ViewModel. ESUCAR lo hace a mano:

```kotlin
// TutorScreenHost.onCreate (ESUCAR, actual)
vm = ViewModelProvider(this, (application as TutorApp).container.viewModelFactory)[TutorViewModel::class.java]

// Equivalente idiomático, Ejemplo (no está en ESUCAR):
private val vm: TutorViewModel by viewModels { (application as TutorApp).container.viewModelFactory }
```

`viewModels` combina varias ideas de esta guía: es una función de extensión (§5.5), `inline` con `reified` (§5.9, que deduce `TutorViewModel` del tipo declarado) y un delegado `lazy`. Así el ViewModel se crea al primer uso, después de `onCreate`. En Compose, `var x by remember { mutableStateOf(0) }` también es un delegado (§14.3).

Delegación de **interfaces** (sin equivalente en Java):

```kotlin
// Ejemplo: implementa TutorStore delegando todo en `real`, salvo lo que se sobrescribe
class LoggingStore(private val real: TutorStore) : TutorStore by real {
    override fun save(stage: Stage, progress: Progress) { println("guardando ${stage.id}"); real.save(stage, progress) }
}
```

---

## 5. Funciones: lambdas, extensiones, receptores, inline

### 5.1 Lambdas, `it`, `_` y lambda final

```kotlin
{ uri -> vm.attach(stage, uri.toString()) }    // con nombre
{ "%02x".format(it) }                           // un parámetro: `it`
{ _, shown -> ... }                             // `_`: parámetro ignorado
```

**Lambda final:** si el último parámetro es una función, la lambda va fuera de los paréntesis. Si es el único parámetro, los paréntesis desaparecen:

```kotlin
button(box, "Guardar nombre") { if (!vm.saveName()) focusFirstError() }
stages.count { progress(it).status == DeliveryStatus.APPROVED }
```

Gracias a esto, `launch { }`, `apply { }`, `card { }`, `collect { }` o `Column { }` en Compose **parecen** sintaxis del lenguaje, pero son funciones normales. La lambda devuelve su **última expresión**, sin `return`.

**Referencias a función:** `::Email`, `String::trim`, `lista.map(String::uppercase)`.

### 5.2 Tipos función y funciones de orden superior

| Tipo | Significado | En ESUCAR |
|---|---|---|
| `() -> Unit` | sin parámetros ni resultado | `button(..., action: () -> Unit)` |
| `(String) -> Unit` | recibe un String | `watch(edit, action)` |
| `() -> String` | devuelve un String | `TutorViewModel.synchronize(download)` |
| `(TutorUiState) -> TutorUiState` | transforma un estado | `TutorViewModel.update(transform)` |
| `(LinearLayout) -> Unit` | recibe un contenedor | `card(..., block)` |
| `T.() -> Unit` | **lambda con receptor** | §5.8 |

```kotlin
// TutorViewModel.kt
private fun update(transform: (TutorUiState) -> TutorUiState) { mutableState.value = transform(ui) }
update { it.copy(course = course) }
```

### 5.3 Funciones locales

```kotlin
// AyudaScreen.kt — faqs()
fun fill() { results.removeAllViews(); ... }   // existe solo dentro de faqs() y ve sus variables
fill()
watch(search) { vm.setQuery(it); fill() }
```

### 5.4 Parámetros por defecto, con nombre y `vararg`

```kotlin
// ViewComponents.kt
internal fun TutorScreenHost.label(value: String, size: Float = 16f, color: Int = ink, bold: Boolean = false)
label("Hola", bold = true)          // salta `size` y `color` nombrando `bold`
```

Reemplazan la sobrecarga de métodos. Desde Java no se ven, salvo que se use `@JvmOverloads` (§11.2).

`vararg`, cantidad variable de argumentos. *Ejemplo:* `fun total(vararg n: Int) = n.sum()` se llama como `total(1, 2, 3)`. `listOf(...)` lo usa.

### 5.5 Funciones (y propiedades) de extensión

Agregan métodos a una clase **sin modificarla ni heredar de ella**:

```kotlin
// Ejemplo
fun String.gritar() = uppercase() + "!"          // "hola".gritar() == "HOLA!"
val String.palabras: Int get() = split(" ").size  // propiedad de extensión
```

**Es la arquitectura de las pantallas de ESUCAR.** Cada pantalla es una extensión de la Activity:

```kotlin
// InicioScreen.kt
internal fun TutorScreenHost.home() {
    addText(content, "Hola, ${vm.name}", 28f, ink, true)    // this = la Activity
}
```

Reglas:

1. Una extensión **no ve miembros `private`**: técnicamente es una función estática que recibe el objeto como parámetro. Por eso `TutorScreenHost` usa `internal`.
2. Se resuelven **al compilar**, según el tipo declarado. No hay polimorfismo.
3. Si una clase tiene un método con el mismo nombre que una extensión, **gana el método**.

Media biblioteca estándar son extensiones: `String.trim()`, `List.filter()`, `viewModelScope`, `lifecycleScope`.

### 5.6 `this` con etiqueta

```kotlin
// AyudaScreen.kt
val spinner = Spinner(this).apply {
    adapter = ArrayAdapter(this@faqs, ...)    // dentro de apply, this = Spinner; this@faqs = la Activity
}
```

La etiqueta es el nombre de la función de extensión (`this@faqs`) o de la clase (`this@TutorScreenHost`, dentro de un `collect`, donde `this` es el `CoroutineScope`).

### 5.7 Los valores por defecto se evalúan en cada llamada

```kotlin
internal fun TutorScreenHost.card(parent: LinearLayout = content, ...)
```

`= content` se evalúa **en cada llamada**, con el valor actual de `content`. `GuiaScreen.fill` lo aprovecha cambiando `content` temporalmente para que `stageCard` (que llama a `card { }` sin `parent`) dibuje dentro de otra columna. Funciona, pero es frágil (§18).

### 5.8 Lambdas con receptor y DSL

Un tipo `T.() -> Unit` es una lambda **dentro de la cual `this` es un `T`**. Es lo que hace funcionar `apply`, `buildString`, los bloques de Gradle y Compose.

```kotlin
// Ejemplo: cómo está escrito apply (simplificado)
inline fun <T> T.apply(block: T.() -> Unit): T { block(); return this }

TextView(ctx).apply { text = "Hola"; textSize = 16f }   // dentro, this = el TextView
```

Con esto se construyen **DSL** (mini-lenguajes):

```kotlin
// Ejemplo (no está en ESUCAR): un "card" estilo DSL
class CardBuilder { val lineas = mutableListOf<String>(); fun linea(t: String) { lineas += t } }
fun tarjeta(block: CardBuilder.() -> Unit): List<String> = CardBuilder().apply(block).lineas

val t = tarjeta { linea("Marco teórico"); linea("Entrega: 15/12") }

val s = buildString { append("Hola, "); append("Ana") }    // de la biblioteca estándar
val l = buildList { add(1); if (true) add(2) }
```

`build.gradle.kts` es un DSL de este tipo: `android { defaultConfig { minSdk = 26 } }` son lambdas con receptor anidadas.

### 5.9 `inline`, `reified` y `crossinline`

Las funciones `inline` copian su cuerpo, y el de la lambda, en el lugar donde se llaman. Eso permite dos cosas:

- **`return` dentro de la lambda** sale de la función que la contiene (*non-local return*). Por eso funciona un `return` dentro de un `forEach`.
- **`reified`**: conservar el tipo genérico en ejecución. Normalmente se borra (*type erasure*).

```kotlin
// ESUCAR, actual
startActivity(Intent(this, MainActivity::class.java))

// Ejemplo (no está en ESUCAR)
inline fun <reified A : Activity> Context.abrir() = startActivity(Intent(this, A::class.java))
abrir<MainActivity>()

lista.filterIsInstance<Button>()          // de la biblioteca estándar, usa reified
```

`AuthIntegrationTest` usa `filterIsInstance<Button>()` justamente así. `noinline` y `crossinline` controlan qué lambdas no se copian o no pueden hacer `return`. Aparecen en la firma de `viewModels`.

### 5.10 `infix` y `operator`

```kotlin
// ESUCAR: `to` es una función infija de la biblioteca estándar
errors + (key to error)                         // equivale a key.to(error) → Pair

// Ejemplo
infix fun Int.entre(r: IntRange) = this in r    // 5 entre 1..10
```

**Sobrecarga de operadores**: una función marcada `operator` con un nombre fijo:

| Se escribe | Llama a | En ESUCAR |
|---|---|---|
| `a + b`, `a - b` | `plus`, `minus` | `it.errors - key`, `current.checked + index` |
| `a[i]` | `get` | `ViewModelProvider(...)[TutorViewModel::class.java]`, `ui.drafts[key]` |
| `a[i] = v` | `set` | `errors["email"] = it` |
| `x in c` | `contains` | `key in state.touched` |
| `a < b` | `compareTo` | `progress.date < today` (LocalDate) |
| `val (a, b) = x` | `component1`, `component2` | `forEach { (key, field) -> }` |
| `x()` | `invoke` | `action()`, `block(box)` |

```kotlin
// Ejemplo
data class Puntaje(val v: Int) { operator fun plus(o: Puntaje) = Puntaje(v + o.v) }
Puntaje(3) + Puntaje(4)      // Puntaje(v=7)
```

### 5.11 SAM: lambdas en lugar de interfaces de Java

Si una interfaz de Java tiene **un solo método abstracto**, Kotlin acepta una lambda:

```kotlin
setOnClickListener { action() }                  // View.OnClickListener
```

Si tiene **varios** métodos, hace falta un `object :`, como `TextWatcher` en `ViewComponents.watch` o `OnItemSelectedListener` en `GuiaScreen`.

---

## 6. Funciones de alcance

Cinco funciones que ejecutan un bloque sobre un objeto. Se diferencian en **cómo se llama el objeto dentro** y en **qué devuelven**:

| Función | Objeto dentro | Devuelve | Uso típico | En ESUCAR |
|---|---|---|---|---|
| `apply` | `this` | el objeto | configurar al crear | `TextView(this).apply { text = value }` — `label()` |
| `also` | `it` | el objeto | efecto extra sin cortar la cadena | `ByteArray(16).also { SecureRandom().nextBytes(it) }` — `PasswordHasher.hash` |
| `let` | `it` | resultado del bloque | trabajar con un nullable (`?.let`) | `record?.let { JSONObject(it).getString("hash") }` — `AuthRepository.login` |
| `run` | `this` | resultado del bloque | calcular algo usando el objeto | *Ejemplo:* `val ok = prefs.run { contains("a") && contains("b") }` |
| `with(x)` | `this` | resultado del bloque | varias llamadas sobre `x` (no es extensión) | *Ejemplo:* `with(binding) { titulo.text = "x"; boton.isEnabled = true }` |

Más dos utilidades: `takeIf { }` / `takeUnless { }` (devuelven el objeto o null) y `use { }` (cierra el recurso; equivale a try-with-resources), en `ContentSync.update`.

Regla mental: **¿quieren el mismo objeto?** `apply` o `also`. **¿Quieren un resultado?** `let`, `run` o `with`.

---

## 7. `when`, smart casts y el tipo `Nothing`

`when` es una expresión: devuelve un valor. Sobre un **enum** o una **clase `sealed`**, si cubre todos los casos no necesita `else`, y el compilador avisa si falta uno:

```kotlin
// Domain.kt — Rules.canChange
fun canChange(role: Role, from: DeliveryStatus, to: DeliveryStatus, complete: Boolean): Boolean = when (role) {
    Role.STUDENT -> (from == DeliveryStatus.NOT_STARTED && to == DeliveryStatus.IN_PROGRESS) ||
        (from == DeliveryStatus.IN_PROGRESS && to == DeliveryStatus.SUBMITTED && complete)
    Role.TEACHER -> from == DeliveryStatus.SUBMITTED && (to == DeliveryStatus.APPROVED || to == DeliveryStatus.IN_PROGRESS)
}
```

Si se agrega `Role.ADMIN`, esto deja de compilar hasta que se decida qué puede hacer. Eviten `else` cuando quieran esa protección.

Otras formas:

```kotlin
when { cond1 -> a; cond2 -> b; else -> c }          // sin argumento = if/else if (FormValidator)
when (v) { is String -> ...; is Boolean -> ... }    // por tipo, con smart cast (AuthRepository.register)
when (val s = state.value) { ... }                  // Ejemplo: declara s solo para el when
```

**`Nothing`** es el tipo de algo que **nunca termina normalmente**: `throw`, `error("...")`, `TODO()`. Como `Nothing` es subtipo de todo, encaja en cualquier lugar:

```kotlin
// Ejemplo
val hash = record?.getString("hash") ?: error("Cuenta inexistente")   // hash es String, no String?
fun pendiente(): Int = TODO("Implementar en la próxima entrega")       // compila; lanza NotImplementedError si se ejecuta
```

---

## 8. Colecciones y secuencias

### Solo lectura vs. mutables

`listOf`, `setOf` y `mapOf` crean colecciones **de solo lectura** (sin `add`). Para modificar: `mutableListOf`, `mutableMapOf`… ESUCAR usa las de solo lectura en los estados y las mutables para registros internos (`fields`, `authFields`).

`+` y `-` crean colecciones **nuevas**: `it.errors - key`, `it.errors + (key to error)`, `it.touched + key`, `Catalog.faqs + decodeFaqs(raw)`.

### Operaciones funcionales (las de ESUCAR)

`map`, `filter`, `count { }`, `any { }`, `find { }`, `firstOrNull { }`, `minByOrNull { }`, `distinct()`, `forEachIndexed`, `associateWith`, `joinToString`, `chunked`, `getOrPut`, `containsAll`, `filterIsInstance<T>()`.

```kotlin
// TutorViewModel.next — "de las etapas no aprobadas, la de fecha más cercana, o null"
stages.filter { progress(it).status != DeliveryStatus.APPROVED }.minByOrNull { progress(it).date }
```

Otras muy usadas: `groupBy`, `partition`, `sortedBy`, `sumOf`, `flatMap`, `zip`, `windowed`, `mapNotNull`.

```kotlin
// Ejemplo con el modelo de ESUCAR
val porCategoria: Map<String, List<Faq>> = Catalog.faqs.groupBy { it.category }
val (curso1, otros) = Catalog.stages.partition { it.course == 1 }
```

### Secuencias (`Sequence`)

Las operaciones sobre `List` son **ansiosas**: cada paso crea una lista intermedia completa. Una `Sequence` es **perezosa**: procesa elemento por elemento y se detiene en cuanto puede.

```kotlin
// Ejemplo
val primera = Catalog.faqs.asSequence()
    .filter { "cita" in it.answer }
    .map { it.question }
    .first()            // se detiene en la primera coincidencia; con List filtraría todo
```

Úsenla con colecciones grandes o cadenas largas de operaciones. Para 15 FAQ no hace diferencia.

---

## 9. Errores sin excepciones verificadas

Kotlin **no tiene excepciones verificadas**: no existe `throws` obligatorio y nadie los fuerza a escribir `try/catch`. Hay que decidir conscientemente dónde capturar. ESUCAR **lanza en la capa de datos y captura en el ViewModel**.

| Función | Si falla lanza | Para |
|---|---|---|
| `require(cond) { msg }` | `IllegalArgumentException` | argumentos inválidos (`AuthRepository.login`) |
| `check(cond) { msg }` | `IllegalStateException` | estado inválido (`check(commit())`) |
| `error(msg)` | `IllegalStateException` | situación imposible; devuelve `Nothing` (§7) |
| `requireNotNull(x)` / `checkNotNull(x)` | ídem | asegurar no-null y obtener el tipo no nulo |

`try` también es una expresión (`PasswordHasher.derive`): `val n = try { s.toInt() } catch (e: NumberFormatException) { 0 }`.

**`runCatching` y `Result`** convierten una excepción en un valor:

```kotlin
// LoginViewModel.submit
val result = withContext(Dispatchers.IO) { runCatching { repository.login(s.email, s.password) } }
if (result.isSuccess) ... else result.exceptionOrNull()?.message
```

Métodos usados en ESUCAR: `isSuccess`/`isFailure`, `exceptionOrNull()`, `getOrDefault(x)` (`PasswordHasher.verify`), `getOrElse { }` (`TutorViewModel.synchronize`). Otros: `getOrNull()`, `onSuccess { }`, `onFailure { }`, `map { }`, `fold(onSuccess, onFailure)`.

> Cuidado: `runCatching` atrapa **todo**, incluida la `CancellationException` de las corrutinas (§12.9).

---

## 10. Genéricos: límites, varianza y reified

**Límite superior**, en `AppContainer`:

```kotlin
override fun <T : ViewModel> create(modelClass: Class<T>): T     // T debe ser ViewModel o subclase
```

**Proyección estrella `*`**, en `GuiaScreen`: `onItemSelected(parent: AdapterView<*>?, ...)` significa "un `AdapterView` de algún tipo que no me importa". Es el equivalente de `AdapterView<?>` en Java.

**Varianza: `out` e `in`.** Controla si `Caja<Hijo>` puede usarse donde se espera `Caja<Padre>`:

- `out T` (**productor**): solo devuelve `T`. `List<out E>` de Kotlin es así, y por eso un `List<Button>` puede pasarse donde se pide `List<View>`.
- `in T` (**consumidor**): solo recibe `T`. `Comparable<in T>` es así.

```kotlin
// Ejemplo
interface Fuente<out T> { fun siguiente(): T }       // solo produce
interface Destino<in T> { fun enviar(x: T) }         // solo consume

val fuenteBotones: Fuente<Button> = ...
val fuenteVistas: Fuente<View> = fuenteBotones       // OK gracias a `out`
```

En Java esto se escribe en cada uso (`? extends`, `? super`). En Kotlin se declara una vez en la clase. **`reified`** está en §5.9.

---

## 11. Anotaciones

Una anotación (`@Algo`) es **información extra para el compilador, una herramienta o una biblioteca**. No cambia la lógica por sí misma.

### 11.1 Las que aparecen en ESUCAR

| Anotación | Dónde | Qué hace |
|---|---|---|
| `@Synchronized` | `AuthRepository.register` / `login` | solo un hilo a la vez ejecuta el método en esa instancia (`synchronized` de Java) |
| `@Suppress("UNCHECKED_CAST")` | `AppContainer` | silencia una advertencia concreta del compilador |
| `@Suppress("DEPRECATION")` | `ScreenNavigation.render` | permite usar una API obsoleta para Android < 11 sin advertencia |
| `@Test`, `@Before` | `app/src/test` | JUnit: método de prueba / se ejecuta antes de cada prueba |
| `@RunWith(RobolectricTestRunner::class)` | pruebas de integración | indica a JUnit qué "motor" ejecuta la clase |
| `@Config(sdk = [35])` | pruebas de integración | Robolectric simula Android API 35. `[35]` es un literal de arreglo, válido solo en anotaciones |
| `@JvmInline` | — (§3.5) | obligatorio en las `value class` |

### 11.2 Interoperabilidad con Java

Kotlin compila a bytecode de Java. Estas anotaciones ajustan cómo se ve el código Kotlin **desde Java** (y desde partes de Android que son Java):

```kotlin
// Ejemplos (no están en ESUCAR)
class Ajustes {
    companion object {
        @JvmStatic fun crear() = Ajustes()          // en Java: Ajustes.crear() en vez de Ajustes.Companion.crear()
        @JvmField val VERSION = 3                   // campo público, sin getter
    }
}

// Vistas personalizadas: Android llama a los constructores Java (Context), (Context, AttributeSet), ...
class MiCampo @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyle: Int = 0
) : LinearLayout(context, attrs, defStyle)          // genera las 3 sobrecargas a partir de los defaults

@Throws(IOException::class) fun leer(): String = ... // declara la excepción para quien llame desde Java
@Volatile var activo = true                          // lecturas/escrituras visibles entre hilos de inmediato
```

`ValidatedField` es una vista personalizada creada solo desde código. Si algún día se usara en un XML de layout, necesitaría ese constructor con `@JvmOverloads`.

Fíjense en `@JvmOverloads constructor(...)`: para anotar el constructor primario hay que escribir la palabra `constructor`. Lo mismo pasa con `@Inject constructor` en Hilt (§16.1).

### 11.3 Otras habituales

```kotlin
@Deprecated("Usa saveName()", ReplaceWith("saveName()"))   // el IDE ofrece reemplazar automáticamente
fun guardarNombre() = saveName()

@OptIn(FlowPreview::class)        // aceptar una API marcada como experimental (debounce, §13.5)
```

**Destinos de uso (*use-site targets*).** Una propiedad de Kotlin es a la vez campo, getter, setter y parámetro del constructor. A veces hay que decir a cuál va la anotación:

```kotlin
// Ejemplo
class Usuario(@field:SerializedName("nombre") val name: String)   // al campo de Java (Gson)
class Pantalla { @get:StringRes val titulo: Int = R.string.app_name }   // al getter
```

### 11.4 Anotaciones que generan código: KSP y kapt

Room (`@Entity`, `@Dao`), Hilt (`@Inject`, `@HiltViewModel`) y Moshi leen las anotaciones **al compilar** y **escriben clases nuevas**. Por ejemplo, para un `@Dao` Room genera `ProgressDao_Impl` con el SQL ya implementado. El procesador moderno se llama **KSP**; **kapt** es el antiguo, más lento. Por eso esas bibliotecas piden un plugin y una línea `ksp("...:compiler:...")` en Gradle.

---

## 12. Corrutinas

La parte más difícil y más importante. Vamos con calma, con el código de ESUCAR.

### 12.1 El problema: el hilo principal

Android dibuja y atiende toques en **un solo hilo** (Main). Si se bloquea, la app se congela; tras unos segundos aparece "La aplicación no responde" (**ANR**). Acceder a la red desde ahí lanza `NetworkOnMainThreadException`.

ESUCAR tiene dos operaciones lentas:

1. **Login/registro.** `PasswordHasher` usa PBKDF2 con **120.000 iteraciones** (lento a propósito, contra la fuerza bruta).
2. **Actualizar FAQ.** `ContentSync.update` descarga un JSON por HTTPS.

Deben ejecutarse **fuera** de Main, y su resultado debe volver **a** Main, porque solo Main puede tocar las vistas.

### 12.2 Qué es una corrutina y qué es `suspend`

Una **corrutina** es código que puede **pausarse sin bloquear el hilo** y reanudarse después, incluso en otro hilo. Son muy livianas: miles de corrutinas comparten unos pocos hilos.

Analogía: el mesero (Main) lleva el pedido a la cocina (IO) y **no se queda parado esperando**; atiende otras mesas (dibujar, toques). Cuando el plato está listo, vuelve y sigue donde iba.

- **Bloquear** (`Thread.sleep`, lectura de red normal) = el mesero se queda parado en la cocina.
- **Suspender** = el mesero anota dónde iba y se va a hacer otra cosa.

Una **función `suspend`** puede pausar la corrutina que la llama. Solo se puede llamar desde otra función `suspend` o desde una corrutina. ESUCAR no declara las suyas; usa `withContext` y `collect`. Así se vería una propia:

```kotlin
// Ejemplo (no está en ESUCAR): envolver el login bloqueante en una función suspend
suspend fun AuthRepository.loginSeguro(email: String, password: String): Result<Unit> =
    withContext(Dispatchers.IO) { runCatching { login(email, password) } }

// en el ViewModel, el código queda secuencial:
viewModelScope.launch {
    val r = repository.loginSeguro(s.email, s.password)   // suspende aquí, no bloquea
    mutable.value = if (r.isSuccess) ... else ...
}
```

Una función `suspend` bien escrita es **segura de llamar desde Main** (*main-safe*): ella misma se encarga de cambiar de hilo.

`delay(ms)` es la versión suspendida de `Thread.sleep`: espera sin bloquear.

### 12.3 Ámbitos (scopes) y concurrencia estructurada

Toda corrutina se lanza **dentro de un ámbito** (`CoroutineScope`). Si el ámbito se cancela, se cancelan todas sus corrutinas, y ninguna queda "huérfana". Esto se llama **concurrencia estructurada**.

| Ámbito | Biblioteca | Se cancela cuando… | Hilo por defecto | En ESUCAR |
|---|---|---|---|---|
| `viewModelScope` | `lifecycle-viewmodel-ktx` | se destruye el ViewModel (**no** al girar la pantalla) | Main | `LoginViewModel.submit`, `TutorViewModel.synchronize` |
| `lifecycleScope` | `lifecycle-runtime-ktx` | se destruye la Activity (sí al girar) | Main | `TutorScreenHost.onCreate` |
| `rememberCoroutineScope()` | Compose | el composable sale de pantalla | Main | — (§14.6) |
| `GlobalScope` | coroutines | **nunca** | — | evitarlo |

Regla: el **trabajo** va en `viewModelScope` (sobrevive a girar); la **observación** va en `lifecycleScope` (atada a las vistas).

### 12.4 `launch` y `async`

```kotlin
viewModelScope.launch { ... }   // "dispara y olvida": devuelve un Job, no un resultado
```

`launch` programa la corrutina y **retorna enseguida**. Por eso `auth.submit()` termina al instante y la interfaz sigue respondiendo.

`async` devuelve un `Deferred<T>`, una promesa de resultado que se espera con `await()`. Sirve para hacer cosas **en paralelo**:

```kotlin
// Ejemplo (no está en ESUCAR): descargar dos fuentes a la vez
suspend fun cargarTodo(): List<Faq> = coroutineScope {
    val a = async(Dispatchers.IO) { descargar(urlA) }
    val b = async(Dispatchers.IO) { descargar(urlB) }
    a.await() + b.await()            // tarda lo que la más lenta, no la suma
}
```

`coroutineScope { }` crea un sub-ámbito que **espera a todos sus hijos**. Si uno falla, cancela a los demás y relanza el error. Así se respeta la concurrencia estructurada dentro de una función `suspend`.

### 12.5 Dispatchers y `withContext`

| Dispatcher | Para |
|---|---|
| `Dispatchers.Main` | tocar vistas y estado de UI (por defecto en `viewModelScope`/`lifecycleScope`) |
| `Dispatchers.IO` | esperar disco o red (`withContext(Dispatchers.IO)` en ESUCAR) |
| `Dispatchers.Default` | cálculo intensivo de CPU |

> Estrictamente, PBKDF2 es CPU (`Default`). Pero `login`/`register` también escriben en disco, y `IO` funciona bien para ambas cosas.

`withContext(d) { bloque }`: **suspende**, ejecuta el bloque en `d` y **reanuda** en el hilo original con el resultado. Gracias a esto, el código asíncrono se lee de arriba hacia abajo, sin callbacks.

### 12.6 Recorrido: `LoginViewModel.submit`

```kotlin
fun submit() {
    val s = state.value; if (s.busy) return                                  // (1)
    ... validar ...                                                          // (2)
    mutable.value = s.copy(busy = true, errors = emptyMap(), message = "")   // (3)
    viewModelScope.launch {                                                  // (4)
        val result = withContext(Dispatchers.IO) {                           // (5)
            runCatching { if (s.register) repository.register(...) else repository.login(...) }
        }
        mutable.value = if (result.isSuccess) LoginState(session = repository.currentEmail)   // (6)
                        else s.copy(password = "", confirmation = "", message = result.exceptionOrNull()?.message ?: "...")
    }
}                                                                             // (7)
```

1. Toma una "foto" del estado; si ya está ocupado (`busy`), no hace nada. Así se evita el doble clic.
2. Valida en Main (rápido).
3. Publica `busy = true`: la pantalla muestra el spinner y deshabilita los botones.
4. Lanza la corrutina y **sigue de largo**.
5. Suspende. El hash y el guardado corren en IO mientras Main dibuja el spinner.
6. Reanuda **en Main** y publica el estado final.
7. `submit()` había retornado en el paso 4.

```mermaid
sequenceDiagram
    participant U as Usuario
    participant M as Main
    participant IO as Hilo de IO
    U->>M: toca "Ingresar"
    M->>M: submit(): valida, busy=true
    M->>M: launch { } y submit() retorna
    Note over M: Main libre: dibuja el spinner
    M->>IO: withContext(IO) suspende la corrutina
    IO->>IO: PBKDF2 + commit()
    IO-->>M: reanuda con el Result
    M->>M: mutable.value = estado final
    M->>U: StateFlow emite → render()
```

La lambda de `launch` **captura** `s`. Como `s` es `val` y `LoginState` es inmutable, no puede cambiar mientras se espera.

### 12.7 `TutorViewModel.synchronize`: una función como parámetro

```kotlin
fun synchronize(download: () -> String) {
    ...
    update { it.copy(busy = true, syncMessage = "Consultando contenidos…") }
    viewModelScope.launch {
        val result = withContext(Dispatchers.IO) { runCatching(download) }
        update { it.copy(busy = false, syncMessage = result.getOrElse { "No se pudo actualizar..." }) }
    }
}
// PerfilScreen.kt
vm.synchronize { ContentSync.update(appContext) }
```

- El ViewModel no sabe *cómo* se descarga; solo decide *cuándo* y *en qué hilo*. Por eso se podría probar con `synchronize { "ok" }`.
- Se pasa `applicationContext` y no la Activity porque la lambda vive en `viewModelScope`, que sobrevive a la Activity. Capturar la Activity provocaría una fuga de memoria al girar la pantalla.

### 12.8 `Job`, errores y `SupervisorJob`

`launch` devuelve un **`Job`**: se puede cancelar (`job.cancel()`), esperar (`job.join()`) o consultar (`job.isActive`).

```kotlin
// Ejemplo (no está en ESUCAR): cancelar la búsqueda anterior al escribir de nuevo
private var busqueda: Job? = null
fun buscar(q: String) {
    busqueda?.cancel()
    busqueda = viewModelScope.launch { delay(300); resultados = filtrar(q) }
}
```

**Errores:** una excepción no capturada en un `launch` **cancela al padre y a todos sus hermanos**. `viewModelScope` usa un **`SupervisorJob`**: el fallo de un hijo no cancela a los otros. Para capturar errores no manejados se puede instalar un `CoroutineExceptionHandler`:

```kotlin
// Ejemplo
val handler = CoroutineExceptionHandler { _, e -> Log.e("Tutor", "Fallo", e) }
viewModelScope.launch(handler) { ... }
```

ESUCAR evita el problema de otra forma: captura todo dentro de `runCatching`.

### 12.9 Cancelación

Si el usuario cierra la app a mitad del login:

1. El ViewModel se destruye y `viewModelScope` se cancela.
2. El bloque de `withContext(IO)` **no se interrumpe**. Es código bloqueante de Java y termina igual.
3. Al intentar reanudar, la corrutina ve que fue cancelada y **no ejecuta** el paso (6).

La cancelación es **cooperativa**: solo ocurre en puntos de suspensión (`withContext`, `delay`, `collect`, `await`) o si el código pregunta (`isActive`, `ensureActive()`).

Internamente, cancelar lanza una `CancellationException`. `runCatching` la atrapa como cualquier otra. En ESUCAR no hay problema, porque dentro de los `runCatching` no hay código `suspend`. Si algún día lo hay, relancen esa excepción en vez de tratarla como error.

### 12.10 Comparación con el `Thread` de `ContentSyncService`

```kotlin
override fun onStartJob(params: JobParameters): Boolean {
    task = Thread { val retry = runCatching { ContentSync.update(this) }.isFailure; ...; jobFinished(params, retry) }.also { it.start() }
    return true
}
override fun onStopJob(params: JobParameters): Boolean { task?.interrupt(); return true }
```

| | Corrutina (`synchronize`) | Thread (`ContentSyncService`) |
|---|---|---|
| Crear | `viewModelScope.launch` | `Thread { }.start()` |
| Cambiar de hilo | `withContext(IO)` | el Thread completo es otro hilo |
| Volver a Main | automático | manual (aquí no hace falta) |
| Cancelar | automático con el ámbito | manual: guardar `task`, `interrupt()`, revisar `isInterrupted` |
| Costo | muy bajo | un hilo real del sistema por tarea |

Con WorkManager (§16.3) esta clase sería un `CoroutineWorker` con un `suspend fun doWork()`.

### 12.11 Hilos y datos compartidos

- `@Synchronized` en `AuthRepository`: solo un hilo a la vez por instancia (§11.1).
- `MutableStateFlow.value = x` es seguro desde cualquier hilo. Aun así, en ESUCAR todo se asigna en Main.
- Para contadores compartidos entre corrutinas existen `Mutex` (`mutex.withLock { }`, versión `suspend` de `synchronized`) y `AtomicInteger`.
- **Las vistas solo se tocan en Main.** Por eso el resultado se publica *después* de `withContext`, nunca dentro.

### 12.12 Probar corrutinas

`AuthIntegrationTest` espera el login (que corre en un IO real) con un bucle:

```kotlin
while (AuthRepository(context).currentEmail == null && System.nanoTime() < deadline) { Thread.sleep(20); idle() }
```

`Thread.sleep` deja avanzar al hilo de IO; `idle()` deja que Main de Robolectric ejecute la reanudación. Funciona, pero depende de tiempos. La forma habitual, con `kotlinx-coroutines-test` (no está en el proyecto):

```kotlin
// Ejemplo (no está en ESUCAR)
class LoginViewModel(private val repo: AuthRepository, private val io: CoroutineDispatcher = Dispatchers.IO) : ViewModel()

@Test fun loginExitoso() = runTest {                    // reloj virtual: delay(1000) no tarda nada
    Dispatchers.setMain(StandardTestDispatcher(testScheduler))
    val vm = LoginViewModel(repoFalso, io = StandardTestDispatcher(testScheduler))
    vm.submit()
    advanceUntilIdle()                                  // ejecuta todas las corrutinas pendientes
    assertNotNull(vm.state.value.session)
    Dispatchers.resetMain()
}
```

La clave es **recibir el dispatcher por constructor** en lugar de escribir `Dispatchers.IO` dentro del ViewModel.

### 12.13 Lista de control

- [ ] ¿Red o disco **fuera** de `withContext(Dispatchers.IO)`? → congela la app.
- [ ] ¿Vistas tocadas **dentro** de `withContext(Dispatchers.IO)`? → excepción.
- [ ] ¿Código **después** de un `collect`? → nunca se ejecuta (§13.4).
- [ ] ¿`GlobalScope`? → corrutina sin dueño.
- [ ] ¿Una lambda en `viewModelScope` captura una Activity? → fuga de memoria.
- [ ] ¿`runCatching` alrededor de código `suspend`? → se traga la cancelación.
- [ ] ¿Un estado "igual" que se espera que dispare la UI? → StateFlow no emite (§13.2).

---

## 13. Flow, StateFlow y SharedFlow

### 13.1 `Flow`: una secuencia de valores en el tiempo

Una función `suspend` devuelve **un** valor. Un `Flow<T>` emite **muchos** valores a lo largo del tiempo.

```kotlin
// Ejemplo (no está en ESUCAR)
fun cuentaRegresiva(desde: Int): Flow<Int> = flow {
    for (i in desde downTo 0) { emit(i); delay(1000) }
}

lifecycleScope.launch { cuentaRegresiva(3).collect { n -> titulo.text = "$n" } }   // 3, 2, 1, 0
```

Un `Flow` creado con `flow { }` es **frío**: no hace nada hasta que alguien llama a `collect`, y cada colector recibe su propia ejecución desde el principio. Room y DataStore devuelven flujos de este tipo (§15).

### 13.2 `StateFlow`: el estado de una pantalla

Un `StateFlow` es **caliente**: existe aunque nadie lo observe, **siempre tiene un valor actual** (`.value`) y lo entrega de inmediato a cada nuevo observador. Es lo que usan los dos ViewModels de ESUCAR.

**Patrón "backing property":**

```kotlin
// TutorViewModel.kt
private val mutableState = MutableStateFlow(TutorUiState())     // privado: solo el VM escribe
val state: StateFlow<TutorUiState> = mutableState.asStateFlow()  // público: los demás solo leen
```

Por convención, muchos proyectos lo nombran `_state` / `state`.

#### La regla que explica `revision` y `messageId`

> **StateFlow solo emite si el valor nuevo es distinto del anterior, según `equals`.**

Con una data class (§3.1), `equals` compara todos los campos. Si se publica un estado idéntico, nadie se entera.

**Problema 1: forzar un redibujo.** En `TutorViewModel.switchRole`:

```kotlin
fun switchRole() { store.role = if (role == Role.STUDENT) Role.TEACHER else Role.STUDENT; refresh() }
private fun refresh() = update { it.copy(revision = it.revision + 1) }
// TutorScreenHost: if (revision != state.revision) { revision = state.revision; render() }
```

El rol se guarda en el *store*, no en `TutorUiState`. Sin `refresh()`, el estado sería idéntico y no habría emisión. `revision` cumple dos funciones:

1. garantiza una emisión cuando solo cambió el store;
2. es la señal para un `render()` completo. Las demás emisiones (errores, spinner, mensajes) se aplican sobre las vistas existentes.

**Problema 2: el mismo mensaje dos veces.** "Nombre guardado" dos veces seguidas daría el mismo estado. `message()` incrementa `messageId` para que el estado sea distinto.

StateFlow también es **conflado**: si cambia cinco veces muy rápido, un observador lento puede recibir solo el último valor. Para el estado de una pantalla eso es correcto.

### 13.3 `SharedFlow`: eventos de una sola vez

Un toast o una navegación son **eventos**, no estado: deben ocurrir una vez. ESUCAR los mete en el estado (`message` + `messageId`). La alternativa habitual es un `SharedFlow` o un `Channel`:

```kotlin
// Ejemplo (no está en ESUCAR)
private val _eventos = MutableSharedFlow<String>()
val eventos: SharedFlow<String> = _eventos.asSharedFlow()

fun message(text: String) { viewModelScope.launch { _eventos.emit(text) } }   // emit es suspend

// en la Activity, dentro de repeatOnLifecycle:
launch { vm.eventos.collect { toast(it) } }
```

`SharedFlow` no tiene valor actual ni compara con `equals`: emite cada valor, aunque sea igual al anterior.

### 13.4 Observar desde la Activity

```kotlin
// TutorScreenHost.onCreate
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        vm.state.collect { state ->
            if (revision != state.revision) { revision = state.revision; render() }
            ...
        }
    }
}
```

- **`collect`** es `suspend` y **nunca termina** con un StateFlow. Todo lo que se escriba después de él no se ejecuta. Por eso ESUCAR usa **dos `launch` separados**, uno para `auth.state` y otro para `vm.state`. En un mismo bloque, el segundo `collect` jamás empezaría.
- **`repeatOnLifecycle(STARTED)`** inicia el bloque cuando la Activity es visible, lo **cancela** en `STOPPED` y lo reinicia al volver. Así no se actualizan vistas ocultas.
- **`lifecycleScope`** cancela todo en `onDestroy`.

```mermaid
stateDiagram-v2
    [*] --> CREATED: onCreate (launch)
    CREATED --> STARTED: onStart → inicia collect
    STARTED --> CREATED: onStop → cancela collect
    CREATED --> [*]: onDestroy → se cancela lifecycleScope
```

En Compose todo esto se reduce a `collectAsStateWithLifecycle()` (§14.5).

### 13.5 Operadores y `stateIn`

Los flujos se transforman como las colecciones, pero en el tiempo:

```kotlin
// Ejemplo (no está en ESUCAR): búsqueda de FAQ reactiva
@OptIn(FlowPreview::class)
val resultados: StateFlow<List<Faq>> =
    combine(consulta, categoria) { q, c -> q to c }                  // combina dos flujos
        .debounce(300)                                                // espera a que se deje de escribir
        .map { (q, c) -> todas.filter { Rules.matches(it, q, c) } }   // transforma
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
```

Aquí `consulta` y `categoria` serían `MutableStateFlow<String>`.

- Otros operadores: `filter`, `onEach`, `distinctUntilChanged`, `flatMapLatest`, `catch { }`, `flowOn(Dispatchers.IO)`.
- **`stateIn`** convierte un flujo frío en un `StateFlow`. `WhileSubscribed(5_000)` mantiene el flujo activo hasta 5 segundos después de que nadie observe, suficiente para sobrevivir a girar la pantalla.

En ESUCAR esto se hace a mano: `vm.searchResults()` se recalcula en cada tecla dentro de `AyudaScreen.fill()`.

---

## 14. Jetpack Compose

> **ESUCAR no usa Compose.** Usa Android Views creadas por código y una función `render()` que reconstruye la pantalla. Esta sección explica Compose porque es la forma actual de hacer interfaces en Kotlin, y lo compara con lo que hace ESUCAR. Los fragmentos no se pueden compilar en este proyecto, porque faltan las dependencias.

### 14.1 La idea: interfaz declarativa

| Views (ESUCAR) | Compose |
|---|---|
| **Imperativo**: crear `TextView`, guardarlo, luego `textView.text = ...` | **Declarativo**: "con este estado, la pantalla es esto" |
| `render()` destruye y recrea todo cuando cambia `revision` | Compose **recompone** solo lo que cambió |
| Hay que guardar referencias (`syncSpinner`, `checklistLabel`…) para actualizarlas | No hay referencias: se cambia el estado y la UI lo refleja |
| `TutorScreenHost.home()` agrega vistas a `content` | `@Composable fun Home(...)` describe la UI |

Curiosamente, la forma en que ESUCAR construye la UI ya se parece a Compose: funciones (`home()`, `card { }`, `button(...) { }`) que usan lambdas finales y lambdas con contenido (§5.8). Compose formaliza esa idea y añade la recomposición.

### 14.2 Qué es un composable

```kotlin
// Ejemplo (no está en ESUCAR)
@Composable
fun Saludo(nombre: String) {
    Text("Hola, $nombre")
}
```

- **`@Composable`** marca una función que **describe un trozo de interfaz**. El plugin de Compose transforma esas funciones al compilar.
- **No devuelve nada** (`Unit`): "emite" UI.
- **Solo puede llamarse desde otro composable.** Funciona como `suspend` (§12.2): marca un "contexto" especial.
- Por convención el nombre va en **PascalCase**, como un sustantivo: `Saludo`, `StageCard`.
- Debe ser **idempotente y sin efectos secundarios**. Compose puede llamarla muchas veces, en cualquier orden, o saltársela. Nada de escribir en disco o lanzar red directamente dentro.

**Recomposición:** cuando cambia un valor que el composable leyó, Compose **vuelve a ejecutar** esa función con los datos nuevos, y solo las partes afectadas.

### 14.3 Estado: `remember` y `mutableStateOf`

```kotlin
// Ejemplo
import androidx.compose.runtime.getValue      // necesarios para usar `by`
import androidx.compose.runtime.setValue

@Composable
fun Contador() {
    var veces by remember { mutableStateOf(0) }       // estado observable + recordado
    Button(onClick = { veces++ }) { Text("Tocado $veces veces") }
}
```

- `mutableStateOf(0)` crea un valor **observable**: cuando cambia, se recomponen los composables que lo leyeron.
- `remember { }` **conserva** el valor entre recomposiciones. Sin él, volvería a 0 en cada recomposición.
- `by` es un delegado (§4.4): permite escribir `veces++` en vez de `veces.value++`.
- `rememberSaveable { }` sobrevive además a girar la pantalla y a la muerte del proceso. Es lo que ESUCAR hace a mano en `onSaveInstanceState`.

### 14.4 *State hoisting*: elevar el estado

Un composable reutilizable **no guarda su propio estado**: lo recibe junto con un callback para cambiarlo.

```kotlin
// Ejemplo: equivalente Compose de ValidatedField
@Composable
fun CampoValidado(titulo: String, valor: String, error: String?, onCambio: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,            // el padre decide qué hacer con el texto
        label = { Text(titulo) },            // slot: una lambda composable como parámetro
        isError = error != null,
        supportingText = { if (error != null) Text(error) },
    )
}
```

Es el mismo flujo que ESUCAR: la pantalla avisa con `onCambio` → el ViewModel valida → el estado vuelve con `error`.

### 14.5 Layouts, `Modifier`, listas y conexión con el ViewModel

Ejemplo: `stageCard` de `InicioScreen.kt`, portado a Compose.

```kotlin
// Ejemplo (no está en ESUCAR)
@Composable
fun StageCard(stage: Stage, progreso: Progress, onAbrir: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        Column(Modifier.padding(18.dp)) {
            Text("TRABAJO DE TÍTULO ${stage.course} • ${progreso.status.label}",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(stage.title, style = MaterialTheme.typography.titleLarge)
            Text(stage.description, style = MaterialTheme.typography.bodyMedium)
            Text("Lista de avance: ${progreso.checked.size}/${stage.steps.size}")
            Button(onClick = onAbrir) { Text("Abrir etapa") }
        }
    }
}

@Composable
fun GuiaScreen(vm: TutorViewModel) {
    val ui by vm.state.collectAsStateWithLifecycle()      // reemplaza lifecycleScope + repeatOnLifecycle + collect
    LazyColumn(contentPadding = PaddingValues(20.dp)) {
        items(vm.stages, key = { it.id }) { stage ->      // solo crea las tarjetas visibles
            StageCard(stage, vm.progress(stage), onAbrir = { vm.navigate("Guía", stage.id) })
        }
    }
}
```

- **`Column` / `Row` / `Box`** reemplazan a `LinearLayout` vertical, horizontal y `FrameLayout`.
- **`LazyColumn`** es una lista que solo dibuja lo visible (como `RecyclerView`). ESUCAR usa `ScrollView` + `LinearLayout`, que dibuja todo.
- **`Modifier`** es una cadena de decoraciones: tamaño, márgenes, clics, fondo. **El orden importa**: `padding` antes o después de `background` cambia el resultado. Por convención, todo composable acepta `modifier: Modifier = Modifier`.
- **`16.dp`** es una propiedad de extensión sobre `Int` (§5.5); reemplaza la función `dp()` de `ViewComponents.kt`.
- **`collectAsStateWithLifecycle()`** viene de `lifecycle-runtime-compose`. Convierte un `StateFlow` en estado de Compose y deja de recolectar en segundo plano, igual que `repeatOnLifecycle`.
- Con Compose ya no se necesitan los trucos de `revision` y `render()`: cuando cambia `ui`, solo se recomponen los composables que lo leen.

Para mostrar Compose en una Activity:

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { GuiaScreen(viewModel(factory = ...)) } }   // en vez de setContentView
    }
}
```

### 14.6 Efectos secundarios

Como un composable puede ejecutarse muchas veces, el trabajo con efectos (red, corrutinas, temporizadores) va en APIs especiales:

```kotlin
// Ejemplo
LaunchedEffect(stage.id) { vm.cargarDetalle(stage.id) }  // corrutina; se relanza solo si cambia la clave

val scope = rememberCoroutineScope()                       // para lanzar corrutinas desde un onClick
Button(onClick = { scope.launch { snackbar.showSnackbar("Guardado") } }) { Text("Guardar") }

DisposableEffect(Unit) { onDispose { /* limpiar */ } }
```

### 14.7 Vista previa y configuración

```kotlin
@Preview(showBackground = true)
@Composable
fun StageCardPreview() {
    StageCard(Catalog.stages.first(), Progress(date = LocalDate.now()), onAbrir = {})
}
```

`@Preview` dibuja el composable en Android Studio **sin ejecutar la app**.

Para agregar Compose a un proyecto (consulten las versiones actuales en la documentación oficial):

- el plugin `org.jetbrains.kotlin.plugin.compose`, con la misma versión que Kotlin;
- `buildFeatures { compose = true }`;
- el BOM `platform("androidx.compose:compose-bom:<versión>")` con `ui`, `material3` y `ui-tooling-preview`;
- `activity-compose`, `lifecycle-runtime-compose` y `lifecycle-viewmodel-compose`.

---

## 15. Room y DataStore

> **ESUCAR no usa Room ni DataStore.** Guarda todo en **SharedPreferences**: cada etapa es un JSON en una clave `stage_<id>` (`Repository.save`). Esto es razonable para 6 etapas y una cuenta local. Con más datos, consultas o relaciones, lo habitual es Room.

### 15.1 Room

Room es una capa sobre **SQLite**. Ustedes escriben **interfaces y clases anotadas**, y Room (vía KSP, §11.4) **genera** la implementación, además de **verificar el SQL al compilar**. Una consulta mal escrita es un error de compilación, no un fallo en ejecución.

Tres piezas, mapeadas al `Progress` real de ESUCAR:

```kotlin
// Ejemplo (no está en ESUCAR)

// 1. Entidad = tabla
@Entity(tableName = "progress")
data class ProgressEntity(
    @PrimaryKey val stageId: String,
    @ColumnInfo(name = "account") val accountKey: String,   // reemplaza el "un archivo por cuenta"
    val status: DeliveryStatus,                              // Room guarda enums por nombre
    val date: LocalDate,                                     // necesita un TypeConverter
    val notes: String = "",
    val checked: Set<Int> = emptySet(),                      // necesita un TypeConverter
)

// 2. Convertidores para tipos que SQLite no conoce
class Converters {
    @TypeConverter fun fromDate(d: LocalDate): String = d.toString()
    @TypeConverter fun toDate(s: String): LocalDate = LocalDate.parse(s)
    @TypeConverter fun fromSet(s: Set<Int>): String = s.joinToString(",")
    @TypeConverter fun toSet(s: String): Set<Int> = s.split(",").filter { it.isNotBlank() }.map { it.toInt() }.toSet()
}

// 3. DAO = las operaciones
@Dao
interface ProgressDao {
    @Query("SELECT * FROM progress WHERE account = :account")
    fun observeAll(account: String): Flow<List<ProgressEntity>>    // Flow: NO es suspend; emite en cada cambio

    @Query("SELECT * FROM progress WHERE stageId = :id AND account = :account")
    suspend fun get(id: String, account: String): ProgressEntity?  // lectura única: suspend

    @Upsert suspend fun save(p: ProgressEntity)                     // insertar o actualizar
    @Delete suspend fun delete(p: ProgressEntity)
}

// 4. La base de datos
@Database(entities = [ProgressEntity::class], version = 1)
@TypeConverters(Converters::class)
abstract class TutorDatabase : RoomDatabase() {
    abstract fun progressDao(): ProgressDao
}

// En AppContainer (una sola instancia por app):
val db by lazy { Room.databaseBuilder(context.applicationContext, TutorDatabase::class.java, "tutor.db").build() }
```

Reglas importantes:

- **Funciones `suspend`** para leer una vez o escribir. Room las ejecuta fuera de Main por su cuenta: no hace falta `withContext`.
- **Las consultas que devuelven `Flow` no son `suspend`.** El Flow emite de nuevo **cada vez que la tabla cambia**. La UI se actualiza sola, sin `refresh()` ni `revision`.
- Room **prohíbe** consultas en el hilo principal (lanza una excepción).
- `:account` en el SQL se enlaza con el parámetro `account`.
- **Migraciones:** si cambian una entidad, suben `version` y entregan una `Migration(1, 2)` con el `ALTER TABLE`. Si no, la app falla al abrir la base vieja.

Con Room, `TutorStore` cambiaría a funciones `suspend` y `Flow`, y `TutorViewModel` podría exponer `dao.observeAll(cuenta).stateIn(...)` (§13.5).

### 15.2 DataStore: el reemplazo de SharedPreferences

Para ajustes simples (nombre, rol, recordatorios, endpoint, que ESUCAR guarda en SharedPreferences):

```kotlin
// Ejemplo (no está en ESUCAR)
val Context.ajustes: DataStore<Preferences> by preferencesDataStore(name = "ajustes")   // propiedad de extensión + delegado
private val NOMBRE = stringPreferencesKey("name")

val nombre: Flow<String> = context.ajustes.data.map { it[NOMBRE] ?: "Estudiante" }      // lectura reactiva
suspend fun guardarNombre(v: String) { context.ajustes.edit { it[NOMBRE] = v } }        // escritura suspend
```

Frente a SharedPreferences:

- no bloquea el hilo principal;
- las escrituras son transaccionales;
- las lecturas son un `Flow`;
- los errores llegan como excepciones dentro del Flow.

---

## 16. Otras bibliotecas habituales

### 16.1 Hilt (inyección de dependencias)

ESUCAR arma las dependencias a mano en `AppContainer` + `ViewModelProvider.Factory`. Hilt lo genera con anotaciones (§11.4):

```kotlin
// Ejemplo (no está en ESUCAR)
@HiltAndroidApp class TutorApp : Application()

@AndroidEntryPoint class MainActivity : ComponentActivity() {
    private val vm: TutorViewModel by viewModels()                 // sin fábrica: Hilt la provee
}

@HiltViewModel
class TutorViewModel @Inject constructor(private val store: TutorStore) : ViewModel()

@Module @InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds @Singleton abstract fun store(impl: Repository): TutorStore   // "cuando pidan TutorStore, da Repository"
}
```

Desaparecen `AppContainer`, la fábrica con `@Suppress("UNCHECKED_CAST")` y el `(application as TutorApp)`.

### 16.2 Retrofit + kotlinx.serialization

ESUCAR descarga con `HttpsURLConnection`, lee bytes a mano y parsea con `org.json` (`ContentSync.update`, `Repository.decodeFaqs`). Con las bibliotecas habituales:

```kotlin
// Ejemplo (no está en ESUCAR)
@Serializable data class FaqDto(val question: String, val category: String, val answer: String)
@Serializable data class FaqResponse(val faqs: List<FaqDto>)

interface FaqApi {
    @GET suspend fun faqs(@Url url: String): FaqResponse    // suspend: Retrofit lo ejecuta fuera de Main
}

val json = Json { ignoreUnknownKeys = true }
val api = Retrofit.Builder().baseUrl("https://ejemplo.cl/")
    .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
    .build().create<FaqApi>()                               // create<T>() es una extensión reified (§5.9)
```

`@Serializable` hace que el plugin de kotlinx.serialization **genere** el código de conversión JSON ↔ clase al compilar, sin reflexión. Para usar `@Serializable` hay que agregar el plugin `org.jetbrains.kotlin.plugin.serialization`.

### 16.3 WorkManager

Reemplazo moderno de `JobScheduler` (`ContentSyncService`): sobrevive a reinicios y acepta corrutinas.

```kotlin
// Ejemplo (no está en ESUCAR)
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result =                       // OJO: es ListenableWorker.Result, no kotlin.Result
        if (runCatching { ContentSync.update(applicationContext) }.isSuccess) Result.success() else Result.retry()
}

val pedido = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)      // reified
    .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED)).build()
WorkManager.getInstance(context).enqueueUniquePeriodicWork("faq", ExistingPeriodicWorkPolicy.UPDATE, pedido)
```

Desaparecen el `Thread` manual, el `interrupt()` y el `BootReceiver` para reprogramar tras reiniciar.

### 16.4 Navigation

ESUCAR navega con strings (`vm.navigate("Guía", stage.id)`) y un `when (page)` en `render()`. Navigation Compose lo hace con destinos **tipados** (con kotlinx.serialization):

```kotlin
// Ejemplo (no está en ESUCAR)
@Serializable object Inicio
@Serializable data class Etapa(val id: String)

NavHost(navController, startDestination = Inicio) {
    composable<Inicio> { InicioScreen(onAbrir = { id -> navController.navigate(Etapa(id)) }) }
    composable<Etapa> { entry -> EtapaScreen(entry.toRoute<Etapa>().id) }
}
```

Un error de tipeo en el nombre de una pantalla pasa a ser un error de compilación.

---

## 17. Pruebas en Kotlin

- **JUnit + anotaciones** (§11.1): `@Test`, `@Before`, `@RunWith`, `@Config`.
- **Nombres legibles con backticks.** Kotlin permite espacios en nombres de función entre acentos graves. Funciona en pruebas unitarias de la JVM, como las de `app/src/test`:

```kotlin
// Ejemplo (ESUCAR usa camelCase: incompleteChecklistCannotBeSubmitted)
@Test fun `no se puede enviar con la lista incompleta`() { ... }
```

- **Fakes con interfaces:** `MemoryStore` implementa `TutorStore` (§3.6). Es la técnica más simple y la que usa ESUCAR. Las bibliotecas como **MockK** crean dobles de prueba automáticamente: `val store = mockk<TutorStore>(); every { store.name } returns "Ana"`.
- **Corrutinas:** `runTest` + `StandardTestDispatcher` (§12.12).
- **Flows:** la biblioteca Turbine permite `flow.test { assertEquals(1, awaitItem()) }`.
- **Compose:** `createComposeRule()` + `onNodeWithText("Ingresar").performClick()`.

---

## 18. Notas sobre el código de ESUCAR

Observaciones para cuando tengan tiempo; ninguna es urgente.

1. **Imports repetidos y sin usar.** Nueve archivos de UI comparten un bloque de unos 40 imports. *Code → Optimize Imports* (Ctrl+Alt+O) los limpia.
2. **Nombres completamente calificados** (`cl.esucar.tutor.data.repository.AuthRepository(context)`) donde un `import` sería más legible.
3. **`update { }` no es atómico.** Lee y luego asigna. Hoy no es un problema porque todo corre en Main. La versión atómica es `import kotlinx.coroutines.flow.update` + `mutableState.update { ... }`. Dentro de la clase, `update { }` sin receptor sigue llamando al método privado, porque un miembro gana sobre una extensión (§5.5).
4. **`@Synchronized` protege por instancia,** y se crean varios `AuthRepository(context)`. Hoy `register`/`login` se llaman solo desde la instancia de `AppContainer`.
5. **`Repository.prefs`** crea un `AuthRepository` y un SHA-256 en cada acceso (§4.1). Es intencional y barato aquí.
6. **El truco de `content` en `GuiaScreen.fill`** (§5.7) es frágil. Pasar `parent` a `stageCard` sería más claro.
7. **`render()` reconstruye todo**, y por eso existen `revision` y `signature`. Compose (§14) resuelve esto de raíz.
8. **Estado de carga con dos campos** (`busy` + `syncMessage`). Una `sealed interface` (§3.2) evitaría combinaciones imposibles.
9. **Mensajes como estado** (`message` + `messageId`). Un `SharedFlow` de eventos (§13.3) es la alternativa habitual.
10. **`ViewModelProvider` a mano** cuando `by viewModels { }` ya está disponible (§4.4).
11. **Navegación por strings** (`"Inicio"`, `"Guía"`…). Un `enum class Page` haría exhaustivo el `when` de `render()` (§7).
12. **Pruebas con `Thread.sleep`.** `kotlinx-coroutines-test` y recibir el dispatcher por constructor (§12.12).

---

## 19. Preguntas de repaso

<details>
<summary><b>1.</b> ¿Qué diferencia hay entre <code>val x = f()</code>, <code>val x get() = f()</code> y <code>val x by lazy { f() }</code>?</summary>

El primero llama a `f()` una vez al crear el objeto. El segundo la llama en **cada lectura**. El tercero la llama en la **primera lectura** y reutiliza el resultado. `Repository.prefs` usa el segundo para seguir siempre a la cuenta activa.
</details>

<details>
<summary><b>2.</b> ¿Cuándo usarían <code>sealed interface</code> en vez de <code>enum class</code>?</summary>

Cuando cada caso lleva **datos distintos**: `Success(message)`, `Error(reason)`, `Loading` sin datos. Un `enum` sirve cuando todos los casos tienen la misma forma (`DeliveryStatus`). Ambos permiten `when` exhaustivo sin `else`.
</details>

<details>
<summary><b>3.</b> ¿Por qué las propiedades de <code>TutorScreenHost</code> son <code>internal</code> y no <code>private</code>?</summary>

Porque las pantallas son funciones de extensión declaradas en otros archivos, y una extensión no puede ver miembros `private`.
</details>

<details>
<summary><b>4.</b> ¿Qué tipo tiene <code>this</code> dentro de <code>TextView(ctx).apply { ... }</code>? ¿Y dentro de <code>.also { ... }</code>?</summary>

En `apply` es una lambda con receptor (`T.() -> Unit`), así que `this` es el `TextView`. En `also` la lambda es `(T) -> Unit`: el `TextView` llega como `it` y `this` sigue siendo el de afuera.
</details>

<details>
<summary><b>5.</b> ¿Por qué <code>inline fun &lt;reified A : Activity&gt; Context.abrir()</code> puede usar <code>A::class.java</code> y una función genérica normal no?</summary>

En una función normal el tipo genérico se borra al compilar (*type erasure*). Con `inline`, el cuerpo se copia en cada llamada, y `reified` reemplaza `A` por el tipo concreto (`MainActivity`) en ese lugar.
</details>

<details>
<summary><b>6.</b> En <code>LoginViewModel.submit</code>, ¿en qué hilo se ejecuta la asignación posterior a <code>withContext(Dispatchers.IO)</code>?</summary>

En **Main**. `viewModelScope` usa Main por defecto, y `withContext` reanuda la corrutina en el hilo donde estaba. Por eso es seguro actualizar el estado que termina tocando vistas.
</details>

<details>
<summary><b>7.</b> ¿Qué pasa si escriben dos <code>collect</code> seguidos dentro del mismo <code>repeatOnLifecycle</code>?</summary>

Solo funciona el primero. `collect` de un StateFlow nunca termina, así que la línea siguiente no se alcanza. Por eso ESUCAR usa dos `launch`.
</details>

<details>
<summary><b>8.</b> ¿Por qué existe <code>messageId</code>? ¿Qué lo reemplazaría?</summary>

StateFlow no emite si el estado nuevo es `equals` al anterior. Sin `messageId`, dos mensajes iguales seguidos no mostrarían el segundo toast. Un `SharedFlow` de eventos lo reemplaza, porque emite cada valor aunque se repita.
</details>

<details>
<summary><b>9.</b> ¿Qué diferencia hay entre <code>launch</code> y <code>async</code>?</summary>

`launch` devuelve un `Job` y no produce resultado ("dispara y olvida"). `async` devuelve un `Deferred<T>` cuyo resultado se obtiene con `await()`. Sirve para ejecutar varias tareas en paralelo dentro de un `coroutineScope`.
</details>

<details>
<summary><b>10.</b> ¿Qué es un composable y por qué no debe escribir en disco directamente?</summary>

Es una función `@Composable` que describe un trozo de UI a partir de su entrada. Compose puede ejecutarla muchas veces (recomposición), así que un efecto dentro se repetiría sin control. Los efectos van en `LaunchedEffect`, en callbacks como `onClick` o en el ViewModel.
</details>

<details>
<summary><b>11.</b> ¿Por qué <code>var veces by remember { mutableStateOf(0) }</code> necesita tanto <code>remember</code> como <code>mutableStateOf</code>?</summary>

`mutableStateOf` hace que el valor sea **observable**: al cambiar, se recompone quien lo leyó. `remember` lo **conserva** entre recomposiciones; sin él, se volvería a crear en 0 cada vez. `by` es el delegado que permite leerlo y escribirlo sin `.value`.
</details>

<details>
<summary><b>12.</b> En un DAO de Room, ¿por qué <code>fun observeAll(): Flow&lt;List&lt;X&gt;&gt;</code> no es <code>suspend</code> y <code>suspend fun save(x: X)</code> sí?</summary>

Crear un `Flow` es inmediato: no hace nada hasta que alguien lo recolecta, y emite de nuevo con cada cambio de la tabla. `save` hace una operación única de disco que hay que esperar, así que es `suspend` y Room la ejecuta fuera del hilo principal.
</details>

<details>
<summary><b>13.</b> ¿Por qué Hilt necesita <code>@Inject constructor(...)</code> con la palabra <code>constructor</code>?</summary>

Porque en Kotlin el constructor primario va en la cabecera de la clase. Para anotarlo hay que escribir explícitamente `constructor` (lo mismo pasa con `@JvmOverloads constructor`).
</details>

---

## 20. Glosario y referencias

| Término | Significado |
|---|---|
| **Null safety** | El tipo indica si algo puede ser null (`String` vs `String?`) |
| **Smart cast** | El compilador cambia el tipo tras comprobar `is` o `!= null` |
| **Data class** | Clase de datos con `equals`, `copy`, `toString` generados |
| **Sealed** | Jerarquía cerrada; `when` exhaustivo sin `else` |
| **Value class** | Envoltorio con seguridad de tipo y sin costo en ejecución |
| **Delegado (`by`)** | Otro objeto maneja la lectura y escritura de una propiedad |
| **Extensión** | Función o propiedad agregada a una clase desde fuera |
| **Lambda con receptor** | `T.() -> R`: dentro, `this` es un `T`; base de los DSL |
| **inline / reified** | Copiar el cuerpo en la llamada / conservar el tipo genérico |
| **KSP** | Procesador que genera código a partir de anotaciones |
| **Corrutina** | Código que se pausa sin bloquear el hilo |
| **`suspend`** | Función que puede pausar la corrutina que la llama |
| **Scope / Job** | Dueño de corrutinas / referencia a una corrutina |
| **Dispatcher** | Decide el hilo: Main, IO, Default |
| **Flow frío / caliente** | Arranca al recolectar / existe aunque nadie observe |
| **StateFlow / SharedFlow** | Estado con valor actual / emisor de eventos |
| **Composable** | Función `@Composable` que describe una porción de UI |
| **Recomposición** | Volver a ejecutar los composables cuyos datos cambiaron |
| **State hoisting** | Subir el estado al padre y pasar valor + callback |
| **Entity / DAO** | Tabla / interfaz de consultas en Room |

**Documentación oficial**

- Kotlin: <https://kotlinlang.org/docs/home.html>. Recomendados: *Null safety*, *Sealed classes*, *Extensions*, *Scope functions*, *Inline functions*, *Delegated properties*, *Generics*.
- Kotlin Koans (ejercicios en el navegador): <https://play.kotlinlang.org/koans>
- Corrutinas: <https://kotlinlang.org/docs/coroutines-guide.html>, y en Android: <https://developer.android.com/kotlin/coroutines>
- Flow en Android: <https://developer.android.com/kotlin/flow>
- Compose, primeros pasos: <https://developer.android.com/develop/ui/compose/documentation>, y el curso *Android Basics with Compose*: <https://developer.android.com/courses/android-basics-compose/course>
- Room: <https://developer.android.com/training/data-storage/room>
- DataStore: <https://developer.android.com/topic/libraries/architecture/datastore>
- Hilt: <https://developer.android.com/training/dependency-injection/hilt-android>
- WorkManager: <https://developer.android.com/topic/libraries/architecture/workmanager>
- Probar corrutinas: <https://developer.android.com/kotlin/coroutines/test>

Documentación del proyecto: [`docs/ARQUITECTURA.md`](docs/ARQUITECTURA.md), [`docs/PRUEBAS.md`](docs/PRUEBAS.md), [`docs/LOGIN.md`](docs/LOGIN.md).

---

## Apéndice A: mapa del proyecto

```text
TutorApp.kt              Application: crea AppContainer (by lazy)
MainActivity.kt          Hereda de TutorScreenHost
di/AppContainer.kt       Repositorios + fábrica de ViewModels (inyección manual)
domain/                  Kotlin puro: modelos (data/enum), reglas (object), validadores, hash
data/                    SharedPreferences + JSON, catálogo, descarga HTTPS (Thread / JobScheduler)
nativo/                  Alarmas, notificaciones, calendario, documentos
ui/navegacion/           TutorScreenHost (collect), render(), TutorViewModel (StateFlow)
ui/auth/                 LoginViewModel (corrutina en submit) + pantalla
ui/estudiante|profesor|perfil/   Pantallas como funciones de extensión
ui/components/           Ayudantes de vistas: card { }, button { }, input, watch
```

Flujo de una acción, por ejemplo marcar un paso de la lista:

1. El checkbox llama a `vm.check(stage, i, checked)`.
2. El ViewModel valida, crea un `Progress` con `copy` y llama a `store.save`.
3. Publica un nuevo `TutorUiState`.
4. El `collect` de `TutorScreenHost` actualiza las vistas.
