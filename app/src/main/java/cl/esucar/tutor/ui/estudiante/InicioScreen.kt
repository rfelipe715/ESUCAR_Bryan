package cl.esucar.tutor.ui.estudiante

import android.graphics.Color
import android.widget.LinearLayout
import cl.esucar.tutor.domain.model.AcademicEvent
import cl.esucar.tutor.domain.model.Rules
import cl.esucar.tutor.domain.model.Stage
import cl.esucar.tutor.ui.components.*
import cl.esucar.tutor.ui.navegacion.Pages
import cl.esucar.tutor.ui.navegacion.TutorScreenHost
import cl.esucar.tutor.ui.navegacion.navigate
import cl.esucar.tutor.ui.theme.TutorTheme
import com.google.android.material.progressindicator.LinearProgressIndicator
import java.time.LocalDate

private val months = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")
internal fun shortDate(date: LocalDate) = "${date.dayOfMonth} ${months[date.monthValue - 1]}"
/** «7 dic» o «7 al 11 dic» / «22 jun al 3 jul». */
internal fun dateRange(start: LocalDate, end: LocalDate) = when {
    start == end -> shortDate(start)
    start.month == end.month -> "${start.dayOfMonth} al ${shortDate(end)}"
    else -> "${shortDate(start)} al ${shortDate(end)}"
}

internal fun TutorScreenHost.home() {
        val greeting = row()
        avatar(greeting, vm.photo, vm.name, 56)
        val texts = column().apply { setPadding(dp(14), 0, 0, 0) }
        texts.addView(label("Hola, ${vm.name}", 26f, ink, true).also { androidx.core.view.ViewCompat.setAccessibilityHeading(it, true) })
        texts.addView(label("Cada avance cuenta. Este es tu panorama de hoy.", 15f, muted))
        greeting.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
        content.addView(greeting, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })

        val approved = vm.approved
        val total = vm.stages.size
        card(tint = green) { box ->
            addText(box, "MI RUTA ACADÉMICA", 12f, Color.WHITE, true)
            addText(box, "$approved de $total hitos aprobados", 25f, Color.WHITE, true)
            box.addView(LinearProgressIndicator(this).apply {
                max = total; trackCornerRadius = dp(6); trackThickness = dp(10)
                setIndicatorColor(Color.rgb(204, 230, 143)); trackColor = Color.argb(70, 255, 255, 255)
                UiAnimations.progress(this, approved)
                contentDescription = "$approved de $total hitos aprobados"
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4); bottomMargin = dp(6) })
            addText(box, "${vm.program.title} · ${vm.program.code} · ${vm.program.period}", 14f, Color.WHITE)
        }

        val late = vm.overdue
        if (late > 0) card(tint = TutorTheme.warningBg) {
            addText(it, "⚠ $late hito(s) con fecha vencida", 16f, TutorTheme.warningInk, true)
            addText(it, "Revisa tu lista de avance y acuerda un plan con tu profesor guía.", 15f, TutorTheme.warningInk)
        }

        addText(content, "Próxima entrega", 21f, ink, true)
        val next = vm.next
        if (next == null) card { addText(it, "¡Ruta completada! Todos tus hitos están aprobados.", 18f, green, true) }
        else stageCard(next)

        val events = vm.upcomingEvents(limit = 3, onlyThesis = false)
        card { box ->
            addText(box, "Próximas fechas ESUCAR", 19f, ink, true)
            if (events.isEmpty()) addText(box, "No quedan actividades en el Calendario Académico 2026.", 15f, muted)
            events.forEach { eventRow(box, it) }
            button(box, "Ver calendario académico") { navigate(Pages.CALENDAR) }
        }

        button(content, "Explorar guía metodológica", true) { navigate(Pages.GUIDE) }
        button(content, "Mis referencias APA 7") { navigate(Pages.REFERENCES) }
        button(content, "Resolver una duda") { navigate(Pages.FAQ) }
        addText(content, "PROTOTIPO ACADÉMICO · Funciona sin conexión", 12f, muted, true)
        addText(content, "Contenido basado en los programas, la Guía metodológica y el Calendario Académico 2026 entregados por ESUCAR. No es una aplicación oficial de Carabineros de Chile.", 14f, muted)
    }

/** Fila de evento: fecha destacada + título; los hitos de Trabajo de Título van en verde. */
internal fun TutorScreenHost.eventRow(parent: LinearLayout, event: AcademicEvent) {
        val line = row().apply { setPadding(0, dp(4), 0, dp(4)) }
        val date = label(dateRange(event.start, event.end), 13f, if (event.thesis) Color.WHITE else green, true).apply {
            background = bg(if (event.thesis) green else pale, 10); setPadding(dp(8), dp(4), dp(8), dp(4))
            minWidth = dp(92); gravity = android.view.Gravity.CENTER
        }
        line.addView(date)
        line.addView(label(event.title, 15f, ink, event.thesis).apply { setPadding(dp(12), 0, 0, 0) }, LinearLayout.LayoutParams(0, -2, 1f))
        line.contentDescription = "${dateRange(event.start, event.end)}: ${event.title}"
        parent.addView(line)
    }

internal fun TutorScreenHost.stageCard(stage: Stage) {
        val p = vm.progress(stage)
        card { box ->
            val pills = row()
            statusPill(pills, p.status)
            if (stage.weight.isNotBlank()) pill(pills, stage.weight, pale, green)
            pill(pills, if (stage.officialDate == p.date) "Fecha oficial" else "Fecha referencial", Color.rgb(240, 240, 240), muted)
            box.addView(pills)
            addText(box, stage.title, 20f, ink, true)
            addText(box, stage.description, 15f, muted)
            val overdue = Rules.overdue(p, vm.today)
            val range = if (stage.officialEnd != null && stage.officialDate == p.date) dateRange(p.date, stage.officialEnd) else p.date.format(dateFormat)
            addText(box, "Entrega: $range · ${Rules.countdown(p.date, vm.today)}", 15f, if (overdue) TutorTheme.error else ink, true)
            addText(box, "Lista de avance: ${p.checked.size}/${stage.steps.size}" + if (p.photo.isNotBlank()) " · con evidencia" else "", 14f, muted)
            button(box, "Abrir entrega") { vm.navigate(Pages.DELIVERIES, stage.id) }
        }
    }
