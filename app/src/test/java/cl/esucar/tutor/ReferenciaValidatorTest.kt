package cl.esucar.tutor

import cl.esucar.tutor.data.local.Catalog
import cl.esucar.tutor.domain.model.Referencia
import cl.esucar.tutor.domain.model.TipoFuente
import cl.esucar.tutor.domain.validacion.CampoRef
import cl.esucar.tutor.domain.validacion.ReferenciaValidator
import org.junit.Assert.*
import org.junit.Test

class ReferenciaValidatorTest {
    private fun error(campo: CampoRef, valor: String, tipo: TipoFuente = TipoFuente.LIBRO) = ReferenciaValidator.campo(campo, valor, tipo, 2026)

    @Test fun authorsMustUseSurnameCommaInitialsOrOrganization() {
        assertNull(error(CampoRef.AUTORES, "Flick, U."))
        assertNull(error(CampoRef.AUTORES, "Hernández-Sampieri, R.\nMendoza Torres, C. P."))
        assertNull(error(CampoRef.AUTORES, "American Psychological Association"))
        assertNotNull(error(CampoRef.AUTORES, "Flick, Uwe"))
        assertNotNull(error(CampoRef.AUTORES, ""))
        assertNull(error(CampoRef.AUTORES, "", TipoFuente.NORMATIVA))
        assertNotNull(error(CampoRef.AUTORES, (1..21).joinToString("\n") { "Autor$it, A." }))
    }

    @Test fun yearMustHaveFourDigitsInRangeOrSf() {
        assertNull(error(CampoRef.ANIO, "2018"))
        assertNull(error(CampoRef.ANIO, "s.f."))
        assertNotNull(error(CampoRef.ANIO, "18"))
        assertNotNull(error(CampoRef.ANIO, "2027"))
        assertNotNull(error(CampoRef.ANIO, "1700"))
    }

    @Test fun sourceIsRequiredExceptForWebsites() {
        assertNotNull(error(CampoRef.FUENTE, "", TipoFuente.LIBRO))
        assertNotNull(error(CampoRef.FUENTE, "", TipoFuente.ARTICULO))
        assertNull(error(CampoRef.FUENTE, "", TipoFuente.WEB))
    }

    @Test fun urlAcceptsHttpsOrDoiAndIsRequiredForWebsites() {
        assertNull(error(CampoRef.URL, ""))
        assertNull(error(CampoRef.URL, "https://doi.org/10.1000/xyz"))
        assertNull(error(CampoRef.URL, "10.1590/2175-3539201701"))
        assertNotNull(error(CampoRef.URL, "http://sitio.cl"))
        assertNotNull(error(CampoRef.URL, "", TipoFuente.WEB))
    }

    @Test fun wholeFormReportsEveryInvalidField() {
        val errores = ReferenciaValidator.validar(Referencia(tipo = TipoFuente.LIBRO, autores = "", anio = "x", titulo = "a", fuente = ""), 2026)
        assertEquals(setOf("ref_autores", "ref_anio", "ref_titulo", "ref_fuente"), errores.keys)
    }

    @Test fun programBibliographyIsValid() {
        Catalog.programs.flatMap { it.bibliography }.forEach { assertEquals(it.titulo, emptyMap<String, String>(), ReferenciaValidator.validar(it, 2026)) }
    }
}
