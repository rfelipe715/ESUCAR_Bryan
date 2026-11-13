package cl.esucar.tutor.data.remote

import cl.esucar.tutor.data.repository.Repository
import cl.esucar.tutor.domain.model.*
import cl.esucar.tutor.domain.validacion.*
import cl.esucar.tutor.domain.repository.*

import android.app.job.*
import android.content.ComponentName
import android.content.Context
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/**
 * Descarga el JSON de FAQ. Es código BLOQUEANTE (se queda esperando a la red), así que nunca debe llamarse
 * en el hilo principal. Se invoca desde TutorViewModel.synchronize dentro de withContext(Dispatchers.IO)
 * y desde ContentSyncService en un Thread propio (guía §10.7 y §10.11).
 */
object ContentSync {
    fun update(context: Context): String {
        // Repository fijado al archivo de la cuenta con sesión activa. Se usa el nombre completo del paquete
        // (cl.esucar...AuthRepository) en lugar de un import; funciona igual, solo es más largo.
        val repo = Repository(context,cl.esucar.tutor.data.repository.AuthRepository(context).dataFile)
        val address = repo.endpoint
        // require lanza IllegalArgumentException con este mensaje; quien llama lo captura con runCatching.
        require(address.startsWith("https://")) { "Configura una URL HTTPS de contenidos." }
        // `as` es un cast: openConnection() devuelve URLConnection y aquí sabemos que es HTTPS.
        val connection = URL(address).openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.instanceFollowRedirects = false
            require(connection.responseCode == 200) { "La fuente respondió HTTP ${connection.responseCode}. Usa la URL directa al JSON." }
            // Kotlin: `use { }` cierra el recurso al terminar, aunque ocurra una excepción (como try-with-resources
            // en Java). Lo que devuelve `use` es la última línea del bloque: output.toByteArray().
            // 1_048_576 = 1 MB; los guiones bajos en números solo ayudan a leer.
            val bytes = connection.inputStream.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    require(output.size() + count <= 1_048_576) { "El archivo supera 1 MB." }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            repo.cacheFaqs(bytes.toString(Charsets.UTF_8))
            return "Preguntas actualizadas y disponibles sin conexión."
        } finally { connection.disconnect() }
    }
}
/**
 * Tarea periódica del sistema (JobScheduler). Ojo: aquí NO se usan corrutinas, sino un Thread manual.
 * Es un buen punto de comparación con TutorViewModel.synchronize (guía §10.11).
 */
class ContentSyncService : JobService() {
    // Thread? : puede ser null mientras no haya una tarea en curso.
    private var task: Thread? = null
    // onStartJob se ejecuta en el hilo principal, por eso la descarga se hace en otro hilo.
    // `.also { it.start() }` inicia el hilo y deja el mismo objeto guardado en `task`.
    // Devolver true significa "el trabajo continúa en segundo plano; avisaré con jobFinished()".
    override fun onStartJob(params: JobParameters): Boolean {
        task = Thread {
            val retry = runCatching { ContentSync.update(this) }.isFailure
            if (!Thread.currentThread().isInterrupted) jobFinished(params, retry)
        }.also { it.start() }
        return true
    }
    // `task?.interrupt()`: llamada segura; si task es null, no hace nada (guía §3).
    override fun onStopJob(params: JobParameters): Boolean { task?.interrupt(); return true }
    // Kotlin: `companion object` agrupa miembros "estáticos" de la clase: se llama ContentSyncService.schedule(ctx)
    // sin crear un ContentSyncService. A diferencia de un `object` suelto, pertenece a esta clase (guía §4.3).
    companion object {
        // 6 * 60 * 60 * 1000L = 6 horas en milisegundos; la L final hace que el número sea Long.
        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            scheduler.cancel(100)
            if (cl.esucar.tutor.data.repository.AuthRepository(context).currentEmail!=null && Repository(context).endpoint.isNotBlank()) scheduler.schedule(JobInfo.Builder(100,
                ComponentName(context, ContentSyncService::class.java)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(6 * 60 * 60 * 1000L).setPersisted(true).build())
        }
    }
}
