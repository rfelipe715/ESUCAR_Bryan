package cl.esucar.tutor.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import cl.esucar.tutor.data.repository.AuthRepository
import cl.esucar.tutor.ui.auth.LoginViewModel
import cl.esucar.tutor.data.repository.Repository
import cl.esucar.tutor.domain.repository.TutorStore
import cl.esucar.tutor.ui.navegacion.TutorViewModel

/** Composición manual de dependencias; usa el contexto de aplicación. */
// Kotlin: `context` es un parámetro del constructor primario. Sin `val` no se convierte en propiedad,
// pero sí puede usarse en los inicializadores de propiedades (los bloques lazy lo capturan).
class AppContainer(context: Context) {
    // by lazy: los repositorios se crean recién cuando alguien los pide por primera vez (guía §4.3).
    val authRepository by lazy { AuthRepository(context.applicationContext) }
    // El tipo declarado es la interfaz TutorStore: quien lo use no sabe que detrás hay SharedPreferences.
    val tutorStore: TutorStore by lazy { Repository(context.applicationContext) }
    // Kotlin: `object : Interfaz { ... }` es una expresión de objeto (clase anónima, como `new Interfaz() {...}`
    // en Java). La fábrica existe porque ViewModelProvider solo sabe crear ViewModels sin parámetros; aquí
    // le indicamos cómo construirlos entregándoles sus dependencias (inyección manual).
    val viewModelFactory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        // Kotlin: `<T : ViewModel>` es un genérico con límite superior (T debe ser ViewModel o subclase).
        // `LoginViewModel::class.java` obtiene la Class de Java. `as T` es un cast sin comprobar (por eso el @Suppress).
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if(modelClass.isAssignableFrom(LoginViewModel::class.java)) return LoginViewModel(authRepository) as T
            // require(condición) lanza IllegalArgumentException si la condición es falsa (guía §9).
            require(modelClass.isAssignableFrom(TutorViewModel::class.java))
            return TutorViewModel(tutorStore) as T
        }
    }
}
