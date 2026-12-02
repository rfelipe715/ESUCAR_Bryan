package cl.esucar.tutor.domain.model

import java.text.Normalizer
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class DeliveryStatus(val label: String) {
    NOT_STARTED("Por iniciar"), IN_PROGRESS("En desarrollo"), SUBMITTED("Enviado"), APPROVED("Aprobado")
}
enum class Role { STUDENT, TEACHER }

/** Programa de asignatura entregado por ESUCAR (PDF en la carpeta material). */
data class Program(
    val id: String, val course: Int, val title: String, val code: String, val cohort: String,
    val semester: String, val hours: String, val period: String, val description: String,
    val units: List<ProgramUnit>, val evaluation: List<String>, val bibliography: List<Referencia>
)
data class ProgramUnit(val title: String, val contents: List<String>)

/**
 * Hito evaluado de un programa. [officialDate] proviene del Calendario Académico 2026;
 * [days] es el desfase desde el inicio de clases y sirve para proyectar la fecha cuando la oficial ya pasó.
 */
data class Stage(
    val id: String, val program: String, val course: Int, val title: String, val description: String,
    val format: String, val steps: List<String>, val rubric: List<String>, val days: Long,
    val weight: String = "", val officialDate: LocalDate? = null, val officialEnd: LocalDate? = null,
    val units: List<String> = emptyList(), val chapters: List<String> = emptyList()
)

/** Capítulo de la Guía metodológica; sus preguntas son las FAQ cuya categoría coincide con [category]. */
data class Chapter(val id: String, val number: String, val title: String, val category: String, val purpose: String)

data class AcademicEvent(val title: String, val start: LocalDate, val end: LocalDate = start, val thesis: Boolean = false)

data class Faq(val question: String, val category: String, val answer: String, val section: String = "")

data class Progress(val status: DeliveryStatus = DeliveryStatus.NOT_STARTED, val date: LocalDate,
    val notes: String = "", val feedback: String = "", val checked: Set<Int> = emptySet(),
    val attachment: String = "", val photo: String = "")

object Rules {
    fun normalize(value: String) = Normalizer.normalize(value.lowercase(java.util.Locale.ROOT), Normalizer.Form.NFD)
        .replace("\\p{M}+".toRegex(), "")
    fun matches(faq: Faq, query: String, category: String): Boolean =
        (category == "Todas" || category == faq.category) &&
            normalize("${faq.question} ${faq.answer} ${faq.category} ${faq.section}").contains(normalize(query.trim()))
    fun canChange(role: Role, from: DeliveryStatus, to: DeliveryStatus, complete: Boolean): Boolean = when (role) {
        Role.STUDENT -> (from == DeliveryStatus.NOT_STARTED && to == DeliveryStatus.IN_PROGRESS) ||
            (from == DeliveryStatus.IN_PROGRESS && to == DeliveryStatus.SUBMITTED && complete)
        Role.TEACHER -> from == DeliveryStatus.SUBMITTED && (to == DeliveryStatus.APPROVED || to == DeliveryStatus.IN_PROGRESS)
    }
    fun overdue(progress: Progress, today: LocalDate) = progress.date < today &&
        progress.status != DeliveryStatus.APPROVED && progress.status != DeliveryStatus.SUBMITTED

    /** Usa la fecha oficial si aún no pasó al crear la cuenta; si pasó, proyecta el hito desde ese día. */
    fun defaultDate(stage: Stage, start: LocalDate): LocalDate =
        stage.officialDate?.takeIf { !it.isBefore(start) } ?: start.plusDays(stage.days)

    fun daysUntil(date: LocalDate, today: LocalDate) = ChronoUnit.DAYS.between(today, date)

    fun countdown(date: LocalDate, today: LocalDate): String = when (val days = daysUntil(date, today)) {
        0L -> "Vence hoy"
        1L -> "Vence mañana"
        in 2..Long.MAX_VALUE -> "Faltan $days días"
        -1L -> "Venció ayer"
        else -> "Venció hace ${-days} días"
    }

    /** Eventos que aún no terminan, ordenados por fecha. */
    fun upcoming(events: List<AcademicEvent>, today: LocalDate, onlyThesis: Boolean = false) =
        events.filter { !it.end.isBefore(today) && (!onlyThesis || it.thesis) }.sortedBy { it.start }
}
