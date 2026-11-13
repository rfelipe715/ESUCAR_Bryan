package cl.esucar.tutor.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.esucar.tutor.data.repository.AuthRepository
import cl.esucar.tutor.domain.validacion.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/**
 * Estado COMPLETO de la pantalla de login en un solo objeto inmutable.
 * La pantalla no guarda nada por su cuenta: dibuja lo que diga este estado (guía §13.2).
 * `session: String? = null` es el correo con sesión activa; null significa "mostrar el login".
 */
data class LoginState(val email: String="",val name: String="",val password: String="",val confirmation: String="",
    val register: Boolean=false,val busy: Boolean=false,val errors: Map<String,String> = emptyMap(),val message: String="",val session: String?=null)

class LoginViewModel(private val repository: AuthRepository) : ViewModel() {
    // Flow: patrón "backing property" (propiedad de respaldo).
    //  - `mutable` (MutableStateFlow) es privado: solo este ViewModel puede cambiar el estado.
    //  - `state` (StateFlow, de solo lectura) es lo que observa la Activity con collect.
    // Un StateFlow siempre tiene un valor actual (`state.value`) y avisa a sus observadores cuando cambia.
    private val mutable=MutableStateFlow(LoginState(session=repository.currentEmail))
    val state=mutable.asStateFlow()
    fun edit(key: String,value: String) {
        val s=state.value
        // `when(key)` con Strings, usado como expresión; `else` cubre el campo "confirmation".
        val error=when(key) { "email" -> AuthValidator.email(value); "password" -> AuthValidator.password(value); "name" -> FormValidator.validate(FieldKind.NAME,value); else -> if(value!=s.password) "Las contraseñas no coinciden." else null }
        // copy(...) crea un LoginState NUEVO cambiando solo los campos indicados (guía §3.1).
        // `s.errors - key` y `s.errors + (key to error)` devuelven Maps nuevos; no modifican el original.
        // `key to error` crea un Pair(clave, valor) usando la función infija `to` (guía §5.10).
        // Asignar `mutable.value = ...` publica el nuevo estado a todos los que lo están recolectando.
        mutable.value=when(key) { "email"->s.copy(email=value); "name"->s.copy(name=value); "password"->s.copy(password=value); else->s.copy(confirmation=value) }
            .copy(errors=if(error==null) s.errors-key else s.errors+(key to error),message="")
    }
    fun mode(register: Boolean) { if(!state.value.busy) mutable.value=LoginState(register=register,email=state.value.email) }
    /**
     * Ejemplo central de corrutinas del proyecto (guía §12.6):
     * 1) Valida en el hilo principal (es rápido).
     * 2) Publica busy=true para mostrar el indicador de carga y deshabilitar los botones.
     * 3) Lanza una corrutina; el trabajo pesado (PBKDF2 + disco) se envía a Dispatchers.IO.
     * 4) Al volver de withContext, el código continúa en el hilo principal y publica el resultado.
     */
    fun submit() {
        // `s` es una "foto" del estado actual. La corrutina de más abajo también la usa (la captura).
        val s=state.value; if(s.busy) return
        val errors=mutableMapOf<String,String>()
        // `?.let { }`: solo si el validador devolvió un error (no null) se agrega al mapa; `it` es el mensaje.
        AuthValidator.email(s.email)?.let { errors["email"]=it }
        AuthValidator.password(s.password)?.let { errors["password"]=it }
        if(s.register) {
            FormValidator.validate(FieldKind.NAME,s.name)?.let { errors["name"]=it }
            if(s.confirmation!=s.password) errors["confirmation"]="Las contraseñas no coinciden."
        }
        if(errors.isNotEmpty()) { mutable.value=s.copy(errors=errors); return }
        mutable.value=s.copy(busy=true,errors=emptyMap(),message="")
        // viewModelScope: ámbito de corrutinas ligado al ViewModel. Si el ViewModel se destruye (onCleared),
        // las corrutinas lanzadas aquí se cancelan solas. launch { } inicia la corrutina y NO espera:
        // submit() termina de inmediato y la interfaz sigue respondiendo mientras tanto.
        viewModelScope.launch {
            // withContext(Dispatchers.IO) es una función `suspend`: SUSPENDE esta corrutina (sin bloquear el hilo
            // principal), ejecuta el bloque en un hilo de IO y, al terminar, la reanuda en el hilo original (Main).
            // runCatching convierte la excepción lanzada por register/login (require/check) en un Result.
            val result=withContext(Dispatchers.IO) { runCatching { if(s.register) repository.register(s.name,s.email,s.password) else repository.login(s.email,s.password) } }
            // De vuelta en el hilo principal. Si falló, el mensaje de la excepción (p. ej. "Correo o contraseña
            // incorrectos.") llega a la pantalla, y se borran las contraseñas escritas.
            mutable.value=if(result.isSuccess) LoginState(session=repository.currentEmail) else s.copy(password="",confirmation="",message=result.exceptionOrNull()?.message ?: "No se pudo ingresar.")
        }
    }
    fun logout() { if(!state.value.busy) { repository.logout(); mutable.value=LoginState() } }
}
