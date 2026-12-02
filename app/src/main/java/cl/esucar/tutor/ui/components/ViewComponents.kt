package cl.esucar.tutor.ui.components

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import cl.esucar.tutor.domain.model.DeliveryStatus
import cl.esucar.tutor.domain.model.Faq
import cl.esucar.tutor.domain.validacion.FieldKind
import cl.esucar.tutor.nativo.Fotos
import cl.esucar.tutor.ui.navegacion.TutorScreenHost
import cl.esucar.tutor.ui.theme.TutorTheme
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.shape.RelativeCornerSize
import com.google.android.material.shape.ShapeAppearanceModel

internal fun TutorScreenHost.dp(value: Int) = (resources.displayMetrics.density * value).toInt()

internal fun TutorScreenHost.bg(color: Int, radius: Int = 18) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }

internal fun TutorScreenHost.column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

internal fun TutorScreenHost.row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }

internal fun TutorScreenHost.label(value: String, size: Float = 16f, color: Int = ink, bold: Boolean = false) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); setPadding(0, dp(4), 0, dp(7))
        if (bold) setTypeface(null, Typeface.BOLD)
    }

internal fun TutorScreenHost.addText(parent: LinearLayout, value: String, size: Float = 16f, color: Int = ink, bold: Boolean = false) {
        parent.addView(label(value, size, color, bold))
    }

/** Título de pantalla con subtítulo; marcado como encabezado para TalkBack. */
internal fun TutorScreenHost.screenTitle(title: String, subtitle: String) {
        content.addView(label(title, 28f, ink, true).also { androidx.core.view.ViewCompat.setAccessibilityHeading(it, true) })
        addText(content, subtitle, 16f, muted)
    }

internal fun TutorScreenHost.button(parent: LinearLayout, title: String, primary: Boolean = false, action: () -> Unit): MaterialButton {
        val view = MaterialButton(this).apply {
            text = title; isAllCaps = false; textSize = 15f; minHeight = dp(52)
            setTextColor(if (primary) Color.WHITE else green)
            backgroundTintList = ColorStateList.valueOf(if (primary) green else pale)
            setOnClickListener { UiAnimations.press(it); action() }
        }
        parent.addView(view, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        return view
    }

internal fun TutorScreenHost.card(parent: LinearLayout = content, tint: Int = Color.WHITE, block: (LinearLayout) -> Unit): MaterialCardView {
        val surface=MaterialCardView(this).apply {
            setCardBackgroundColor(tint); radius=dp(20).toFloat(); cardElevation=dp(1).toFloat()
            strokeWidth=dp(1); strokeColor=TutorTheme.outline
        }
        val box = column().apply { setPadding(dp(18), dp(16), dp(18), dp(16)) }
        surface.addView(box)
        parent.addView(surface, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })
        block(box)
        return surface
    }

/** Etiqueta compacta tipo «pill» (estado, ponderación, capítulo). */
internal fun TutorScreenHost.pill(parent: LinearLayout, text: String, backColor: Int, foreColor: Int): TextView {
        val view = TextView(this).apply {
            this.text = text; textSize = 12f; setTextColor(foreColor); setTypeface(null, Typeface.BOLD)
            background = bg(backColor, 12); setPadding(dp(10), dp(4), dp(10), dp(4))
        }
        parent.addView(view, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(6); bottomMargin = dp(6) })
        return view
    }

internal fun TutorScreenHost.statusPill(parent: LinearLayout, status: DeliveryStatus) {
        val (back, fore) = TutorTheme.status(status)
        pill(parent, status.label, back, fore).contentDescription = "Estado: ${status.label}"
    }

/** Fila horizontal desplazable de chips de selección única (filtros). */
internal fun TutorScreenHost.chipRow(parent: LinearLayout, options: List<String>, selected: String, onSelect: (String) -> Unit) {
        val group = ChipGroup(this).apply { isSingleSelection = true; isSingleLine = true; isSelectionRequired = true }
        options.forEach { option ->
            group.addView(Chip(this).apply {
                text = option; isCheckable = true; isChecked = option == selected; id = View.generateViewId()
                chipBackgroundColor = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()), intArrayOf(TutorTheme.pale, Color.WHITE))
                setTextColor(TutorTheme.green); chipStrokeWidth = dp(1).toFloat(); chipStrokeColor = ColorStateList.valueOf(TutorTheme.outline)
                setOnCheckedChangeListener { _, checked -> if (checked) onSelect(option) }
            })
        }
        parent.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(group) }, LinearLayout.LayoutParams(-1, -2))
    }

