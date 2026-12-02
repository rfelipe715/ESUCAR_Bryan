package cl.esucar.tutor.data.repository

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import cl.esucar.tutor.data.local.ReferenciasDb
import cl.esucar.tutor.data.local.ReferenciasDb.Companion.ANIO
import cl.esucar.tutor.data.local.ReferenciasDb.Companion.AUTORES
import cl.esucar.tutor.data.local.ReferenciasDb.Companion.CREADA
import cl.esucar.tutor.data.local.ReferenciasDb.Companion.DETALLE
import cl.esucar.tutor.data.local.ReferenciasDb.Companion.FUENTE
import cl.esucar.tutor.data.local.ReferenciasDb.Companion.ID
import cl.esucar.tutor.data.local.ReferenciasDb.Companion.TABLA
import cl.esucar.tutor.data.local.ReferenciasDb.Companion.TIPO
import cl.esucar.tutor.data.local.ReferenciasDb.Companion.TITULO
import cl.esucar.tutor.data.local.ReferenciasDb.Companion.URL
import cl.esucar.tutor.domain.model.Referencia
import cl.esucar.tutor.domain.model.TipoFuente
import cl.esucar.tutor.domain.repository.ReferenciaStore

/**
 * CRUD SQLite. La base se resuelve en cada operación según la sesión activa, por eso cambiar de cuenta
 * cambia de archivo sin reconstruir el repositorio. Se usan ContentValues y argumentos «?» (sin concatenar SQL).
 * Llamar fuera del hilo principal (ReferenciasViewModel usa Dispatchers.IO).
 */
class ReferenciaRepository(private val context: Context, private val fixedDataFile: String? = null) : ReferenciaStore {
    /** referencias_<últimos 16 caracteres del archivo de la cuenta>.db: nombre corto y distinto por cuenta. */
    private val nombreDb get() = "referencias_${(fixedDataFile ?: AuthRepository(context).dataFile).takeLast(16)}.db"

    private fun <T> conBase(bloque: (android.database.sqlite.SQLiteDatabase) -> T): T =
        ReferenciasDb(context, nombreDb).use { helper -> bloque(helper.writableDatabase) }

    override fun listar(): List<Referencia> = conBase { db ->
        db.query(TABLA, null, null, null, null, null, "$AUTORES COLLATE NOCASE, $ANIO").use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.aReferencia()) }
        }
    }

    override fun insertar(referencia: Referencia): Long = conBase { db ->
        db.insertOrThrow(TABLA, null, referencia.aValores().apply { put(CREADA, System.currentTimeMillis()) })
    }

    override fun actualizar(referencia: Referencia): Boolean = conBase { db ->
        db.update(TABLA, referencia.aValores(), "$ID = ?", arrayOf(referencia.id.toString())) == 1
    }

    override fun eliminar(id: Long): Boolean = conBase { db ->
        db.delete(TABLA, "$ID = ?", arrayOf(id.toString())) == 1
    }

    private fun Referencia.aValores() = ContentValues().apply {
        put(TIPO, tipo.name); put(AUTORES, autores.trim()); put(ANIO, anio.trim()); put(TITULO, titulo.trim())
        put(FUENTE, fuente.trim()); put(DETALLE, detalle.trim()); put(URL, url.trim())
    }

    private fun Cursor.aReferencia() = Referencia(
        id = getLong(getColumnIndexOrThrow(ID)),
        tipo = runCatching { TipoFuente.valueOf(getString(getColumnIndexOrThrow(TIPO))) }.getOrDefault(TipoFuente.LIBRO),
        autores = getString(getColumnIndexOrThrow(AUTORES)),
        anio = getString(getColumnIndexOrThrow(ANIO)),
        titulo = getString(getColumnIndexOrThrow(TITULO)),
        fuente = getString(getColumnIndexOrThrow(FUENTE)),
        detalle = getString(getColumnIndexOrThrow(DETALLE)),
        url = getString(getColumnIndexOrThrow(URL))
    )
}
