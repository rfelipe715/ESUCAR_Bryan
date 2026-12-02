package cl.esucar.tutor.ui.navegacion

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import cl.esucar.tutor.TutorApp
import cl.esucar.tutor.data.remote.ContentSyncService
import cl.esucar.tutor.nativo.Reminders
import cl.esucar.tutor.ui.auth.LoginViewModel
import cl.esucar.tutor.ui.components.UiAnimations
import cl.esucar.tutor.ui.components.ValidatedField
import cl.esucar.tutor.ui.components.onCameraPermission
import cl.esucar.tutor.ui.components.onPhotoReady
import cl.esucar.tutor.ui.components.toast
import cl.esucar.tutor.ui.referencias.ReferenciasViewModel
import cl.esucar.tutor.ui.theme.TutorTheme
import java.time.format.DateTimeFormatter

/**
 * Activity única. Contiene los ViewModel, los lanzadores de recursos nativos y las referencias a vistas que
 * se actualizan sin redibujar. Cada pantalla es una función de extensión en ui/<sección>/<Pantalla>Screen.kt.
 */
open class TutorScreenHost : ComponentActivity() {
    internal lateinit var auth: LoginViewModel
    internal lateinit var vm: TutorViewModel
    internal lateinit var refs: ReferenciasViewModel
    internal val authFields=mutableMapOf<String,ValidatedField>()
    internal var authError: TextView?=null
    internal lateinit var content: LinearLayout
    internal val page get() = vm.ui.page
    internal val selected get() = vm.ui.selected
    internal val query get() = vm.ui.query
    internal val category get() = vm.ui.category
    internal var pickingStage: String? = null
    /** Destino de la foto en curso ("perfil" o id de hito); se guarda por si Android recrea la Activity con la cámara abierta. */
    internal var photoTarget: String? = null
    internal val fields = mutableMapOf<String, ValidatedField>()
    internal val refFields = mutableMapOf<String, ValidatedField>()
    internal var revision = -1
    internal var refsVersion = -1
    internal var lastMessage = 0
    internal var lastRefsMessage = 0
    internal var syncStatus: TextView? = null
    internal var syncSpinner: ProgressBar? = null
    internal var syncButton: Button? = null
    internal var deliveryError: TextView? = null
    internal var checklistLabel: TextView? = null
    internal var checklistProgress: ProgressBar? = null
    internal var refPreview: TextView? = null
    internal var productos: List<cl.esucar.tutor.data.remote.Producto>? = null
    internal var productosBox: LinearLayout? = null
    internal var productosCargando = false

    internal val documentPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val stage=vm.stage(pickingStage)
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
    /** Permiso CAMERA en tiempo de ejecución (declarado en el manifiesto). */
    internal val cameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onCameraPermission(granted)
    }
    /** La app de cámara guarda la foto en el URI de FileProvider que le entregamos. */
    internal val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if(saved) onPhotoReady(cl.esucar.tutor.nativo.Fotos.uriCamara(this)) else photoTarget=null
    }
    /** Selector de fotos del sistema: no requiere permiso de almacenamiento. */
    internal val pickImage = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if(uri!=null) onPhotoReady(uri) else photoTarget=null
    }
    internal fun launchGallery() = pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

    internal val green = TutorTheme.green
    internal val ink = TutorTheme.ink
    internal val muted = TutorTheme.muted
    internal val pale = TutorTheme.pale
    internal val dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val provider=ViewModelProvider(this,(application as TutorApp).container.viewModelFactory)
        vm = provider[TutorViewModel::class.java]
        auth = provider[LoginViewModel::class.java]
        refs = provider[ReferenciasViewModel::class.java]
        savedInstanceState?.let { saved ->
            fun strings(key: String): Map<String,String> = saved.getBundle(key)?.let { b -> b.keySet().associateWith { b.getString(it).orEmpty() } } ?: emptyMap()
            vm.restore(TutorUiState(page=saved.getString("page",Pages.HOME),selected=saved.getString("selected"),
                query=saved.getString("query",""),category=saved.getString("category","Todas"),
                drafts=strings("drafts"),errors=strings("errors"),touched=saved.getStringArrayList("touched")?.toSet() ?: emptySet()))
            pickingStage=saved.getString("picking")
            photoTarget=saved.getString("photo_target")
        }
        onBackPressedDispatcher.addCallback(this,object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if(auth.state.value.session!=null && vm.ui.page==Pages.REFERENCES && refs.ui.editando!=null) { refs.cancelar(); return }
                if(auth.state.value.session==null || !vm.back()) { isEnabled=false; onBackPressedDispatcher.onBackPressed() }
            }
        })
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        Reminders.schedule(this)
        ContentSyncService.schedule(this)
        // Sesión: al entrar o salir se reinician los estados y se redibuja.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                var signature: Triple<String?,Boolean,Boolean>?=null
                auth.state.collect { state ->
                    val next=Triple(state.session,state.register,state.busy)
                    if(signature!=next) {
                        if(signature!=null && signature?.first!=state.session) {
                            vm.resetSession(); refs.reiniciarSesion()
                            Reminders.schedule(this@TutorScreenHost); ContentSyncService.schedule(this@TutorScreenHost)
                        }
                        signature=next
                        render()
                    }
                    authFields.forEach { (key,field) -> field.showResult(state.errors[key],state.errors.containsKey(key)) }
                    authError?.text=state.message
                }
            }
        }
        // Estado académico: StateFlow → interfaz. Solo se redibuja la pantalla cuando cambia «revision».
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.state.collect { state ->
                    if(revision!=state.revision) { revision=state.revision; render() }
                    fields.forEach { (key,field) -> field.showResult(state.errors[key],key in state.touched) }
                    deliveryError?.text=state.errors["delivery"].orEmpty()
                    syncStatus?.text=state.syncMessage
                    syncSpinner?.visibility=if(state.busy) View.VISIBLE else View.GONE
                    syncButton?.isEnabled=!state.busy
                    vm.stage(state.selected)?.let { stage ->
                        val done=vm.progress(stage).checked.size
                        checklistLabel?.text="Lista completada: $done/${stage.steps.size}"
                        checklistProgress?.let { UiAnimations.progress(it,done) }
                    }
                    if(lastMessage!=state.messageId) { lastMessage=state.messageId; if(state.message.isNotBlank()) toast(state.message) }
                }
            }
        }
        // Referencias (SQLite): su propio StateFlow.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                refs.state.collect { state ->
                    if(refsVersion!=state.version) { refsVersion=state.version; if(page==Pages.REFERENCES) render() }
                    refFields.forEach { (key,field) -> field.showResult(state.errores[key],key in state.tocados) }
                    refPreview?.let { preview -> cl.esucar.tutor.ui.referencias.showPreview(this@TutorScreenHost,preview) }
                    if(lastRefsMessage!=state.mensajeId) { lastRefsMessage=state.mensajeId; if(state.mensaje.isNotBlank()) toast(state.mensaje) }
                }
            }
        }
    }
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("page", page); outState.putString("selected", selected)
        outState.putString("query", query); outState.putString("category", category)
        outState.putString("picking", pickingStage)
        outState.putString("photo_target", photoTarget)
        outState.putBundle("drafts",Bundle().apply { vm.ui.drafts.forEach { (key,value) -> putString(key,value) } })
        outState.putBundle("errors",Bundle().apply { vm.ui.errors.forEach { (key,value) -> putString(key,value) } })
        outState.putStringArrayList("touched",ArrayList(vm.ui.touched))
    }

    internal companion object { const val CAMERA = Manifest.permission.CAMERA }
}
