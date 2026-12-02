package cl.esucar.tutor.domain.validacion

import cl.esucar.tutor.domain.model.Referencia
import cl.esucar.tutor.domain.model.TipoFuente
import java.net.URI
import java.time.Year

/** Campos del formulario «Nueva referencia». La clave es la usada en el mapa de errores del ViewModel. */
enum class CampoRef(val clave: String) { AUTORES("ref_autores"), ANIO("ref_anio"), TITULO("ref_titulo"),
    FUENTE("ref_fuente"), DETALLE("ref_detalle"), URL("ref_url") }

/** Reglas puras por campo. Algunas dependen del tipo de fuente (p. ej., la editorial es obligatoria en libros). */
object ReferenciaValidator {
    /** Autor personal «Apellido, I.» (admite apellidos compuestos, guiones y varias iniciales). */
    private val autorPersonal = Regex("^[\\p{L}][\\p{L}'’ .-]*, (\\p{Lu}\\.[ -]?)+$")

    fun campo(campo: CampoRef, raw: String, tipo: TipoFuente, anioActual: Int = Year.now().value): String? {
        val valor = raw.trim()
        if (raw.any { it.isISOControl() && it != '\n' && it != '\r' }) return "Elimina los caracteres de control."
        return when (campo) {
            CampoRef.AUTORES -> {
                val lineas = valor.lines().map { it.trim() }.filter { it.isNotEmpty() }
                when {
                    lineas.isEmpty() && tipo != TipoFuente.NORMATIVA -> "Agrega al menos un autor o la organización autora."
                    lineas.size > 20 -> "APA 7 lista hasta 20 autores; escribe como máximo 20 líneas."
                    lineas.any { it.length !in 2..120 } -> "Cada autor debe tener entre 2 y 120 caracteres."
                    lineas.any { it.contains(',') && !autorPersonal.matches(it) } ->
                        "Usa «Apellido, I.» con iniciales y punto (ej.: Flick, U.), un autor por línea."
                    else -> null
                }
            }
            CampoRef.ANIO -> when {
                valor.equals("s.f.", ignoreCase = true) -> null
                !valor.matches(Regex("\\d{4}")) -> "Escribe el año con 4 dígitos (ej.: 2018) o «s.f.» si no tiene fecha."
                valor.toInt() !in 1800..anioActual -> "El año debe estar entre 1800 y $anioActual."
                else -> null
            }
            CampoRef.TITULO -> if (valor.length !in 3..300) "El título debe tener entre 3 y 300 caracteres." else null
            CampoRef.FUENTE -> when {
                valor.isEmpty() && tipo != TipoFuente.WEB -> "Completa «${tipo.etiquetaFuente}»: es obligatorio para ${tipo.label.lowercase()}."
                valor.length > 200 -> "Máximo 200 caracteres."
                else -> null
            }
            CampoRef.DETALLE -> if (valor.length > 60) "Máximo 60 caracteres (ej.: 21(2), 65-77)." else null
            CampoRef.URL -> when {
                valor.isEmpty() -> if (tipo == TipoFuente.WEB) "Los sitios web requieren la URL de consulta." else null
                valor.matches(Regex("10\\.\\d{4,9}/\\S+")) -> null // DOI sin prefijo; se mostrará como https://doi.org/...
                valor.length > 2048 -> "La URL no puede superar 2048 caracteres."
                !runCatching { val uri = URI(valor); uri.scheme == "https" && !uri.host.isNullOrBlank() }.getOrDefault(false) ->
                    "Usa una URL https:// completa o un DOI (ej.: 10.1000/xyz123)."
                else -> null
            }
        }
    }

    /** Valida el formulario completo antes de insertar o actualizar. Devuelve clave → mensaje. */
    fun validar(r: Referencia, anioActual: Int = Year.now().value): Map<String, String> = buildMap {
        mapOf(CampoRef.AUTORES to r.autores, CampoRef.ANIO to r.anio, CampoRef.TITULO to r.titulo,
            CampoRef.FUENTE to r.fuente, CampoRef.DETALLE to r.detalle, CampoRef.URL to r.url
        ).forEach { (campo, valor) -> campo(campo, valor, r.tipo, anioActual)?.let { put(campo.clave, it) } }
    }
}
