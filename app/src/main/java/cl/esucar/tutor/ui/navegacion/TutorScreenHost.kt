package cl.esucar.tutor.ui.navegacion

// Nota: este bloque de imports se repite en varias pantallas y muchos no se usan en cada archivo (guía §18).
import cl.esucar.tutor.domain.model.*
import cl.esucar.tutor.domain.validacion.*
import cl.esucar.tutor.domain.repository.*
import cl.esucar.tutor.data.repository.Repository
import cl.esucar.tutor.data.remote.ContentSync
import cl.esucar.tutor.data.remote.ContentSyncService
import cl.esucar.tutor.nativo.*
import cl.esucar.tutor.ui.navegacion.*
import cl.esucar.tutor.ui.components.*
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import android.Manifest
import android.app.*
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

import cl.esucar.tutor.ui.estudiante.*
import cl.esucar.tutor.ui.perfil.*
import cl.esucar.tutor.ui.profesor.*
import cl.esucar.tutor.ui.theme.TutorTheme
import cl.esucar.tutor.R

/**
 * Activity "anfitriona": guarda referencias a vistas y ViewModels. Las pantallas (home, guide, faqs, ...) NO
 * son clases: son funciones de extensión `TutorScreenHost.xxx()` repartidas en otros archivos (guía §5.5).
 * `open` permite que MainActivity herede de ella (en Kotlin las clases son final por defecto).
 */
