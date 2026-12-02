package cl.esucar.tutor.ui.estudiante

import android.widget.LinearLayout
import cl.esucar.tutor.data.local.Catalog
import cl.esucar.tutor.domain.model.DeliveryStatus
import cl.esucar.tutor.nativo.DeviceIntents
import cl.esucar.tutor.ui.components.*
import cl.esucar.tutor.ui.navegacion.Pages
import cl.esucar.tutor.ui.navegacion.TutorScreenHost
import cl.esucar.tutor.ui.navegacion.navigate
import com.google.android.material.progressindicator.LinearProgressIndicator

/** Hitos evaluados del programa elegido, con ponderación y fecha del calendario. */
internal fun TutorScreenHost.deliveries() {
        val program = vm.program
        screenTitle("Mis entregas", "${program.title} · ${program.code}")
        card(tint = pale) { box ->
            addText(box, "EVALUACIÓN DEL PROGRAMA", 12f, green, true)
            program.evaluation.forEach { addText(box, "• $it", 15f, ink) }
            val stages = vm.stages
            val approved = vm.approved
            addText(box, "$approved de ${stages.size} hitos aprobados", 14f, green, true)
            box.addView(LinearProgressIndicator(this).apply {
                max = stages.size; trackCornerRadius = dp(6); trackThickness = dp(8)
                setIndicatorColor(green); trackColor = android.graphics.Color.argb(45, 30, 80, 60)
                UiAnimations.progress(this, approved)
                contentDescription = "$approved de ${stages.size} hitos aprobados"
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        }
        val pending = vm.stages.count { vm.progress(it).status == DeliveryStatus.SUBMITTED }
        if (pending > 0) addText(content, "$pending entrega(s) esperando revisión del profesor guía.", 15f, green, true)
        vm.stages.forEach { stageCard(it) }
        button(content, "Calendario académico 2026", true) { navigate(Pages.CALENDAR) }
        addText(content, "Las fechas oficiales vienen del Calendario Académico 2026 de ESUCAR. Si una fecha ya había pasado cuando creaste tu cuenta, se muestra una fecha referencial proyectada. (*) Las fechas pueden ser modificadas.", 13f, muted)
    }

/** Calendario Académico 2026 completo, con filtro para ver solo actividades de Trabajo de Título. */
internal fun TutorScreenHost.calendarScreen() {
        button(content, "‹ Volver a mis entregas") { navigate(Pages.DELIVERIES) }
        screenTitle("Calendario académico 2026", "Escuela de Suboficiales «Suboficial Mayor Fabriciano González Urzúa»")
        val filters = listOf("Trabajo de Título", "Todas las actividades")
        chipRow(content, filters, if (vm.ui.onlyThesis) filters[0] else filters[1]) { vm.setOnlyThesis(it == filters[0]) }
        val upcoming = vm.upcomingEvents()
        val past = Catalog.calendar.filter { (!vm.ui.onlyThesis || it.thesis) && it !in upcoming }
        card { box ->
            addText(box, "Próximas", 19f, ink, true)
            if (upcoming.isEmpty()) addText(box, "No quedan actividades pendientes en 2026.", 15f, muted)
            upcoming.forEach { event ->
                eventRow(box, event)
                if (event.thesis) button(box, "Agregar al calendario") {
                    try { startActivity(DeviceIntents.calendar(event)) }
                    catch (_: android.content.ActivityNotFoundException) { vm.message("Instala o habilita una aplicación de calendario.") }
                }.contentDescription = "Agregar «${event.title}» al calendario"
            }
        }
        if (past.isNotEmpty()) card { box ->
            addText(box, "Realizadas", 19f, muted, true)
            past.forEach { eventRow(box, it) }
        }
        addText(content, "Fuente: Calendario de Actividades Académicas 2026, Dirección de Educación, Doctrina e Historia. (*) Fechas pueden ser modificadas.", 13f, muted)
    }
