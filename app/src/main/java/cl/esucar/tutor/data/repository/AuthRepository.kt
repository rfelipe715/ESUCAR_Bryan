package cl.esucar.tutor.data.repository

import android.content.Context
import cl.esucar.tutor.domain.seguridad.PasswordHasher
import cl.esucar.tutor.domain.validacion.AuthValidator
import cl.esucar.tutor.domain.validacion.FormValidator
import cl.esucar.tutor.domain.validacion.FieldKind
import java.util.Locale
import org.json.JSONObject

/** Cuentas locales del MVP; no valida identidad ni roles de la institución. */
// Kotlin: `private val context` en el constructor declara el parámetro Y una propiedad privada a la vez.
class AuthRepository(private val context: Context) {
    // SharedPreferences: archivo clave-valor privado de la app. "auth_v1" guarda las cuentas y la sesión.
    private val prefs=context.getSharedPreferences("auth_v1",Context.MODE_PRIVATE)
    // Kotlin: propiedad con getter personalizado (`get() = ...`). No almacena nada: se recalcula en CADA lectura.
    // `String?` indica que puede ser null (no hay sesión). `?.takeIf { }` devuelve el valor si cumple la
    // condición, o null si no: la sesión solo vale si la cuenta todavía existe. "account_$it" es una plantilla.
    val currentEmail: String? get()=prefs.getString("session",null)?.takeIf { prefs.contains("account_$it") }
    private fun normalized(email: String)=email.trim().lowercase(Locale.ROOT)
    // Nombre de archivo derivado del correo con SHA-256 (así el correo no aparece como nombre de archivo).
    private fun key(email: String)=java.security.MessageDigest.getInstance("SHA-256").digest(email.toByteArray()).joinToString("") { "%02x".format(it) }
    // `?.let { } ?: "tutor_v1"`: si hay sesión, arma el nombre del archivo de esa cuenta; si es null, usa el
    // archivo antiguo (operador Elvis `?:`, guía §2). Repository lee esta propiedad para saber dónde guardar.
    val dataFile: String get()=currentEmail?.let { "tutor_user_${key(it)}" } ?: "tutor_v1"
    // @Synchronized: solo un hilo a la vez puede ejecutar este método en ESTA instancia. register/login se
    // ejecutan en Dispatchers.IO (ver LoginViewModel.submit). require/check lanzan excepciones cuyo mensaje
    // termina mostrándose al usuario (guía §9).
    @Synchronized fun register(name: String,email: String,password: String) {
        require(FormValidator.validate(FieldKind.NAME,name)==null && AuthValidator.email(email)==null && AuthValidator.password(password)==null) { "Revisa los campos del formulario." }
        val address=normalized(email)
        require(!prefs.contains("account_$address")) { "Ya existe una cuenta local con este correo. Inicia sesión." }
        val record=JSONObject().put("name",name.trim()).put("hash",PasswordHasher.hash(password))
        // commit() escribe de forma síncrona y devuelve Boolean; check(...) lanza IllegalStateException si es false.
        check(prefs.edit().putString("account_$address",record.toString()).commit()) { "No se pudo guardar la cuenta." }
        // Una sola migración del avance anterior a la primera cuenta local.
        val target=context.getSharedPreferences("tutor_user_${key(address)}",Context.MODE_PRIVATE).edit()
        if(!prefs.getBoolean("legacy_migrated",false)) {
            // Kotlin: `forEach { (k,v) -> ... }` desestructura cada entrada del Map en clave y valor.
            // `is String ->` es un smart cast: dentro de esa rama `v` ya se trata como String sin cast explícito.
            context.getSharedPreferences("tutor_v1",Context.MODE_PRIVATE).all.forEach { (k,v) -> when(v) { is String -> target.putString(k,v); is Boolean -> target.putBoolean(k,v) } }
            prefs.edit().putBoolean("legacy_migrated",true).commit()
        }
        target.putString("name",name.trim()).putString("role","STUDENT").commit()
        check(prefs.edit().putString("session",address).commit()) { "No se pudo iniciar la sesión." }
    }
    @Synchronized fun login(email: String,password: String) {
        val address=normalized(email)
        val record=prefs.getString("account_$address",null)
        // record?.let { }: solo parsea el JSON si record no es null; si la cuenta no existe, hash queda null.
        val hash=record?.let { JSONObject(it).getString("hash") }
        require(hash!=null && PasswordHasher.verify(password,hash)) { "Correo o contraseña incorrectos." }
        check(prefs.edit().putString("session",address).commit()) { "No se pudo guardar la sesión." }
    }
    fun logout() { prefs.edit().remove("session").commit() }
}