/** Avatar circular: foto de perfil (borde institucional) o iniciales si no hay foto. */
internal fun TutorScreenHost.avatar(parent: LinearLayout, path: String, name: String, sizeDp: Int): View {
        val size = dp(sizeDp)
        val bitmap = Fotos.miniatura(path, size)
        val view: View = if (bitmap != null) ShapeableImageView(this).apply {
            setImageBitmap(bitmap); scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            shapeAppearanceModel = ShapeAppearanceModel.builder().setAllCornerSizes(RelativeCornerSize(0.5f)).build()
            strokeColor = ColorStateList.valueOf(TutorTheme.accent); strokeWidth = dp(3).toFloat()
            val inset = dp(2); setPadding(inset, inset, inset, inset)
            contentDescription = "Foto de perfil"
        } else TextView(this).apply {
            text = name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "E" }
            textSize = sizeDp / 2.8f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(TutorTheme.primary) }
            contentDescription = "Sin foto de perfil"
        }
        parent.addView(view, LinearLayout.LayoutParams(size, size))
        if (bitmap != null) UiAnimations.fadeIn(view)
        return view
    }

/** Foto de evidencia con esquinas redondeadas, recortada al ancho de la tarjeta. Devuelve null si no hay archivo. */
internal fun TutorScreenHost.roundedPhoto(parent: LinearLayout, path: String, heightDp: Int, description: String): ShapeableImageView? {
        val bitmap = Fotos.miniatura(path, resources.displayMetrics.widthPixels) ?: return null
        val view = ShapeableImageView(this).apply {
            setImageBitmap(bitmap); scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            shapeAppearanceModel = ShapeAppearanceModel.builder().setAllCornerSizes(dp(16).toFloat()).build()
            strokeColor = ColorStateList.valueOf(TutorTheme.outline); strokeWidth = dp(1).toFloat()
            contentDescription = description
        }
        parent.addView(view, LinearLayout.LayoutParams(-1, dp(heightDp)).apply { topMargin = dp(6); bottomMargin = dp(6) })
        UiAnimations.fadeIn(view)
        return view
    }

/** Pregunta desplegable: toca para ver la respuesta (transición animada). */
internal fun TutorScreenHost.faqCard(parent: LinearLayout, faq: Faq, showCategory: Boolean = true) {
        card(parent) { box ->
            val header = row()
            val texts = column()
            if (showCategory) texts.addView(label(listOf(faq.category, faq.section).filter { it.isNotBlank() }.joinToString(" · ").uppercase(), 11f, green, true))
            texts.addView(label(faq.question, 17f, ink, true))
            header.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
            val open = faq.question in vm.ui.expanded
            val chevron = label(if (open) "▲" else "▼", 14f, green, true).apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
            header.addView(chevron)
            box.addView(header)
            val answer = label(faq.answer, 16f, ink).apply { visibility = if (open) View.VISIBLE else View.GONE; setLineSpacing(0f, 1.15f) }
            box.addView(answer)
            fun describe() { box.contentDescription = "${faq.question}. ${if (answer.visibility == View.VISIBLE) "Respuesta visible" else "Toca para ver la respuesta"}" }
            describe()
            box.setOnClickListener {
                vm.toggleFaq(faq.question)
                TransitionManager.beginDelayedTransition(parent.rootView as ViewGroup, AutoTransition().setDuration(UiAnimations.EXPAND_MS))
                val visible = faq.question in vm.ui.expanded
                answer.visibility = if (visible) View.VISIBLE else View.GONE
                chevron.text = if (visible) "▲" else "▼"
                describe()
            }
        }
    }

internal fun TutorScreenHost.input(parent: LinearLayout,title: String,initial: String,multiline: Boolean=false,
        key: String,kind: FieldKind,hint: String): EditText {
        val field=ValidatedField(this,title,vm.draft(key,initial),multiline,hint)
        fields[key]=field
        parent.addView(field,LinearLayout.LayoutParams(-1,-2))
        watch(field.editor) { vm.edit(key,kind,it) }
        field.showResult(vm.ui.errors[key],key in vm.ui.touched)
        return field.editor
    }

internal fun TutorScreenHost.watch(edit: EditText, action: (String) -> Unit) {
        edit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { action(s.toString()) }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

internal fun TutorScreenHost.toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_LONG).show()

internal fun TutorScreenHost.focusFirstError() {
        fields.entries.firstOrNull { vm.ui.errors.containsKey(it.key) }?.value?.editor?.requestFocus()
    }
