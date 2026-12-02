package cl.esucar.tutor

import cl.esucar.tutor.domain.apa.Apa
import cl.esucar.tutor.domain.model.Referencia
import cl.esucar.tutor.domain.model.TipoFuente
import org.junit.Assert.*
import org.junit.Test

class ApaTest {
    private val libro = Referencia(tipo = TipoFuente.LIBRO, autores = "Flick, U.", anio = "2015",
        titulo = "El diseño de la investigación cualitativa", fuente = "Ediciones Morata")

    @Test fun bookUsesItalicTitleAndPublisher() {
        val apa = Apa.referencia(libro)
        assertEquals("Flick, U. (2015). El diseño de la investigación cualitativa. Ediciones Morata.", apa.texto)
        assertEquals("El diseño de la investigación cualitativa", apa.texto.substring(apa.cursiva!!))
        assertEquals("(Flick, 2015)", Apa.cita(libro))
    }

    @Test fun articleListsAuthorsWithYAndItalicJournal() {
        val articulo = Referencia(tipo = TipoFuente.ARTICULO, autores = "Quintero, V. L.\nPalet, D.\nÁvila, J. E.", anio = "2017",
            titulo = "Desarrollo del pensamiento crítico", fuente = "Psicologia Escolar e Educacional", detalle = "21, 65-77",
            url = "10.1590/2175-3539201701")
        val apa = Apa.referencia(articulo)
        assertEquals("Quintero, V. L., Palet, D. y Ávila, J. E. (2017). Desarrollo del pensamiento crítico. Psicologia Escolar e Educacional, 21, 65-77. https://doi.org/10.1590/2175-3539201701", apa.texto)
        assertEquals("Psicologia Escolar e Educacional", apa.texto.substring(apa.cursiva!!))
        assertEquals("(Quintero et al., 2017)", Apa.cita(articulo))
    }

    @Test fun twoAuthorsCitationUsesY() {
        val dos = libro.copy(autores = "Batthyány, K.\nCabrera, M.", anio = "2011")
        assertEquals("(Batthyány y Cabrera, 2011)", Apa.cita(dos))
    }

    @Test fun organizationAuthorAndUndatedWebsite() {
        val web = Referencia(tipo = TipoFuente.WEB, autores = "Instituto Nacional de Estadísticas", anio = "s.f.",
            titulo = "Estadísticas policiales", fuente = "", url = "https://www.ine.gob.cl")
        assertEquals("Instituto Nacional de Estadísticas. (s.f.). Estadísticas policiales. https://www.ine.gob.cl", Apa.referencia(web).texto)
        assertEquals("(Instituto Nacional de Estadísticas, s.f.)", Apa.cita(web))
    }

    @Test fun lawStartsWithItsName() {
        val ley = Referencia(tipo = TipoFuente.NORMATIVA, autores = "", anio = "1990",
            titulo = "Ley 18.961. Orgánica Constitucional de Carabineros", fuente = "Ministerio de Defensa Nacional")
        assertTrue(Apa.referencia(ley).texto.startsWith("Ley 18.961. Orgánica Constitucional de Carabineros. (1990). Ministerio de Defensa Nacional."))
        assertEquals("(Ley 18.961, 1990)", Apa.cita(ley))
    }
}
