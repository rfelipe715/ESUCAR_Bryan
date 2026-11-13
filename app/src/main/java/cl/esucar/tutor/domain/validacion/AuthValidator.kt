package cl.esucar.tutor.domain.validacion

object AuthValidator {
    // Convención del proyecto: los validadores devuelven String?. `null` significa "válido";
    // un texto es el mensaje de error que se mostrará bajo el campo (guía §2).
    // En Kotlin `if` es una expresión que devuelve valor; por eso no existe el ternario `cond ? a : b`.
    fun email(value: String): String? = if(value.trim().length <= 254 && value.trim().matches(Regex("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))) null else "Escribe un correo válido."
    // `value.length in 8..128`: rango cerrado, incluye 8 y 128.
    fun password(value: String): String? = if(value.length in 8..128) null else "Usa una contraseña de 8 a 128 caracteres."
}
