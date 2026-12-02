package cl.esucar.tutor.ui.estudiante

import android.app.AlertDialog
import android.view.View
import cl.esucar.tutor.data.local.Catalog
import cl.esucar.tutor.domain.model.DeliveryStatus
import cl.esucar.tutor.domain.model.Role
import cl.esucar.tutor.domain.model.Rules
import cl.esucar.tutor.domain.model.Stage
import cl.esucar.tutor.domain.validacion.FieldKind
import cl.esucar.tutor.nativo.DeviceIntents
import cl.esucar.tutor.ui.components.*
import cl.esucar.tutor.ui.navegacion.Pages
import cl.esucar.tutor.ui.navegacion.TutorScreenHost
import cl.esucar.tutor.ui.navegacion.navigate
import cl.esucar.tutor.ui.navegacion.transition
import cl.esucar.tutor.ui.profesor.teacherPanel
import cl.esucar.tutor.ui.theme.TutorTheme
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.progressindicator.LinearProgressIndicator

internal fun TutorScreenHost.detail(stage: Stage) {
        val p = vm.progress(stage)
        val student = vm.role == Role.STUDENT
        val editable = vm.canEdit(stage)
        button(content, "‹ Volver a mis entregas") { navigate(Pages.DELIVERIES) }
        addText(content, "${vm.program.title.uppercase()} · ${vm.program.code}", 12f, green, true)
        content.addView(label(stage.title, 28f, ink, true).also { androidx.core.view.ViewCompat.setAccessibilityHeading(it, true) })
        val pills = row()
        statusPill(pills, p.status)
        if (stage.weight.isNotBlank()) pill(pills, "Pondera ${stage.weight}", pale, green)
        content.addView(pills)
        val overdue = Rules.overdue(p, vm.today)
        addText(content, "Entrega: ${p.date.format(dateFormat)} · ${Rules.countdown(p.date, vm.today)}", 16f, if (overdue) TutorTheme.error else green, true)
        addText(content, when {
            stage.officialDate == null -> "El Calendario Académico 2026 no publica esta fecha: confírmala con tu docente."
            stage.officialDate == p.date -> "Fecha oficial del Calendario Académico 2026" + (stage.officialEnd?.let { " (hasta el ${it.format(dateFormat)})" } ?: "") + "."
            else -> "Fecha oficial 2026: ${stage.officialDate.format(dateFormat)}. La fecha mostrada es referencial o fue ajustada por el docente."
        }, 13f, muted)
        button(content,"Agregar fecha a mi calendario") {
            try { startActivity(DeviceIntents.calendar(stage,p.date)) }
            catch (_: android.content.ActivityNotFoundException) { vm.message("Instala o habilita una aplicación de calendario para agregar esta fecha.") }
        }
        card { box ->
            addText(box, "01  /  Qué se evalúa", 20f, ink, true)
            addText(box, stage.description)
            if (stage.units.isNotEmpty()) addText(box, "Contenidos del programa: ${stage.units.joinToString(", ")}", 14f, green, true)
            stage.chapters.mapNotNull { Catalog.chapter(it) }.forEach { chapter ->
                button(box, "Guía · ${if (chapter.number == "+") "" else "Cap. ${chapter.number} · "}${chapter.title}") { navigate(Pages.GUIDE, chapter.id) }
            }
        }
        card { box ->
            addText(box, "02  /  Formato y criterios", 20f, ink, true)
            addText(box, vm.format(stage))
            addText(box, "Criterios de revisión", 17f, green, true)
            vm.rubric(stage).lines().forEach { addText(box, "• $it", 16f) }
            addText(box, "Criterios derivados del programa y la Guía metodológica. La pauta oficial la entrega tu docente.", 13f, muted)
        }
        card { box ->
            addText(box, "03  /  Lista de avance", 20f, ink, true)
            stage.steps.forEachIndexed { i, step ->
                box.addView(MaterialCheckBox(this).apply {
                    text = step; textSize = 16f; setTextColor(ink); minHeight = dp(48); isChecked = i in p.checked; isEnabled = editable
                    setOnCheckedChangeListener { _, checked ->
                        vm.check(stage,i,checked)
                        checklistProgress?.let { UiAnimations.progress(it,vm.progress(stage).checked.size) }
                        checklistLabel?.text="Lista completada: ${vm.progress(stage).checked.size}/${stage.steps.size}"
                    }
                })
            }
            checklistLabel=label("Lista completada: ${p.checked.size}/${stage.steps.size}",14f,green,true).also { box.addView(it) }
            checklistProgress=LinearProgressIndicator(this).apply { max=stage.steps.size; progress=p.checked.size; trackCornerRadius=dp(4) }.also { box.addView(it) }
            deliveryError=label(vm.ui.errors["delivery"].orEmpty(),14f,TutorTheme.error).also { it.accessibilityLiveRegion=View.ACCESSIBILITY_LIVE_REGION_POLITE; box.addView(it) }
            val notes = input(box,"Notas de trabajo",p.notes,true,"notes_${stage.id}",FieldKind.NOTES,"Opcional · máximo 2000 caracteres · guardado automático si es válido")
            notes.isEnabled = editable
            watch(notes) { vm.saveNotes(stage,it) }
            addText(box, if (p.attachment.isBlank()) "Sin documento vinculado." else "Documento vinculado en este dispositivo.", 14f, muted)
            if (editable) button(box, "Vincular documento") {
                pickingStage = stage.id
                try { documentPicker.launch(arrayOf("application/pdf","application/msword","application/vnd.openxmlformats-officedocument.wordprocessingml.document","text/plain")) }
                catch (_: android.content.ActivityNotFoundException) { vm.message("No hay un selector de documentos disponible en este dispositivo.") }
            }
            if (p.attachment.isNotBlank()) button(box, "Abrir documento vinculado") {
                try { startActivity(DeviceIntents.openDocument(p.attachment)) }
                catch (_: Exception) { toast("No se pudo abrir. Comprueba que el archivo existe y vuelve a vincularlo.") }
            }
        }
        card { box ->
            addText(box, "04  /  Evidencia fotográfica", 20f, ink, true)
            addText(box, "Fotografía tu borrador impreso, las correcciones a mano del profesor o la pizarra de la tutoría. Se guarda solo en este dispositivo.", 14f, muted)
            val photo = roundedPhoto(box, p.photo, 200, "Evidencia de ${stage.title}")
            photo?.setOnClickListener { showPhoto(p.photo, stage.title) }
            if (photo == null && vm.ui.photoBusy != stage.id) addText(box, "Sin evidencia fotográfica.", 14f, muted)
            if (photo != null) addText(box, "Toca la imagen para verla completa.", 13f, muted)
            photoControls(box, stage.id)
        }
        if (p.feedback.isNotBlank()) card(tint = pale) { addText(it, "Retroalimentación docente", 19f, green, true); addText(it, p.feedback) }
        if (student) {
            when (p.status) {
                DeliveryStatus.NOT_STARTED -> button(content, "Comenzar esta etapa", true) { transition(stage, DeliveryStatus.IN_PROGRESS) }
                DeliveryStatus.IN_PROGRESS -> button(content, "Marcar como enviado", true) {
                    AlertDialog.Builder(this).setTitle("Registrar entrega local")
                        .setMessage("Se guardará el estado para revisión en este dispositivo. No se enviará ningún archivo por internet. Usa también el canal de entrega indicado por tu docente.")
                        .setNegativeButton("Cancelar", null).setPositiveButton("Registrar") { _, _ -> transition(stage, DeliveryStatus.SUBMITTED) }.show()
                }
                DeliveryStatus.SUBMITTED -> addText(content, "Pendiente de revisión docente en este dispositivo.", 16f, green)
                DeliveryStatus.APPROVED -> addText(content, "Etapa aprobada. Continúa con el siguiente hito.", 16f, green)
            }
        } else {
            teacherPanel(stage,p)
        }
    }

/** Vista ampliada de una foto (ajustada a la pantalla, sin recorte). */
internal fun TutorScreenHost.showPhoto(path: String, title: String) {
        val bitmap = cl.esucar.tutor.nativo.Fotos.miniatura(path, resources.displayMetrics.heightPixels) ?: return
        val image = android.widget.ImageView(this).apply {
            setImageBitmap(bitmap); adjustViewBounds = true; scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            contentDescription = "Evidencia ampliada de $title"
        }
        AlertDialog.Builder(this).setTitle(title).setView(image).setPositiveButton("Cerrar", null).show()
    }
