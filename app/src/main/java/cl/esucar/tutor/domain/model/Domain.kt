package cl.esucar.tutor.domain.model


import java.text.Normalizer
import java.time.LocalDate

// Kotlin: un enum puede tener constructor y propiedades. DeliveryStatus.SUBMITTED.label == "Enviado".
// Además todo enum trae `.name` ("SUBMITTED") y `valueOf("SUBMITTED")`, que Repository usa para guardar y leer.
enum class DeliveryStatus(val label: String) {
    NOT_STARTED("Por iniciar"), IN_PROGRESS("En desarrollo"), SUBMITTED("Enviado"), APPROVED("Aprobado")
}
enum class Role { STUDENT, TEACHER }
// Kotlin: `data class` genera automáticamente equals(), hashCode(), toString(), copy() y componentN().
// Los parámetros `val` del constructor son propiedades de solo lectura: el objeto es inmutable (guía §3.1).
data class Stage(val id: String, val course: Int, val title: String, val description: String,
    val format: String, val steps: List<String>, val rubric: List<String>, val days: Long)
data class Faq(val question: String, val category: String, val answer: String)
// Valores por defecto: `Progress(date = fecha)` crea un avance "Por iniciar", sin notas ni checks.
// Para "modificar" un Progress se crea una copia: `p.copy(notes = "nuevo")`; el original no cambia.
data class Progress(val status: DeliveryStatus = DeliveryStatus.NOT_STARTED, val date: LocalDate,
    val notes: String = "", val feedback: String = "", val checked: Set<Int> = emptySet(), val attachment: String = "")

// Kotlin: `object` declara un singleton: una sola instancia, creada la primera vez que se usa.
// Se llama directamente, Rules.overdue(...). Reemplaza a las clases "Utils" con métodos static de Java.
object Rules {
    // Función de expresión única: `fun f(x) = expresión`, sin llaves ni return; el tipo de retorno se infiere.
    // Quita tildes: NFD separa "á" en "a" + acento, y la regex de marcas (p{M}) elimina los acentos.
    fun normalize(value: String) = Normalizer.normalize(value.lowercase(java.util.Locale.ROOT), Normalizer.Form.NFD)
        .replace("\\p{M}+".toRegex(), "")
    // "${faq.question} ..." es una plantilla de string: inserta el valor de cada expresión dentro del texto.
    fun matches(faq: Faq, query: String, category: String): Boolean =
        (category == "Todas" || category == faq.category) && normalize("${faq.question} ${faq.answer} ${faq.category}").contains(normalize(query.trim()))
    // Kotlin: `when` usado como expresión devuelve un valor. Como cubre todos los valores del enum Role, no
    // necesita `else`: si mañana se agrega Role.ADMIN, el compilador obligará a tratarlo aquí (guía §7).
    fun canChange(role: Role, from: DeliveryStatus, to: DeliveryStatus, complete: Boolean): Boolean = when (role) {
        Role.STUDENT -> (from == DeliveryStatus.NOT_STARTED && to == DeliveryStatus.IN_PROGRESS) ||
            (from == DeliveryStatus.IN_PROGRESS && to == DeliveryStatus.SUBMITTED && complete)
        Role.TEACHER -> from == DeliveryStatus.SUBMITTED && (to == DeliveryStatus.APPROVED || to == DeliveryStatus.IN_PROGRESS)
    }
    // `progress.date < today` funciona porque LocalDate es Comparable: Kotlin traduce `<` a compareTo().
    fun overdue(progress: Progress, today: LocalDate) = progress.date < today &&
        progress.status != DeliveryStatus.APPROVED && progress.status != DeliveryStatus.SUBMITTED
}
