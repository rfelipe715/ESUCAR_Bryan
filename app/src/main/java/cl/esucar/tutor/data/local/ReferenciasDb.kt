package cl.esucar.tutor.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Base SQLite de referencias bibliográficas. Cada cuenta local tiene su propio archivo .db,
 * igual que su archivo de SharedPreferences.
 */
class ReferenciasDb(context: Context, nombreArchivo: String) : SQLiteOpenHelper(context, nombreArchivo, null, VERSION) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE $TABLA (
                $ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $TIPO TEXT NOT NULL,
                $AUTORES TEXT NOT NULL,
                $ANIO TEXT NOT NULL,
                $TITULO TEXT NOT NULL,
                $FUENTE TEXT NOT NULL,
                $DETALLE TEXT NOT NULL DEFAULT '',
                $URL TEXT NOT NULL DEFAULT '',
                $CREADA INTEGER NOT NULL
            )
        """.trimIndent())
    }

    /** Versión 1: no hay migraciones todavía. Una versión 2 agregaría aquí ALTER TABLE. */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    companion object {
        const val VERSION = 1
        const val TABLA = "referencias"
        const val ID = "id"
        const val TIPO = "tipo"
        const val AUTORES = "autores"
        const val ANIO = "anio"
        const val TITULO = "titulo"
        const val FUENTE = "fuente"
        const val DETALLE = "detalle"
        const val URL = "url"
        const val CREADA = "creada"
    }
}
