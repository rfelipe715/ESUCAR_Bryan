package cl.esucar.tutor.ui.referencias

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.graphics.Typeface
import android.text.InputType
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import cl.esucar.tutor.domain.apa.Apa
import cl.esucar.tutor.domain.model.Referencia
import cl.esucar.tutor.domain.model.TipoFuente
import cl.esucar.tutor.domain.validacion.CampoRef
import cl.esucar.tutor.ui.components.*
import cl.esucar.tutor.ui.navegacion.Pages
import cl.esucar.tutor.ui.navegacion.TutorScreenHost
import cl.esucar.tutor.ui.navegacion.navigate
import cl.esucar.tutor.ui.theme.TutorTheme
import com.google.android.material.progressindicator.CircularProgressIndicator

/** Referencia APA con el título o la revista en cursiva, como exige la norma. */
internal fun apaText(referencia: Referencia): CharSequence {
    val apa = Apa.referencia(referencia)
    val texto = SpannableString(apa.texto)
    apa.cursiva?.let { texto.setSpan(StyleSpan(Typeface.ITALIC), it.first, it.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
    return texto
}

/** Actualiza la vista previa sin redibujar el formulario (se llama en cada cambio del StateFlow). */
internal fun showPreview(host: TutorScreenHost, view: TextView) {
    val referencia = host.refs.vistaPrevia()
    if (referencia == null) {
        view.text = "Completa los campos obligatorios sin errores para ver la referencia."
        view.setTextColor(TutorTheme.muted)
    } else {
        view.text = apaText(referencia)
        view.append("\n\nCita en el texto: ${Apa.cita(referencia)}")
        view.setTextColor(TutorTheme.ink)
    }
}

internal fun TutorScreenHost.referencesScreen() {
    button(content, "‹ Volver a la guía") { navigate(Pages.GUIDE) }
    val state = refs.ui
    screenTitle("Mis referencias APA 7", "Guardadas con SQLite en este dispositivo · ${state.lista.size} ${if (state.lista.size == 1) "referencia" else "referencias"}.")
    if (state.editando != null) { referenceForm(); return }
    button(content, "Nueva referencia", true) { refs.nueva() }
    button(content, "Agregar bibliografía de mi programa") { refs.importar(vm.program.bibliography) }
    if (state.cargando) {
        content.addView(CircularProgressIndicator(this).apply { isIndeterminate = true; contentDescription = "Cargando referencias" },
            LinearLayout.LayoutParams(dp(40), dp(40)).apply { topMargin = dp(12) })
        return
    }
    if (state.lista.isEmpty()) card(tint = pale) {
        addText(it, "Aún no tienes referencias", 18f, ink, true)
        addText(it, "Registra cada fuente que leas: la app arma la referencia y la cita en formato APA 7. Puedes partir con la bibliografía obligatoria de tu programa.", 15f, muted)
    }
    state.lista.forEach { referencia -> referenceCard(referencia) }
    addText(content, "Formato APA 7.ª edición en español, simplificado. Revisa casos especiales en el manual APA (American Psychological Association, 2022).", 13f, muted)
}

private fun TutorScreenHost.referenceCard(referencia: Referencia) {
    card { box ->
        val pills = row()
        pill(pills, referencia.tipo.label, pale, green)
        box.addView(pills)
        box.addView(label("", 15f, ink).apply { text = apaText(referencia); setTextIsSelectable(true) })
        addText(box, "Cita: ${Apa.cita(referencia)}", 14f, green, true)
        val actions = row()
        val copy = column(); val edit = column(); val delete = column()
        listOf(copy, edit, delete).forEachIndexed { i, col ->
            actions.addView(col, LinearLayout.LayoutParams(0, -2, 1f).apply { if (i > 0) marginStart = dp(6) })
        }
        button(copy, "Copiar") {
            val clipboard = getSystemService(ClipboardManager::class.java)
            clipboard.setPrimaryClip(ClipData.newPlainText("Referencia APA", Apa.referencia(referencia).texto))
            vm.message("Referencia copiada")
        }
        button(edit, "Editar") { refs.editar(referencia) }
        button(delete, "Eliminar") {
            AlertDialog.Builder(this).setTitle("Eliminar referencia")
                .setMessage("Se eliminará «${referencia.titulo.take(60)}» de tu lista.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar") { _, _ -> refs.eliminar(referencia.id) }.show()
        }
        box.addView(actions)
    }
}

/** Formulario con validación por campo. Los mensajes e íconos se actualizan desde ReferenciasState. */
private fun TutorScreenHost.referenceForm() {
    val state = refs.ui
    card { box ->
        addText(box, if (state.editando == 0L) "Nueva referencia" else "Editar referencia", 20f, ink, true)
        addText(box, "Tipo de fuente", 14f, green, true)
        val tipos = TipoFuente.entries
        chipRow(box, tipos.map { it.label }, state.tipo.label) { elegido -> refs.cambiarTipo(tipos.first { it.label == elegido }) }
        fun field(campo: CampoRef, titulo: String, ayuda: String, multiline: Boolean = false, type: Int? = null) {
            val component = ValidatedField(this, titulo, refs.valor(campo), multiline, ayuda)
            type?.let { component.editor.inputType = it }
            refFields[campo.clave] = component
            box.addView(component, LinearLayout.LayoutParams(-1, -2))
            watch(component.editor) { refs.escribir(campo, it) }
            component.showResult(state.errores[campo.clave], campo.clave in state.tocados)
        }
        val tipo = state.tipo
        field(CampoRef.AUTORES, if (tipo == TipoFuente.NORMATIVA) "Autores (opcional)" else "Autores",
            "Un autor por línea: Apellido, I. · u organización", multiline = true)
        field(CampoRef.ANIO, "Año", "4 dígitos o s.f.", type = InputType.TYPE_CLASS_TEXT)
        field(CampoRef.TITULO, if (tipo == TipoFuente.NORMATIVA) "Nombre de la norma (ej.: Ley 18.961)" else if (tipo == TipoFuente.ARTICULO) "Título del artículo" else "Título",
            "De 3 a 300 caracteres", multiline = true)
        field(CampoRef.FUENTE, tipo.etiquetaFuente, if (tipo == TipoFuente.WEB) "Opcional · máximo 200 caracteres" else "Obligatorio · máximo 200 caracteres")
        if (tipo == TipoFuente.ARTICULO) field(CampoRef.DETALLE, "Volumen, número y páginas", "Opcional · ej.: 21(2), 65-77")
        field(CampoRef.URL, if (tipo == TipoFuente.WEB) "URL" else "URL o DOI (opcional)",
            if (tipo == TipoFuente.WEB) "Obligatoria · https://…" else "https://… o 10.xxxx/…", type = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI)
    }
    card(tint = pale) { box ->
        addText(box, "Vista previa APA 7", 16f, green, true)
        refPreview = label("", 15f, ink).also { box.addView(it); it.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE; showPreview(this, it) }
    }
    button(content, if (state.guardando) "Guardando…" else "Guardar referencia", true) {
        if (!refs.guardar()) refFields.entries.firstOrNull { refs.ui.errores.containsKey(it.key) }?.value?.editor?.requestFocus()
    }.isEnabled = !state.guardando
    button(content, "Cancelar") { refs.cancelar() }
}
