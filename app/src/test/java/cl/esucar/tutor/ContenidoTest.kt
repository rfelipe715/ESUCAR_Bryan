package cl.esucar.tutor

import android.content.Context
import cl.esucar.tutor.data.local.Catalog
import cl.esucar.tutor.data.repository.AuthRepository
import cl.esucar.tutor.data.repository.Repository
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Contenido institucional incluido en la app (assets/faq_esucar.json y Catalog). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ContenidoTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test fun bundledGuideHas120QuestionsGroupedByChapter() {
        val faqs = Repository.bundledFaqs(context)
        assertEquals(120, faqs.size)
        val expected = mapOf("cap1" to 26, "cap2" to 24, "cap3" to 27, "cap4" to 21, "cap5" to 16, "trans" to 6)
        expected.forEach { (id, count) -> assertEquals(id, count, faqs.count { it.category == Catalog.chapter(id)!!.category }) }
        assertTrue(faqs.all { it.section.isNotBlank() && it.question.startsWith("¿") })
        assertTrue(faqs.any { it.answer.contains("APA 7.ª edición") })
    }

    @Test fun repositoryMergesGuideAppQuestionsAndRemoteWithoutDuplicates() {
        context.getSharedPreferences("auth_v1", Context.MODE_PRIVATE).edit().clear().commit()
        AuthRepository(context).register("Ana", "contenido@example.org", "ClaveSegura123")
        val repo = Repository(context)
        assertEquals(120 + Catalog.faqs.size, repo.faqs().size)
        // Repetida en la misma categoría de la guía: no se duplica.
        repo.cacheFaqs("""{"faqs":[{"question":"¿Qué norma de citación uso?","category":"Cap. II · Marco teórico","answer":"Duplicada"},
            {"question":"Pregunta nueva","category":"Remota","answer":"Respuesta","section":"Docente"}]}""")
        val all = repo.faqs()
        assertEquals(120 + Catalog.faqs.size + 1, all.size)
        assertEquals("Docente", all.first { it.question == "Pregunta nueva" }.section)
    }

    @Test fun newAccountDefaultsToTt2AndProjectsPastOfficialDates() {
        context.getSharedPreferences("auth_v1", Context.MODE_PRIVATE).edit().clear().commit()
        AuthRepository(context).register("Ana", "fechas@example.org", "ClaveSegura123")
        val repo = Repository(context)
        assertEquals("tt2_2025", repo.program)
        val today = LocalDate.now()
        Catalog.stages.filter { it.program == repo.program }.forEach { stage ->
            val date = repo.progress(stage).date
            if (stage.officialDate != null && !stage.officialDate!!.isBefore(today)) assertEquals(stage.officialDate, date)
            else assertEquals(today.plusDays(stage.days), date)
        }
    }
}
