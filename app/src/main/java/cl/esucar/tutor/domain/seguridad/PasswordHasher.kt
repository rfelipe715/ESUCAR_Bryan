package cl.esucar.tutor.domain.seguridad

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

// object: singleton sin estado; se usa como PasswordHasher.hash(...) y PasswordHasher.verify(...).
object PasswordHasher {
    // PBKDF2 con 120.000 iteraciones: es lento A PROPÓSITO (dificulta adivinar contraseñas por fuerza bruta).
    // Por eso LoginViewModel lo ejecuta fuera del hilo principal, con Dispatchers.IO (guía §10.6).
    private fun derive(password: String,salt: ByteArray): ByteArray {
        val spec=PBEKeySpec(password.toCharArray(),salt,120000,256)
        // Kotlin: `try` es una expresión; su valor es el de la última línea del bloque.
        // `finally` se ejecuta siempre y borra la contraseña de la memoria.
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded } finally { spec.clearPassword() }
    }
    // joinToString("") { ... }: transforma cada byte con la lambda y los une sin separador.
    // "%02x".format(it) escribe el byte como 2 dígitos hexadecimales. `it` es el parámetro implícito de la lambda.
    private fun hex(bytes: ByteArray)=bytes.joinToString("") { "%02x".format(it) }
    // chunked(2) parte el texto en trozos de 2 caracteres ("a1", "f3", ...); toInt(16) los lee en base 16.
    private fun bytes(hex: String)=hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    // Kotlin: `also { }` ejecuta un bloque con el objeto como `it` y devuelve el MISMO objeto
    // (aquí, el arreglo de la sal ya rellenado con bytes aleatorios). Guía §6.
    fun hash(password: String): String {
        val salt=ByteArray(16).also { SecureRandom().nextBytes(it) }
        return "${hex(salt)}:${hex(derive(password,salt))}"
    }
    // runCatching { ... } ejecuta el bloque y captura cualquier excepción dentro de un Result (guía §9).
    // getOrDefault(false): si algo falló (texto guardado mal formado), la verificación devuelve false.
    // MessageDigest.isEqual compara en tiempo constante para no filtrar información por la duración.
    fun verify(password: String,stored: String): Boolean = runCatching {
        val parts=stored.split(':'); MessageDigest.isEqual(derive(password,bytes(parts[0])),bytes(parts[1]))
    }.getOrDefault(false)
}