open class TutorScreenHost : ComponentActivity() {
    // Kotlin: `lateinit var` promete que se asignará antes de usarse (aquí, en onCreate) y evita declararla
    // nullable. Si se lee antes de asignarla, lanza UninitializedPropertyAccessException (guía §2).
    // `internal`: visible en todo el módulo `app`; lo necesitan las funciones de extensión de otros archivos.
    internal lateinit var auth: cl.esucar.tutor.ui.auth.LoginViewModel
    internal val authFields=mutableMapOf<String,ValidatedField>()
    internal var authError: TextView?=null
    internal lateinit var vm: TutorViewModel
    internal lateinit var content: LinearLayout
    // Getters de atajo: `page` equivale a escribir vm.ui.page y se evalúa en cada lectura (guía §4.1).
    internal val page get() = vm.ui.page
    internal val selected get() = vm.ui.selected
    internal val course get() = vm.ui.course
    internal val query get() = vm.ui.query
    internal val category get() = vm.ui.category
    internal var pickingStage: String? = null
    internal val fields = mutableMapOf<String, ValidatedField>()
    internal var revision = -1
    internal var lastMessage = 0
    internal var syncStatus: TextView? = null
    internal var syncSpinner: ProgressBar? = null
    internal var syncButton: Button? = null
    internal var deliveryError: TextView? = null
    internal var checklistLabel: TextView? = null
    internal var checklistProgress: ProgressBar? = null
    // registerForActivityResult debe llamarse al crear la Activity; por eso se usa como inicializador de propiedad.
    // La lambda `{ uri -> ... }` se ejecuta más tarde, cuando el usuario elige (o cancela) un documento.
    internal val documentPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val stage=vm.stages.find { it.id==pickingStage }
        if(uri!=null && stage!=null) {
            try {
                contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
                vm.attach(stage,uri.toString())
            } catch (_: SecurityException) { vm.message("No se pudo conservar acceso. Selecciona otro documento.") }
        }
        pickingStage=null
    }
    internal val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.permissionResult(granted); Reminders.schedule(this)
    }
    internal val green = TutorTheme.green
    internal val ink = TutorTheme.ink
    internal val muted = TutorTheme.muted
    internal val pale = TutorTheme.pale
    internal val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy")


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // ViewModelProvider(...)[Clase::class.java]: los corchetes llaman al operador `get`. Si la Activity se
        // recrea (por ejemplo, al girar la pantalla) se devuelve el MISMO ViewModel, con su estado intacto.
        // `application as TutorApp` es un cast para llegar a nuestro contenedor de dependencias.
        vm = ViewModelProvider(this,(application as cl.esucar.tutor.TutorApp).container.viewModelFactory)[TutorViewModel::class.java]
        auth=ViewModelProvider(this,(application as cl.esucar.tutor.TutorApp).container.viewModelFactory)[cl.esucar.tutor.ui.auth.LoginViewModel::class.java]
        // `?.let { saved -> }`: solo se ejecuta si hay estado guardado (Android recreó el proceso). `saved` nombra
        // el parámetro en lugar de `it`. strings(...) es una función local; associateWith arma un Map clave -> valor.
        savedInstanceState?.let { saved ->
            fun strings(key: String): Map<String,String> = saved.getBundle(key)?.let { b -> b.keySet().associateWith { b.getString(it).orEmpty() } } ?: emptyMap()
            vm.restore(TutorUiState(page=saved.getString("page","Inicio"),selected=saved.getString("selected"),
                course=saved.getInt("course"),query=saved.getString("query",""),category=saved.getString("category","Todas"),
                drafts=strings("drafts"),errors=strings("errors"),touched=saved.getStringArrayList("touched")?.toSet() ?: emptySet()))
            pickingStage=saved.getString("picking")
        }
        // Expresión de objeto que hereda de una clase abstracta (OnBackPressedCallback) y sobrescribe un método.
        onBackPressedDispatcher.addCallback(this,object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { if(auth.state.value.session==null || !vm.back()) { isEnabled=false; onBackPressedDispatcher.onBackPressed() } }
        })
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        Reminders.schedule(this)
        ContentSyncService.schedule(this)
        // ---------- Corrutinas en la Activity (guía §13.4) ----------
        // lifecycleScope: corrutinas ligadas a la vida de la Activity (se cancelan en onDestroy).
        // repeatOnLifecycle(STARTED): ejecuta el bloque mientras la Activity está visible, lo CANCELA cuando
        // pasa a segundo plano (STOPPED) y lo vuelve a iniciar al regresar. Así no se actualizan vistas ocultas.
        // collect { } es una función suspend que NUNCA termina por sí sola: queda esperando cada nuevo estado.
        // Por eso cada flujo se recolecta en su propio launch; en el mismo bloque, el segundo nunca empezaría.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Triple agrupa 3 valores. Solo se redibuja todo cuando cambia la sesión, el modo o busy;
                // los errores y mensajes se actualizan en las vistas existentes (más abajo).
                var signature: Triple<String?,Boolean,Boolean>?=null
                auth.state.collect { state ->
                    val next=Triple(state.session,state.register,state.busy)
                    if(signature!=next) {
                        // this@TutorScreenHost: dentro de estas lambdas `this` es el CoroutineScope; la etiqueta
                        // indica que queremos la Activity (guía §5.6).
                        if(signature!=null && signature?.first!=state.session) { vm.resetSession(); Reminders.schedule(this@TutorScreenHost); ContentSyncService.schedule(this@TutorScreenHost) }
                        signature=next
                        render()
                    }
                    authFields.forEach { (key,field) -> field.showResult(state.errors[key],state.errors.containsKey(key)) }
                    authError?.text=state.message
                }
            }
        }
        // Segundo flujo: el estado de la app. Solo se reconstruye la vista completa si cambió `revision`;
        // lo demás (errores, spinner, mensajes) se actualiza directamente sobre las vistas ya creadas.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { state ->
                    if(revision!=state.revision) { revision=state.revision; render() }
                    fields.forEach { (key,field) -> field.showResult(state.errors[key],key in state.touched) }
                    deliveryError?.text=state.errors["delivery"].orEmpty()
                    syncStatus?.text=state.syncMessage
                    syncSpinner?.visibility=if(state.busy) View.VISIBLE else View.GONE
                    syncButton?.isEnabled=!state.busy
                    vm.ui.selected?.let { id -> vm.stages.find { it.id==id }?.let { stage ->
                        val done=vm.progress(stage).checked.size
                        checklistLabel?.text="Lista completada: $done/${stage.steps.size}"
                        checklistProgress?.let { UiAnimations.progress(it,done) }
                    } }
                    // messageId distinto = mensaje nuevo, aunque el texto sea igual al anterior.
                    if(lastMessage!=state.messageId) { lastMessage=state.messageId; if(state.message.isNotBlank()) toast(state.message) }
                }
            }
        }
    }
    // Guarda navegación y borradores en un Bundle para sobrevivir a que Android mate el proceso
    // (el ViewModel sobrevive a girar la pantalla, pero NO a la muerte del proceso).
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("page", page); outState.putString("selected", selected)
        outState.putInt("course", course); outState.putString("query", query); outState.putString("category", category)
        outState.putString("picking", pickingStage)
        outState.putBundle("drafts",Bundle().apply { vm.ui.drafts.forEach { (key,value) -> putString(key,value) } })
        outState.putBundle("errors",Bundle().apply { vm.ui.errors.forEach { (key,value) -> putString(key,value) } })
        outState.putStringArrayList("touched",ArrayList(vm.ui.touched))
    }
}
