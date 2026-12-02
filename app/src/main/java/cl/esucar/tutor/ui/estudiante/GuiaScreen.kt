package cl.esucar.tutor.ui.estudiante

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import cl.esucar.tutor.data.local.Catalog
import cl.esucar.tutor.domain.model.Chapter
import cl.esucar.tutor.ui.components.*
import cl.esucar.tutor.ui.navegacion.Pages
import cl.esucar.tutor.ui.navegacion.TutorScreenHost
import cl.esucar.tutor.ui.navegacion.navigate
import cl.esucar.tutor.ui.referencias.apaText
import cl.esucar.tutor.ui.theme.TutorTheme
import com.google.android.material.checkbox.MaterialCheckBox

/** Guía metodológica: capítulos I–V de la guía de ESUCAR, programa, lista final y referencias. */
internal fun TutorScreenHost.guide() {
        screenTitle("Guía metodológica", "Paso a paso por capítulo, con las preguntas frecuentes de la guía de ESUCAR.")
        val program = vm.program
        card(tint = pale) { box ->
            addText(box, "TU PROGRAMA", 12f, green, true)
            addText(box, "${program.title} · ${program.code}", 18f, ink, true)
            addText(box, "${program.cohort} · ${program.semester}", 14f, muted)
            button(box, "Ver programa de la asignatura") { navigate(Pages.PROGRAM) }
        }
        addText(content, "Capítulos del trabajo de título", 21f, ink, true)
        Catalog.chapters.forEach { chapter -> chapterCard(chapter) }
        card { box ->
            addText(box, "Lista de verificación antes de entregar", 19f, ink, true)
            addText(box, "Revísala antes de cada entrega. Tus marcas se guardan en este dispositivo.", 14f, muted)
            val checked = vm.finalChecked
            val counter = label("${checked.size}/${Catalog.finalChecklist.size} verificados", 14f, green, true)
            Catalog.finalChecklist.forEachIndexed { index, item ->
                box.addView(MaterialCheckBox(this).apply {
                    text = item; textSize = 15f; setTextColor(ink); minHeight = dp(48); isChecked = index in checked
                    setOnCheckedChangeListener { _, value -> vm.checkFinal(index, value); counter.text = "${vm.finalChecked.size}/${Catalog.finalChecklist.size} verificados" }
                })
            }
            box.addView(counter)
        }
        card { box ->
            addText(box, "Mis referencias APA 7", 19f, ink, true)
            addText(box, "Registra tus fuentes y obtén la referencia y la cita en formato APA 7.ª edición, la norma que usa ESUCAR.", 14f, muted)
            button(box, "Abrir mis referencias", true) { navigate(Pages.REFERENCES) }
        }
    }

private fun TutorScreenHost.chapterCard(chapter: Chapter) {
        val total = vm.faqsOf(chapter).size
        card { box ->
            val header = row()
            header.addView(label(chapter.number, 18f, Color.WHITE, true).apply {
                gravity = Gravity.CENTER; setPadding(0, 0, 0, 0)
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(TutorTheme.primary) }
                importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(dp(40), dp(40)))
            val texts = column().apply { setPadding(dp(12), 0, 0, 0) }
            texts.addView(label(if (chapter.number == "+") chapter.title else "Capítulo ${chapter.number} · ${chapter.title}", 18f, ink, true))
            texts.addView(label("$total preguntas", 13f, green, true))
            header.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
            box.addView(header)
            addText(box, chapter.purpose, 15f, muted)
            button(box, "Abrir capítulo") { navigate(Pages.GUIDE, chapter.id) }
        }
    }

/** Capítulo: propósito y sus preguntas agrupadas por apartado (orden de la guía). */
internal fun TutorScreenHost.chapterScreen(chapter: Chapter) {
        button(content, "‹ Volver a la guía") { navigate(Pages.GUIDE) }
        addText(content, if (chapter.number == "+") "GUÍA METODOLÓGICA" else "CAPÍTULO ${chapter.number}", 12f, green, true)
        content.addView(label(chapter.title, 28f, ink, true).also { androidx.core.view.ViewCompat.setAccessibilityHeading(it, true) })
        card(tint = pale) { addText(it, chapter.purpose, 16f, ink) }
        addText(content, "Si puedes responder todas las preguntas con evidencia de tu propio trabajo, el capítulo está completo. Confirma formato y extensión con la pauta de tu carrera y tu profesor guía.", 14f, muted)
        button(content, "Buscar dentro de este capítulo", true) { vm.searchIn(chapter.category) }
        val faqs = vm.faqsOf(chapter)
        faqs.groupBy { it.section.ifBlank { "Preguntas" } }.forEach { (section, items) ->
            addText(content, section, 19f, green, true)
            items.forEach { faqCard(content, it, showCategory = false) }
        }
        if (faqs.isEmpty()) addText(content, "No hay preguntas cargadas para este capítulo.", 15f, muted)
    }

/** Programa de asignatura transcrito del PDF institucional. */
internal fun TutorScreenHost.programScreen() {
        val program = vm.program
        button(content, "‹ Volver a la guía") { navigate(Pages.GUIDE) }
        addText(content, "PROGRAMA DE ASIGNATURA", 12f, green, true)
        content.addView(label(program.title, 28f, ink, true).also { androidx.core.view.ViewCompat.setAccessibilityHeading(it, true) })
        card(tint = pale) { box ->
            listOf("Código" to program.code, "Promoción" to program.cohort, "Semestre" to program.semester,
                "Carga" to program.hours, "Se dicta" to program.period).forEach { (key, value) ->
                val line = row()
                line.addView(label(key, 14f, green, true), LinearLayout.LayoutParams(dp(96), -2))
                line.addView(label(value, 15f, ink), LinearLayout.LayoutParams(0, -2, 1f))
                box.addView(line)
            }
        }
        card { addText(it, "Descripción", 19f, ink, true); addText(it, program.description, 15f) }
        program.units.forEach { unit ->
            card { box ->
                addText(box, unit.title, 18f, ink, true)
                unit.contents.forEachIndexed { i, item -> addText(box, "${i + 1}. $item", 15f) }
            }
        }
        card { box ->
            addText(box, "Evaluación", 19f, ink, true)
            program.evaluation.forEach { addText(box, "• $it", 15f) }
            button(box, "Ver mis entregas") { navigate(Pages.DELIVERIES) }
        }
        card { box ->
            addText(box, "Bibliografía del programa", 19f, ink, true)
            program.bibliography.forEach { box.addView(label("", 14f, ink).apply { text = apaText(it); setPadding(0, dp(4), 0, dp(8)) }) }
            button(box, "Agregar a mis referencias") { refs.importar(program.bibliography) }
        }
        addText(content, "Cambia tu programa en Perfil. Trabajo de Título III: el material entregado por ESUCAR no incluye su programa.", 13f, muted)
    }
