package cl.esucar.tutor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Looper
import android.provider.MediaStore
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import cl.esucar.tutor.data.repository.AuthRepository
import cl.esucar.tutor.nativo.Fotos
import com.google.android.material.bottomnavigation.BottomNavigationView
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Cámara/galería: reducción de tamaño, carpeta por cuenta y flujo de permiso. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FotosTest {
    private val context get() = RuntimeEnvironment.getApplication()
    @Before fun reset() {
        context.getSharedPreferences("auth_v1", Context.MODE_PRIVATE).edit().clear().commit()
        AuthRepository(context).register("Ana", "fotos@example.org", "ClaveSegura123")
    }
    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    @Test fun sampleSizeKeepsLongestSideAboveTarget() {
        assertEquals(1, Fotos.muestreo(1000, 800, 1280))
        assertEquals(2, Fotos.muestreo(4000, 3000, 1280))
        assertEquals(4, Fotos.muestreo(6000, 4000, 1280))
    }

    @Test fun savedPhotoIsResizedAndStoredInTheAccountFolder() {
        val source = File(context.cacheDir, "grande.jpg")
        source.outputStream().use { Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, it) }
        val folder = AuthRepository(context).dataFile
        val path = Fotos.guardar(context, Uri.fromFile(source), folder, "perfil")
        assertTrue(path.startsWith(File(context.filesDir, "fotos/$folder").absolutePath))
        val second = Fotos.guardar(context, Uri.fromFile(source), folder, "perfil")
        assertFalse("La foto anterior se reemplaza", File(path).exists())
        assertTrue(File(second).exists())
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(second, bounds)
        assertEquals(Fotos.MAX_LADO, maxOf(bounds.outWidth, bounds.outHeight))
        assertNotNull(Fotos.miniatura(second, 96))
    }

    @Test fun invalidImageIsRejected() {
        val text = File(context.cacheDir, "nota.txt").apply { writeText("no es imagen") }
        assertTrue(runCatching { Fotos.guardar(context, Uri.fromFile(text), "cuenta", "perfil") }.isFailure)
    }

    @Test fun takePhotoRequestsCameraPermissionAtRuntime() {
        shadowOf(context.packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, true)
        shadowOf(context).denyPermissions(Manifest.permission.CAMERA)
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup(); idle()
        fun views(v: View = controller.get().window.decorView): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { views(v.getChildAt(it)) } else emptyList()
        val nav = views().filterIsInstance<BottomNavigationView>().first()
        nav.selectedItemId = (0 until nav.menu.size()).map { nav.menu.getItem(it) }.first { it.title == "Perfil" }.itemId; idle()
        views().filterIsInstance<Button>().first { it.text == "Tomar foto" }.performClick(); idle()
        assertTrue(shadowOf(controller.get()).lastRequestedPermission.requestedPermissions.contains(Manifest.permission.CAMERA))
        controller.pause().stop().destroy()
    }

    @Test fun grantedPermissionOpensCameraWithFileProviderUri() {
        // Configuración del FileProvider: autoridad registrada y carpeta compartida = la que usa Fotos.uriCamara.
        assertNotNull(context.packageManager.resolveContentProvider("${context.packageName}.fotos", 0))
        val parser = context.resources.getXml(R.xml.file_paths)
        var shared: String? = null
        while (parser.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT)
            if (parser.eventType == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "cache-path") shared = parser.getAttributeValue(null, "path")
        assertEquals("camara/", shared)
        // FileProvider compara rutas con «/»: en Windows (solo al probar en la JVM) no puede resolverlas.
        if (File.separatorChar != '/') return
        shadowOf(context.packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, true)
        shadowOf(context).grantPermissions(Manifest.permission.CAMERA)
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup(); idle()
        fun views(v: View = controller.get().window.decorView): List<View> = listOf(v) + if (v is ViewGroup) (0 until v.childCount).flatMap { views(v.getChildAt(it)) } else emptyList()
        val nav = views().filterIsInstance<BottomNavigationView>().first()
        nav.selectedItemId = (0 until nav.menu.size()).map { nav.menu.getItem(it) }.first { it.title == "Perfil" }.itemId; idle()
        views().filterIsInstance<Button>().first { it.text == "Tomar foto" }.performClick(); idle()
        val intent = shadowOf(controller.get()).nextStartedActivityForResult.intent
        assertEquals(MediaStore.ACTION_IMAGE_CAPTURE, intent.action)
        @Suppress("DEPRECATION") val output = intent.getParcelableExtra<Uri>(MediaStore.EXTRA_OUTPUT)!!
        assertEquals("content", output.scheme)
        assertEquals("${context.packageName}.fotos", output.authority)
        // La URI del FileProvider apunta al archivo temporal: una captura escrita ahí se puede guardar.
        context.contentResolver.openOutputStream(output)!!.use { Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, it) }
        val saved = Fotos.guardar(context, output, AuthRepository(context).dataFile, "perfil")
        assertTrue(File(saved).exists())
        assertFalse("La captura temporal se elimina", File(context.cacheDir, "camara/captura.jpg").exists())
        controller.pause().stop().destroy()
    }
}
