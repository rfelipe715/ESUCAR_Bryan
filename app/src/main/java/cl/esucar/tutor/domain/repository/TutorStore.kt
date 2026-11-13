package cl.esucar.tutor.domain.repository

import cl.esucar.tutor.domain.model.*
/** Contrato de datos: el ViewModel no conoce SharedPreferences ni Activity. */
// Kotlin: las interfaces pueden declarar propiedades. `var role` obliga a implementar get y set;
// `val syncTime` solo get. Repository (real) y MemoryStore (en las pruebas) implementan este contrato.
interface TutorStore {
    var role: Role
    var name: String
    var endpoint: String
    var reminders: Boolean
    val syncTime: String
    fun progress(stage: Stage): Progress
    fun save(stage: Stage, progress: Progress)
    fun format(stage: Stage): String
    fun rubric(stage: Stage): String
    fun setGuidelines(stage: Stage, format: String, rubric: String)
    fun faqs(): List<Faq>
}
