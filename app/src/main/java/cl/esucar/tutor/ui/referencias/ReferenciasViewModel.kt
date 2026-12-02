package cl.esucar.tutor.ui.referencias

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.esucar.tutor.domain.apa.Apa
import cl.esucar.tutor.domain.model.Referencia
import cl.esucar.tutor.domain.model.TipoFuente
import cl.esucar.tutor.domain.repository.ReferenciaStore
import cl.esucar.tutor.domain.validacion.CampoRef
import cl.esucar.tutor.domain.validacion.ReferenciaValidator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Estado inmutable de la pantalla «Mis referencias».
 * [editando] = null: formulario cerrado; 0: referencia nueva; otro valor: id de la fila que se edita.
 */
data class ReferenciasState(
    val lista: List<Referencia> = emptyList(),
    val cargando: Boolean = true,
    val editando: Long? = null,
    val tipo: TipoFuente = TipoFuente.LIBRO,
    val borrador: Map<String, String> = emptyMap(),
    val errores: Map<String, String> = emptyMap(),
    val tocados: Set<String> = emptySet(),
    val guardando: Boolean = false,
    val mensaje: String = "",
    val mensajeId: Int = 0,
    /** Cambia cuando la pantalla debe reconstruirse (abrir/cerrar formulario, lista nueva). */
    val version: Int = 0
)

class ReferenciasViewModel(
    private val store: ReferenciaStore,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {
    private val mutable = MutableStateFlow(ReferenciasState())
    val state: StateFlow<ReferenciasState> = mutable.asStateFlow()
    val ui get() = state.value
    private fun update(cambio: (ReferenciasState) -> ReferenciasState) { mutable.value = cambio(mutable.value) }
    private fun avisar(texto: String) = update { it.copy(mensaje = texto, mensajeId = it.mensajeId + 1) }

    init { cargar() }

    /** SELECT: recupera las filas de la cuenta activa. */
    fun cargar() {
        update { it.copy(cargando = true) }
        viewModelScope.launch {
            val resultado = withContext(io) { runCatching { store.listar() } }
            update { s -> s.copy(cargando = false, lista = resultado.getOrDefault(s.lista), version = s.version + 1) }
            resultado.exceptionOrNull()?.let { avisar("No se pudieron leer tus referencias.") }
        }
    }

    /** Al cambiar de cuenta se descarta el formulario y se recarga la base del nuevo usuario. */
    fun reiniciarSesion() { mutable.value = ReferenciasState(version = ui.version + 1); cargar() }

    fun nueva() = update { it.copy(editando = 0, tipo = TipoFuente.LIBRO, borrador = emptyMap(), errores = emptyMap(), tocados = emptySet(), version = it.version + 1) }

    fun editar(referencia: Referencia) = update {
        it.copy(editando = referencia.id, tipo = referencia.tipo, errores = emptyMap(), tocados = emptySet(), version = it.version + 1,
            borrador = mapOf(CampoRef.AUTORES.clave to referencia.autores, CampoRef.ANIO.clave to referencia.anio,
                CampoRef.TITULO.clave to referencia.titulo, CampoRef.FUENTE.clave to referencia.fuente,
                CampoRef.DETALLE.clave to referencia.detalle, CampoRef.URL.clave to referencia.url))
    }

    fun cancelar() = update { it.copy(editando = null, borrador = emptyMap(), errores = emptyMap(), tocados = emptySet(), version = it.version + 1) }

    fun valor(campo: CampoRef) = ui.borrador[campo.clave].orEmpty()

    /** Validación por campo mientras se escribe: el error aparece junto al campo. */
    fun escribir(campo: CampoRef, texto: String) {
        val error = ReferenciaValidator.campo(campo, texto, ui.tipo)
        update { s -> s.copy(borrador = s.borrador + (campo.clave to texto), tocados = s.tocados + campo.clave,
            errores = if (error == null) s.errores - campo.clave else s.errores + (campo.clave to error)) }
    }

    /** Cambiar el tipo cambia qué campos son obligatorios: se revalidan los ya tocados. */
    fun cambiarTipo(tipo: TipoFuente) {
        if (tipo == ui.tipo) return
        update { s ->
            val errores = ReferenciaValidator.validar(borradorComoReferencia(s.copy(tipo = tipo))).filterKeys { it in s.tocados }
            s.copy(tipo = tipo, errores = errores, version = s.version + 1)
        }
    }

    private fun borradorComoReferencia(s: ReferenciasState = ui) = Referencia(
        id = s.editando ?: 0, tipo = s.tipo,
        autores = s.borrador[CampoRef.AUTORES.clave].orEmpty(), anio = s.borrador[CampoRef.ANIO.clave].orEmpty(),
        titulo = s.borrador[CampoRef.TITULO.clave].orEmpty(), fuente = s.borrador[CampoRef.FUENTE.clave].orEmpty(),
        detalle = s.borrador[CampoRef.DETALLE.clave].orEmpty(), url = s.borrador[CampoRef.URL.clave].orEmpty())

    /** Vista previa en vivo del formato APA (solo si no hay errores). */
    fun vistaPrevia(): Referencia? = borradorComoReferencia().takeIf { ui.editando != null && ReferenciaValidator.validar(it).isEmpty() }

    /** INSERT o UPDATE según [ReferenciasState.editando]. Devuelve false si el formulario tiene errores. */
    fun guardar(): Boolean {
        if (ui.guardando || ui.editando == null) return false
        val referencia = borradorComoReferencia()
        val errores = ReferenciaValidator.validar(referencia)
        if (errores.isNotEmpty()) {
            update { it.copy(errores = errores, tocados = it.tocados + errores.keys) }
            avisar("Revisa los campos marcados."); return false
        }
        update { it.copy(guardando = true) }
        viewModelScope.launch {
            val ok = withContext(io) {
                runCatching { if (referencia.id == 0L) store.insertar(referencia) > 0 else store.actualizar(referencia) }.getOrDefault(false)
            }
            update { it.copy(guardando = false) }
            if (ok) { cancelar(); avisar(if (referencia.id == 0L) "Referencia guardada" else "Referencia actualizada"); cargar() }
            else avisar("No se pudo guardar la referencia.")
        }
        return true
    }

    /** DELETE de una fila. */
    fun eliminar(id: Long) {
        viewModelScope.launch {
            val ok = withContext(io) { runCatching { store.eliminar(id) }.getOrDefault(false) }
            avisar(if (ok) "Referencia eliminada" else "No se pudo eliminar.")
            cargar()
        }
    }

    /** Inserta la bibliografía del programa que aún no está en la lista (compara por título y año). */
    fun importar(bibliografia: List<Referencia>) {
        viewModelScope.launch {
            val nuevas = withContext(io) {
                runCatching {
                    val existentes = store.listar().map { it.titulo.lowercase() to it.anio }.toSet()
                    bibliografia.filter { (it.titulo.lowercase() to it.anio) !in existentes }.onEach { store.insertar(it) }.size
                }.getOrDefault(-1)
            }
            avisar(when { nuevas < 0 -> "No se pudo importar la bibliografía."; nuevas == 0 -> "La bibliografía del programa ya está en tu lista."; else -> "$nuevas referencias agregadas" })
            cargar()
        }
    }

    fun textoApa(referencia: Referencia) = Apa.referencia(referencia)
    fun cita(referencia: Referencia) = Apa.cita(referencia)
}
