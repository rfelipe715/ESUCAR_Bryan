package cl.esucar.tutor.domain.apa

import cl.esucar.tutor.domain.model.Referencia
import cl.esucar.tutor.domain.model.TextoApa
import cl.esucar.tutor.domain.model.TipoFuente

/**
 * Formato APA 7.ª edición (adaptación en español, conector «y»), norma usada en ESUCAR según la Guía metodológica.
 * Simplificado para los cuatro tipos de fuente más usados en Trabajo de Título.
 */
object Apa {
    /** Un autor por línea: «Apellido, I.» o el nombre de una organización. */
    fun autores(raw: String): List<String> = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }

    private fun listaAutores(lista: List<String>): String = when (lista.size) {
        0 -> ""
        1 -> lista[0]
        else -> lista.dropLast(1).joinToString(", ") + " y " + lista.last()
    }

    private fun apellido(autor: String) = autor.substringBefore(",").trim()

    private fun cierre(texto: String) = if (texto.endsWith(".") || texto.endsWith("?") || texto.endsWith("!")) texto else "$texto."

    /** Referencia para la lista final. */
    fun referencia(r: Referencia): TextoApa {
        val anio = "(${r.anio.trim()})."
        val autores = listaAutores(autores(r.autores))
        val titulo = r.titulo.trim()
        val fuente = r.fuente.trim()
        val url = r.url.trim().let { if (it.startsWith("10.")) "https://doi.org/$it" else it }
        val sb = StringBuilder()
        var cursiva: IntRange? = null
        fun italic(text: String) { val start = sb.length; sb.append(text); cursiva = start until sb.length }
        when (r.tipo) {
            TipoFuente.LIBRO -> {
                sb.append(cierre(autores)).append(' ').append(anio).append(' ')
                italic(titulo.trimEnd('.')); sb.append(". ")
                sb.append(cierre(fuente))
            }
            TipoFuente.ARTICULO -> {
                sb.append(cierre(autores)).append(' ').append(anio).append(' ')
                sb.append(cierre(titulo)).append(' ')
                italic(fuente)
                if (r.detalle.isNotBlank()) sb.append(", ").append(r.detalle.trim())
                sb.append('.')
            }
            TipoFuente.WEB -> {
                sb.append(cierre(autores.ifBlank { fuente })).append(' ').append(anio).append(' ')
                italic(titulo.trimEnd('.')); sb.append('.')
                if (fuente.isNotBlank() && autores.isNotBlank()) sb.append(' ').append(cierre(fuente))
            }
            TipoFuente.NORMATIVA -> {
                italic(titulo.trimEnd('.')); sb.append(". ").append(anio).append(' ')
                sb.append(cierre(fuente))
            }
        }
        if (url.isNotBlank()) sb.append(' ').append(url)
        return TextoApa(sb.toString(), cursiva)
    }

    /** Cita parentética para usar dentro del texto. */
    fun cita(r: Referencia): String {
        val anio = r.anio.trim()
        // «Ley 18.961. Orgánica…» → «Ley 18.961»: se corta en el primer punto seguido de espacio (no en el del número).
        if (r.tipo == TipoFuente.NORMATIVA) return "(${r.titulo.substringBefore(". ").trimEnd('.').trim()}, $anio)"
        val lista = autores(r.autores).ifEmpty { listOf(r.fuente) }
        val nombre = when (lista.size) {
            1 -> apellido(lista[0])
            2 -> "${apellido(lista[0])} y ${apellido(lista[1])}"
            else -> "${apellido(lista[0])} et al."
        }
        return "($nombre, $anio)"
    }
}
