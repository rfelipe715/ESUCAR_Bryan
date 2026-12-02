package cl.esucar.tutor.ui.components

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.view.View
import android.widget.ProgressBar

/** Animaciones breves de retroalimentación. Respetan la preferencia global de Android de desactivarlas. */
object UiAnimations {
    const val ENTER_MS = 180L
    const val ERROR_MS = 220L
    const val PROGRESS_MS = 350L
    const val PRESS_MS = 90L
    const val PHOTO_MS = 300L
    const val EXPAND_MS = 200L

    private val enabled get() = ValueAnimator.areAnimatorsEnabled()

    /** Entrada de pantalla: aparece y sube 12 dp. */
    fun enter(view: View) {
        if (!enabled) return
        view.alpha=0f
        view.translationY=12f*view.resources.displayMetrics.density
        view.animate().alpha(1f).translationY(0f).setDuration(ENTER_MS).start()
    }
    /** Sacudida horizontal del campo con error. */
    fun error(view: View) {
        if (!enabled) return
        ObjectAnimator.ofFloat(view,"translationX",0f,-8f,8f,-4f,4f,0f).apply { duration=ERROR_MS; start() }
    }
    /** Barra de progreso que avanza en lugar de saltar. */
    fun progress(view: ProgressBar, target: Int) {
        if (!enabled) { view.progress=target; return }
        ObjectAnimator.ofInt(view,"progress",view.progress,target).apply { duration=PROGRESS_MS; start() }
    }
    /** Botón que se hunde levemente al tocarlo: confirma la pulsación. */
    fun press(view: View) {
        if (!enabled) return
        view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(PRESS_MS).withEndAction {
            view.animate().scaleX(1f).scaleY(1f).setDuration(PRESS_MS).start()
        }.start()
    }
    /** Foto recién cargada: aparece con un fundido. */
    fun fadeIn(view: View) {
        if (!enabled) return
        view.alpha=0f
        view.animate().alpha(1f).setDuration(PHOTO_MS).start()
    }
}
