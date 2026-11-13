package cl.esucar.tutor

import android.app.Application
import cl.esucar.tutor.di.AppContainer

/**
 * Clase Application: Android crea UNA sola instancia al iniciar el proceso, antes que cualquier Activity.
 * Se registra en AndroidManifest.xml con android:name=".TutorApp".
 */
class TutorApp : Application() {
    // Kotlin: `by lazy { ... }` es una propiedad delegada. El bloque se ejecuta solo la primera vez que
    // alguien lee `container`; las lecturas siguientes devuelven el mismo objeto (guía §4.3).
    val container: AppContainer by lazy { AppContainer(this) }
}
