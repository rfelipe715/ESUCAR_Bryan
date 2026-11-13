package cl.esucar.tutor.data.repository

import cl.esucar.tutor.data.local.Catalog
import cl.esucar.tutor.domain.model.*
import cl.esucar.tutor.domain.validacion.*
import cl.esucar.tutor.domain.repository.*

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

// Kotlin: `: TutorStore` implementa la interfaz. `fixedDataFile: String? = null` es un parámetro con valor por
// defecto: se puede crear como Repository(context) o como Repository(context, "archivo").
class Repository(private val context: Context,private val fixedDataFile: String?=null) : TutorStore {
    // IMPORTANTE: `val prefs get() = ...` NO guarda las preferencias una sola vez; el getter se ejecuta en cada
    // uso. Así, si cambia la sesión, la siguiente lectura apunta al archivo de la nueva cuenta sin tener que
    // recrear el Repository (guía §4.5). `a ?: b` (Elvis): usa `a` si no es null; si lo es, usa `b`.
    private val prefs get() = context.getSharedPreferences(fixedDataFile ?: AuthRepository(context).dataFile, Context.MODE_PRIVATE)
    // Propiedad con get y set personalizados: `store.role = Role.TEACHER` ejecuta el set (escribe en disco) y
    // leer `store.role` ejecuta el get (lee del disco). En el set, `value` es el valor que se asigna.
    // El `!!` afirma "esto no es null": getString es una API de Java que devuelve String? aunque le demos un
    // valor por defecto, así que Kotlin no puede saber que nunca será null (guía §3).
    override var role: Role
        get() = Role.valueOf(prefs.getString("role", Role.STUDENT.name)!!)
        set(value) { prefs.edit().putString("role", value.name).apply() }
    override var name: String
        get() = prefs.getString("name", "Estudiante")!!
        set(value) { prefs.edit().putString("name", value).apply() }
    override var endpoint: String
        get() = prefs.getString("endpoint", "")!!
        set(value) { prefs.edit().putString("endpoint", value).apply() }
    override var reminders: Boolean
        get() = prefs.getBoolean("reminders", false)
        set(value) { prefs.edit().putBoolean("reminders", value).apply() }
    override val syncTime: String get() = prefs.getString("sync_time", "Sin actualizaciones remotas")!!
    // Fecha del primer uso: se crea y guarda la primera vez que se lee. Las entregas se calculan desde aquí.
    private val start: LocalDate
        get() {
            val stored = prefs.getString("start", null)
            if (stored != null) return LocalDate.parse(stored)
            val now = LocalDate.now()
            prefs.edit().putString("start", now.toString()).apply()
            return now
        }
    override fun progress(stage: Stage): Progress {
        val raw = prefs.getString("stage_${stage.id}", null)
        if (raw == null) return Progress(date = start.plusDays(stage.days))
        val json = JSONObject(raw)
        val checked = json.optJSONArray("checked") ?: JSONArray()
        // DeliveryStatus.valueOf("SUBMITTED") convierte el texto guardado de vuelta al enum.
        // (0 until n).map { }: recorre 0..n-1 (sin incluir n) y transforma cada índice; toSet() lo deja como Set.
        return Progress(DeliveryStatus.valueOf(json.getString("status")), LocalDate.parse(json.getString("date")),
            json.optString("notes"), json.optString("feedback"), (0 until checked.length()).map { checked.getInt(it) }.toSet(), json.optString("attachment"))
    }
    override fun save(stage: Stage, progress: Progress) {
        val json = JSONObject().put("status", progress.status.name).put("date", progress.date.toString())
            .put("notes", progress.notes).put("feedback", progress.feedback)
            .put("checked", JSONArray(progress.checked.toList())).put("attachment", progress.attachment)
        prefs.edit().putString("stage_${stage.id}", json.toString()).apply()
    }
    override fun format(stage: Stage) = prefs.getString("format_${stage.id}", stage.format)!!
    override fun rubric(stage: Stage) = prefs.getString("rubric_${stage.id}", stage.rubric.joinToString("\n"))!!
    override fun setGuidelines(stage: Stage, format: String, rubric: String) {
        prefs.edit().putString("format_${stage.id}", format).putString("rubric_${stage.id}", rubric).apply()
    }
    // `?: return Catalog.faqs`: Elvis con return. Si no hay caché remoto, sale temprano con las FAQ locales.
    // `Catalog.faqs + decodeFaqs(raw)` une las dos listas en una lista nueva.
    override fun faqs(): List<Faq> {
        val raw = prefs.getString("remote_faq", null) ?: return Catalog.faqs
        return Catalog.faqs + decodeFaqs(raw)
    }
    fun cacheFaqs(raw: String) {
        decodeFaqs(raw) // Valida el documento completo antes de reemplazar el caché.
        prefs.edit().putString("remote_faq", raw).putString("sync_time", java.time.LocalDateTime.now().toString().take(16).replace('T', ' ')).apply()
    }
    // companion object: decodeFaqs se puede usar sin instancia, como Repository.decodeFaqs(texto).
    companion object {
        fun decodeFaqs(raw: String): List<Faq> {
            val array = JSONObject(raw).getJSONArray("faqs")
            require(array.length() in 1..200) { "La fuente debe incluir entre 1 y 200 preguntas." }
            return (0 until array.length()).map {
                val item = array.getJSONObject(it)
                // Kotlin: función local, declarada dentro de la lambda; solo existe aquí y puede usar `item`.
                // `.also { value -> require(...) }` valida el texto y devuelve ese mismo texto.
                fun field(key: String, max: Int): String = item.getString(key).trim().also { value ->
                    require(value.isNotEmpty() && value.length <= max) { "Campo inválido: $key" }
                }
                Faq(field("question", 240), field("category", 60), field("answer", 5000))
            }
        }
    }
}
