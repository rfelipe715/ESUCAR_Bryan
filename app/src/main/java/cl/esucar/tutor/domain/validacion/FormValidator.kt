package cl.esucar.tutor.domain.validacion

import cl.esucar.tutor.domain.model.*
import java.net.URI
import java.time.LocalDate

// Tipo de campo: decide qué regla aplica validate(). Las pantallas lo pasan junto al texto escrito.
enum class FieldKind { NAME, NOTES, FEEDBACK, FORMAT, RUBRIC, ENDPOINT, DATE, SEARCH }

/** Reglas puras, compartidas por formularios y acciones. No importa clases de Android. */
object FormValidator {
    fun validate(kind: FieldKind, raw: String): String? {
        val value = raw.trim()
        // any { } devuelve true si al menos un carácter cumple la condición. `it` es cada carácter.
        if (raw.any { it.isISOControl() && it != '\n' && it != '\r' && it != '\t' }) return "Elimina los caracteres de control."
        // `when (kind)` sobre un enum y sin else: el compilador verifica que estén todos los FieldKind.
        // Los `when { ... }` interiores (sin argumento) funcionan como una cadena if / else if (guía §7).
        // Como devuelven String?, cada rama termina en un mensaje de error o en `null` (válido).
        return when (kind) {
            FieldKind.NAME -> when {
                value.length !in 2..60 -> "Escribe entre 2 y 60 caracteres."
                !value.any { it.isLetter() } -> "Incluye al menos una letra en el nombre."
                else -> null
            }
            // Varias constantes pueden compartir una rama separándolas con coma.
            FieldKind.NOTES, FieldKind.FEEDBACK -> if (raw.length > 2000) "Máximo 2000 caracteres; actualmente ${raw.length}." else null
            FieldKind.FORMAT -> if (value.length !in 10..2000) "Describe el formato con entre 10 y 2000 caracteres." else null
            FieldKind.RUBRIC -> when {
                value.isBlank() -> "Agrega al menos un criterio."
                value.lines().size > 12 -> "Incluye como máximo 12 criterios."
                value.lines().any { it.trim().length !in 5..200 } -> "Cada línea debe tener un criterio de 5 a 200 caracteres."
                else -> null
            }
            FieldKind.ENDPOINT -> when {
                value.isEmpty() -> null // Es opcional: vacío desactiva la actualización.
                value.length > 2048 -> "La URL no puede superar 2048 caracteres."
                // runCatching + getOrDefault(false): si URI(value) lanza excepción, la URL se considera inválida.
                // `uri.host.isNullOrBlank()` acepta un String? y es true si es null, vacío o solo espacios.
                !runCatching { val uri=URI(value); uri.scheme=="https" && !uri.host.isNullOrBlank() && uri.userInfo==null && uri.fragment==null }.getOrDefault(false) -> "Usa una URL HTTPS completa, sin credenciales ni fragmentos."
                else -> null
            }
            FieldKind.DATE -> when {
                !value.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) -> "Usa el formato AAAA-MM-DD, por ejemplo 2026-12-15."
                runCatching { LocalDate.parse(value) }.isFailure -> "La fecha no existe. Revisa el día y el mes."
                else -> null
            }
            FieldKind.SEARCH -> if (raw.length > 120) "Busca con un máximo de 120 caracteres." else null
        }
    }

    // Devuelve el motivo por el que NO se permite un cambio de estado, o null si se permite.
    // `stage.steps.indices` es el rango 0..(n-1); containsAll pregunta si TODOS los pasos están marcados.
    fun transition(role: Role, progress: Progress, target: DeliveryStatus, stage: Stage, feedback: String): String? {
        if (role == Role.TEACHER && target == DeliveryStatus.IN_PROGRESS && feedback.trim().length < 10)
            return "Describe las correcciones con al menos 10 caracteres."
        if (!Rules.canChange(role, progress.status, target, progress.checked.containsAll(stage.steps.indices.toList()))) {
            return if (role == Role.STUDENT && progress.status == DeliveryStatus.IN_PROGRESS && target == DeliveryStatus.SUBMITTED)
                "Completa todos los puntos de la lista antes de registrar la entrega."
            else "Este cambio de estado no está permitido para el perfil y estado actuales."
        }
        return null
    }
}
