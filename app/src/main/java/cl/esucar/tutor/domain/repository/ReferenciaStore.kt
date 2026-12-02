package cl.esucar.tutor.domain.repository

import cl.esucar.tutor.domain.model.Referencia

/** Contrato CRUD de «Mis referencias». La implementación real usa SQLite; las pruebas usan memoria. */
interface ReferenciaStore {
    fun listar(): List<Referencia>
    /** Inserta y devuelve el id asignado por la base de datos. */
    fun insertar(referencia: Referencia): Long
    /** Devuelve true si se actualizó una fila. */
    fun actualizar(referencia: Referencia): Boolean
    fun eliminar(id: Long): Boolean
}
