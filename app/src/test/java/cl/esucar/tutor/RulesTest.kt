package cl.esucar.tutor

import cl.esucar.tutor.domain.model.*
import cl.esucar.tutor.domain.validacion.*
import cl.esucar.tutor.domain.repository.*
import cl.esucar.tutor.data.local.Catalog

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class RulesTest {
    @Test fun studentCannotApproveOrSkipStages() {
        assertFalse(Rules.canChange(Role.STUDENT, DeliveryStatus.IN_PROGRESS, DeliveryStatus.APPROVED, true))
        assertFalse(Rules.canChange(Role.STUDENT, DeliveryStatus.NOT_STARTED, DeliveryStatus.SUBMITTED, true))
        assertFalse(Rules.canChange(Role.STUDENT, DeliveryStatus.IN_PROGRESS, DeliveryStatus.SUBMITTED, false))
        assertTrue(Rules.canChange(Role.STUDENT, DeliveryStatus.IN_PROGRESS, DeliveryStatus.SUBMITTED, true))
    }
    @Test fun teacherReviewsOnlySubmittedWork() {
        assertTrue(Rules.canChange(Role.TEACHER, DeliveryStatus.SUBMITTED, DeliveryStatus.APPROVED, true))
        assertTrue(Rules.canChange(Role.TEACHER, DeliveryStatus.SUBMITTED, DeliveryStatus.IN_PROGRESS, false))
        assertFalse(Rules.canChange(Role.TEACHER, DeliveryStatus.NOT_STARTED, DeliveryStatus.APPROVED, true))
    }
    @Test fun searchIgnoresAccentsAndCaseButHonorsCategory() {
        val faq = Faq("¿Cómo cito?", "Citación", "Revisa la norma académica.")
        assertTrue(Rules.matches(faq, " CITACION ", "Todas"))
        assertTrue(Rules.matches(faq, "academica", "Citación"))
        assertFalse(Rules.matches(faq, "cito", "Formato"))
        assertFalse(Rules.matches(faq, "inexistente", "Todas"))
    }
    @Test fun submittedAndApprovedWorkIsNotOverdue() {
        val today = LocalDate.of(2026, 11, 5)
        val previous = Progress(date = today.minusDays(1))
        assertTrue(Rules.overdue(previous, today))
        assertFalse(Rules.overdue(previous.copy(status = DeliveryStatus.SUBMITTED), today))
        assertFalse(Rules.overdue(previous.copy(status = DeliveryStatus.APPROVED), today))
        assertFalse(Rules.overdue(previous.copy(date = today), today))
    }
    @Test fun catalogHasUniqueIdsAndEveryProgramHasStages() {
        assertEquals(Catalog.stages.size, Catalog.stages.map { it.id }.distinct().size)
        assertEquals(Catalog.programs.map { it.id }.toSet(), Catalog.stages.map { it.program }.toSet())
        assertTrue(Catalog.stages.all { it.steps.isNotEmpty() && it.rubric.isNotEmpty() })
        assertTrue(Catalog.programs.all { it.units.isNotEmpty() && it.evaluation.isNotEmpty() && it.bibliography.isNotEmpty() })
    }
    @Test fun officialStageDatesComeFromTheAcademicCalendar() {
        val thesisDates = Catalog.calendar.filter { it.thesis }.map { it.start }.toSet()
        Catalog.stages.mapNotNull { it.officialDate }.forEach { assertTrue("Fecha $it no está en el calendario", it in thesisDates) }
        // Evaluación del programa 20.4: 20 % + 30 % + 50 % (informe y defensa).
        assertEquals(listOf("20 %", "30 %"), Catalog.stages.filter { it.program == "tt2_2025" }.take(2).map { it.weight })
    }
    @Test fun defaultDateUsesOfficialDateOnlyWhenItHasNotPassed() {
        val topic = Catalog.stages.first { it.id == "t1b_tema" }
        assertEquals(LocalDate.of(2026, 12, 7), Rules.defaultDate(topic, LocalDate.of(2026, 12, 2)))
        val start = LocalDate.of(2026, 12, 8)
        assertEquals(start.plusDays(topic.days), Rules.defaultDate(topic, start))
        val noOfficial = Catalog.stages.first { it.officialDate == null }
        assertEquals(start.plusDays(noOfficial.days), Rules.defaultDate(noOfficial, start))
    }
    @Test fun countdownDescribesRemainingAndPastDays() {
        val today = LocalDate.of(2026, 12, 2)
        assertEquals("Vence hoy", Rules.countdown(today, today))
        assertEquals("Vence mañana", Rules.countdown(today.plusDays(1), today))
        assertEquals("Faltan 5 días", Rules.countdown(today.plusDays(5), today))
        assertEquals("Venció hace 3 días", Rules.countdown(today.minusDays(3), today))
    }
    @Test fun upcomingKeepsEventsThatHaveNotEndedAndFiltersThesis() {
        val today = LocalDate.of(2026, 12, 9)
        val upcoming = Rules.upcoming(Catalog.calendar, today)
        assertTrue(upcoming.any { it.title.startsWith("Exámenes semestrales") })
        assertTrue(upcoming.all { !it.end.isBefore(today) })
        assertEquals(upcoming.sortedBy { it.start }, upcoming)
        assertTrue(Rules.upcoming(Catalog.calendar, today, onlyThesis = true).all { it.thesis })
    }
    @Test fun searchAlsoMatchesSection() {
        val faq = Faq("¿Qué es?", "Cap. I · Planteamiento del problema", "Respuesta.", "Pregunta de investigación")
        assertTrue(Rules.matches(faq, "investigacion", "Todas"))
    }
}
