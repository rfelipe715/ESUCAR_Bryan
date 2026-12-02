package cl.esucar.tutor

import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import cl.esucar.tutor.data.local.Catalog
import cl.esucar.tutor.data.repository.AuthRepository
import cl.esucar.tutor.data.repository.ReferenciaRepository
import cl.esucar.tutor.domain.model.Referencia
import cl.esucar.tutor.domain.model.TipoFuente
import cl.esucar.tutor.domain.validacion.CampoRef
import cl.esucar.tutor.ui.referencias.ReferenciasViewModel
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** SQLite real (Robolectric) para «Mis referencias». */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReferenciasIntegrationTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val flick = Referencia(tipo = TipoFuente.LIBRO, autores = "Flick, U.", anio = "2015",
        titulo = "El diseño de la investigación cualitativa", fuente = "Ediciones Morata")

    @Before fun reset() {
        context.getSharedPreferences("auth_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.databaseList().forEach { context.deleteDatabase(it) }
        AuthRepository(context).register("Ana", "ana@example.org", "ClaveSegura123")
    }
    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    @Test fun insertListUpdateAndDeleteRows() {
        val repo = ReferenciaRepository(context)
        val id = repo.insertar(flick)
        assertTrue(id > 0)
        assertEquals(listOf(flick.copy(id = id)), repo.listar())
        assertTrue(repo.actualizar(flick.copy(id = id, anio = "2014")))
        assertEquals("2014", ReferenciaRepository(context).listar().single().anio)
        assertTrue(repo.eliminar(id))
        assertTrue(repo.listar().isEmpty())
        assertFalse(repo.eliminar(id))
    }

    @Test fun eachAccountHasItsOwnDatabase() {
        val auth = AuthRepository(context)
        val repo = ReferenciaRepository(context)
        repo.insertar(flick)
        auth.logout(); auth.register("Luis", "luis@example.org", "ClaveSegura123")
        assertTrue(repo.listar().isEmpty())
        auth.logout(); auth.login("ana@example.org", "ClaveSegura123")
        assertEquals(1, repo.listar().size)
    }

    @Test fun viewModelValidatesAndImports() {
        val vm = ReferenciasViewModel(ReferenciaRepository(context), Dispatchers.Unconfined)
        idle()
        vm.nueva()
        assertFalse(vm.guardar())
        assertTrue(vm.ui.errores.keys.containsAll(listOf(CampoRef.AUTORES.clave, CampoRef.ANIO.clave, CampoRef.TITULO.clave, CampoRef.FUENTE.clave)))
        vm.escribir(CampoRef.AUTORES, "Flick, U.")
        vm.escribir(CampoRef.ANIO, "2015")
        vm.escribir(CampoRef.TITULO, "El diseño de la investigación cualitativa")
        vm.escribir(CampoRef.FUENTE, "Ediciones Morata")
        assertNotNull(vm.vistaPrevia())
        assertTrue(vm.guardar()); idle()
        assertNull(vm.ui.editando)
        assertEquals(1, vm.ui.lista.size)
        val program = Catalog.program("tt2_2025")
        vm.importar(program.bibliography); idle()
        vm.importar(program.bibliography); idle()
        assertEquals(1 + program.bibliography.size, ReferenciaRepository(context).listar().size)
    }

    @Test fun changingTypeRevalidatesTouchedFields() {
        val vm = ReferenciasViewModel(ReferenciaRepository(context), Dispatchers.Unconfined)
        idle(); vm.nueva()
        vm.escribir(CampoRef.FUENTE, "")
        assertTrue(vm.ui.errores.containsKey(CampoRef.FUENTE.clave))
        vm.cambiarTipo(TipoFuente.WEB)
        assertFalse(vm.ui.errores.containsKey(CampoRef.FUENTE.clave))
    }

    @Test fun formShowsFieldErrorsThenSaves() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup(); idle()
        fun views(v: View = controller.get().window.decorView): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { views(v.getChildAt(it)) } else emptyList()
        fun click(text: String) { views().filterIsInstance<Button>().first { it.text.toString() == text }.performClick(); idle() }
        fun field(title: String) = views().filterIsInstance<EditText>().first { it.contentDescription.toString() == title }
        fun layout(title: String) = field(title).parent.parent as TextInputLayout
        val nav = views().filterIsInstance<BottomNavigationView>().first()
        nav.selectedItemId = (0 until nav.menu.size()).map { nav.menu.getItem(it) }.first { it.title == "Guía" }.itemId; idle()
        click("Abrir mis referencias")
        click("Nueva referencia")
        click("Guardar referencia")
        assertNotNull(layout("Autores").error)
        assertNotNull(layout("Año").error)
        field("Autores").setText("Flick, U."); field("Año").setText("2015")
        field("Título").setText("El diseño de la investigación cualitativa"); field("Editorial").setText("Ediciones Morata"); idle()
        assertNull(layout("Año").error)
        assertTrue(layout("Año").isEndIconVisible)
        click("Guardar referencia")
        val deadline = System.nanoTime() + 5_000_000_000L
        while (ReferenciaRepository(context).listar().isEmpty() && System.nanoTime() < deadline) { Thread.sleep(20); idle() }
        Thread.sleep(50); idle()
        assertEquals("Flick, U.", ReferenciaRepository(context).listar().single().autores)
        assertTrue(views().filterIsInstance<android.widget.TextView>().any { it.text.toString() == "Cita: (Flick, 2015)" })
        controller.pause().stop().destroy()
    }
}
