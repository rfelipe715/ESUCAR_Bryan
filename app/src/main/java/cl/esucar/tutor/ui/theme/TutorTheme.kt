package cl.esucar.tutor.ui.theme

import android.graphics.Color
import cl.esucar.tutor.domain.model.DeliveryStatus

/** Paleta institucional (verde Carabineros) y colores de estado con contraste AA sobre su fondo. */
object TutorTheme {
    val green=Color.rgb(29,81,57)
    val primary=Color.rgb(29,125,95)
    val accent=Color.rgb(138,170,69)
    val ink=Color.rgb(25,45,34)
    val muted=Color.rgb(77,98,85)
    val pale=Color.rgb(224,239,223)
    val background=Color.rgb(244,247,243)
    val outline=Color.rgb(218,229,218)
    val error=Color.rgb(160,32,32)
    val warningBg=Color.rgb(255,236,220)
    val warningInk=Color.rgb(122,58,0)

    /** Fondo y texto del chip de cada estado de entrega. */
    fun status(status: DeliveryStatus): Pair<Int,Int> = when (status) {
        DeliveryStatus.NOT_STARTED -> Color.rgb(232,236,233) to Color.rgb(61,74,66)
        DeliveryStatus.IN_PROGRESS -> Color.rgb(255,240,199) to Color.rgb(110,78,0)
        DeliveryStatus.SUBMITTED -> Color.rgb(219,232,255) to Color.rgb(25,64,138)
        DeliveryStatus.APPROVED -> Color.rgb(212,238,214) to Color.rgb(20,92,44)
    }
}
