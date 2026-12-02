package cl.esucar.tutor.domain.model

enum class TipoFuente(val label: String, val etiquetaFuente: String) {
    LIBRO("Libro", "Editorial"),
    ARTICULO("Artículo de revista", "Nombre de la revista"),
    WEB("Sitio web o informe", "Sitio u organismo (opcional)"),
    NORMATIVA("Ley o normativa", "Organismo emisor");
}

/** Fila de la tabla SQLite «referencias». [id] = 0 significa que aún no se guarda. */
data class Referencia(
    val id: Long = 0,
    val tipo: TipoFuente,
    val autores: String,
    val anio: String,
    val titulo: String,
    val fuente: String,
    val detalle: String = "",
    val url: String = ""
)

/** Texto APA y el tramo que debe ir en cursiva (título del libro/sitio o nombre de la revista). */
data class TextoApa(val texto: String, val cursiva: IntRange?)
