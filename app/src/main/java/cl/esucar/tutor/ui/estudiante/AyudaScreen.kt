package cl.esucar.tutor.ui.estudiante

import cl.esucar.tutor.data.local.Catalog
import cl.esucar.tutor.domain.validacion.FieldKind
import cl.esucar.tutor.ui.components.*
import cl.esucar.tutor.ui.navegacion.TutorScreenHost

/** Etiqueta corta del chip para una categoría («Cap. I · Planteamiento…» → «Cap. I»). */
private fun chipLabel(category: String) = category.substringBefore(" · ")

/** Buscador de la Guía metodológica: sin tildes/mayúsculas, filtro por capítulo y respuestas desplegables. */
internal fun TutorScreenHost.faqs() {
        screenTitle("Resuelve tus dudas", "${vm.faqs().size} preguntas de la Guía metodológica de ESUCAR, disponibles sin conexión.")
        val search = input(content,"Buscar por tema o pregunta",query,false,"search",FieldKind.SEARCH,"Máximo 120 caracteres · búsqueda sin distinguir tildes")
        val all = vm.faqs()
        val order = Catalog.chapters.map { it.category } + Catalog.APP_CATEGORY
        val categories = all.map { it.category }.distinct().sortedBy { order.indexOf(it).let { i -> if (i < 0) order.size else i } }
        if (category != "Todas" && category !in categories) vm.setCategory("Todas")
        val labels = listOf("Todas") + categories.map { chipLabel(it) }
        val results = column()
        fun fill() {
            results.removeAllViews()
            val matches = vm.searchResults()
            addText(results, "${matches.size} respuestas${if (category != "Todas") " en ${category}" else ""}", 14f, muted)
            if (matches.isEmpty()) addText(results, "No encontramos coincidencias. Prueba con «objetivo», «APA», «muestra» o «defensa».")
            matches.forEach { faqCard(results, it) }
        }
        chipRow(content, labels, if (category == "Todas") "Todas" else chipLabel(category)) { chosen ->
            vm.setCategory(if (chosen == "Todas") "Todas" else categories.first { chipLabel(it) == chosen }); fill()
        }
        content.addView(results)
        fill()
        watch(search) { vm.setQuery(it); fill() }
        addText(content, "Respuestas orientativas de la guía: confirma formato y extensión con la pauta de tu carrera y tu profesor guía. No es un chatbot de inteligencia artificial.", 13f, muted)
    }
