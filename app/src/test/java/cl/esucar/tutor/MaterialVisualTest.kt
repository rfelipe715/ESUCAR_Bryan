package cl.esucar.tutor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.ScrollView
import cl.esucar.tutor.data.repository.AuthRepository
import cl.esucar.tutor.ui.navegacion.Pages
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration

/** Exporta capturas del renderizador Android (app/build/visual-review) para revisar tipografía, colores y proporciones. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35],qualifiers="w393dp-h851dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MaterialVisualTest {
    private val width=786
    private val height=1702

    private fun draw(activity: MainActivity, name: String, scrollTo: Int = 0) {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(700))
        val view=activity.window.decorView
        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY))
        view.layout(0,0,width,height)
        if(scrollTo>0) { findScroll(view)?.scrollTo(0,scrollTo) }
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(300))
        val bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val folder=File("build/visual-review").apply { mkdirs() }
        File(folder,"$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
    }
    private fun findScroll(view: View): ScrollView? = when(view) {
        is ScrollView -> view
        is android.view.ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { findScroll(view.getChildAt(it)) }
        else -> null
    }

    @Test fun renderMainScreens() {
        val context=RuntimeEnvironment.getApplication()
        context.getSharedPreferences("auth_v1",Context.MODE_PRIVATE).edit().clear().commit()
        Robolectric.buildActivity(MainActivity::class.java).setup().visible().also { draw(it.get(),"login-material3"); it.pause().stop().destroy() }
        AuthRepository(context).register("Ana Pérez","visual@example.org","PruebaVisual123")
        val controller=Robolectric.buildActivity(MainActivity::class.java).setup().visible()
        val activity=controller.get()
        draw(activity,"inicio-material3")
        draw(activity,"inicio-material3-abajo",1100)
        activity.vm.navigate(Pages.DELIVERIES); draw(activity,"entregas")
        activity.vm.navigate(Pages.DELIVERIES,activity.vm.stages.first().id); draw(activity,"entrega-detalle"); draw(activity,"entrega-detalle-abajo",2600)
        activity.vm.navigate(Pages.CALENDAR); draw(activity,"calendario")
        activity.vm.navigate(Pages.GUIDE); draw(activity,"guia")
        activity.vm.navigate(Pages.GUIDE,"cap1"); draw(activity,"guia-capitulo")
        activity.vm.navigate(Pages.PROGRAM); draw(activity,"programa")
        activity.vm.navigate(Pages.FAQ); draw(activity,"consultas")
        activity.vm.navigate(Pages.PROFILE); draw(activity,"perfil")
        activity.vm.navigate(Pages.REFERENCES); draw(activity,"referencias")
        activity.refs.nueva(); draw(activity,"referencias-formulario")
        controller.pause().stop().destroy()
    }
}
