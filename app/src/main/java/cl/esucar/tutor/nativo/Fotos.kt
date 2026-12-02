package cl.esucar.tutor.nativo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Cámara y galería. La cámara escribe en un archivo temporal compartido por FileProvider (sin acceso global
 * a almacenamiento). Luego la foto se reduce, se endereza según EXIF y se copia al almacenamiento interno
 * de la cuenta activa: filesDir/fotos/<archivo de la cuenta>/. Llamar [guardar] fuera del hilo principal.
 */
object Fotos {
    const val MAX_LADO = 1280
    private const val CALIDAD_JPEG = 85

    /** URI content:// donde la app de cámara guardará la captura. Siempre el mismo archivo: sobrevive a recreaciones. */
    fun uriCamara(context: Context): Uri {
        val archivo = File(context.cacheDir, "camara").apply { mkdirs() }.resolve("captura.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fotos", archivo)
    }

    /**
     * Copia la imagen de [origen] como «nombre.jpg» en la carpeta de la cuenta y devuelve su ruta absoluta.
     * Lanza IllegalArgumentException si la imagen no se puede leer.
     */
    fun guardar(context: Context, origen: Uri, carpetaCuenta: String, nombre: String): String {
        val resolver = context.contentResolver
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(origen)?.use { BitmapFactory.decodeStream(it, null, limites) }
        require(limites.outWidth > 0 && limites.outHeight > 0) { "El archivo seleccionado no es una imagen válida." }
        val opciones = BitmapFactory.Options().apply { inSampleSize = muestreo(limites.outWidth, limites.outHeight, MAX_LADO) }
        val leida = resolver.openInputStream(origen)?.use { BitmapFactory.decodeStream(it, null, opciones) }
            ?: throw IllegalArgumentException("No se pudo leer la imagen.")
        val rotacion = resolver.openInputStream(origen)?.use { gradosExif(ExifInterface(it)) } ?: 0
        val final = escalar(rotar(leida, rotacion), MAX_LADO)
        val carpeta = File(context.filesDir, "fotos/$carpetaCuenta").apply { mkdirs() }
        // Nombre nuevo en cada guardado: evita que la interfaz muestre una versión anterior desde caché.
        carpeta.listFiles { f -> f.name.startsWith("${nombre}_") }?.forEach { it.delete() }
        val destino = File(carpeta, "${nombre}_${System.nanoTime()}.jpg")
        destino.outputStream().use { final.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, it) }
        File(context.cacheDir, "camara/captura.jpg").delete()
        return destino.absolutePath
    }

    /** Lee una miniatura reducida al tamaño en que se mostrará (evita cargar fotos completas en memoria). */
    fun miniatura(ruta: String, ladoPx: Int): Bitmap? {
        val archivo = File(ruta)
        if (ruta.isBlank() || !archivo.exists()) return null
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(archivo.absolutePath, limites)
        val opciones = BitmapFactory.Options().apply { inSampleSize = muestreo(limites.outWidth, limites.outHeight, ladoPx) }
        return BitmapFactory.decodeFile(archivo.absolutePath, opciones)
    }

    fun eliminar(ruta: String) { if (ruta.isNotBlank()) File(ruta).delete() }

    /** Mayor potencia de 2 que mantiene el lado mayor sobre [maximo]. */
    fun muestreo(ancho: Int, alto: Int, maximo: Int): Int {
        var muestra = 1
        while (maxOf(ancho, alto) / (muestra * 2) >= maximo) muestra *= 2
        return muestra
    }

    private fun gradosExif(exif: ExifInterface) = when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90
        ExifInterface.ORIENTATION_ROTATE_180 -> 180
        ExifInterface.ORIENTATION_ROTATE_270 -> 270
        else -> 0
    }

    private fun rotar(bitmap: Bitmap, grados: Int): Bitmap =
        if (grados == 0) bitmap else Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(grados.toFloat()) }, true)

    private fun escalar(bitmap: Bitmap, maximo: Int): Bitmap {
        val lado = maxOf(bitmap.width, bitmap.height)
        if (lado <= maximo) return bitmap
        val factor = maximo.toFloat() / lado
        return Bitmap.createScaledBitmap(bitmap, (bitmap.width * factor).toInt().coerceAtLeast(1), (bitmap.height * factor).toInt().coerceAtLeast(1), true)
    }
}
