package cl.esucar.tutor.ui.components

import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.LinearLayout
import cl.esucar.tutor.data.repository.AuthRepository
import cl.esucar.tutor.nativo.Fotos
import cl.esucar.tutor.ui.navegacion.TutorScreenHost
import cl.esucar.tutor.ui.navegacion.TutorViewModel
import com.google.android.material.progressindicator.CircularProgressIndicator

/**
 * Botones de cámara y galería para un destino de foto ("perfil" o id de hito).
 * Mientras la foto se procesa se muestra un indicador circular en lugar de los botones.
 */
internal fun TutorScreenHost.photoControls(parent: LinearLayout, target: String) {
    if (vm.ui.photoBusy == target) {
        val loading = row()
        loading.addView(CircularProgressIndicator(this).apply { isIndeterminate = true; contentDescription = "Procesando foto" },
            LinearLayout.LayoutParams(dp(36), dp(36)))
        loading.addView(label("  Ajustando tamaño y orientación…", 14f, muted))
        parent.addView(loading)
        return
    }
    if (!vm.canChangePhoto(target)) return
    val buttons = row()
    parent.addView(buttons, LinearLayout.LayoutParams(-1, -2))
    val left = column(); val right = column()
    buttons.addView(left, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(4) })
    buttons.addView(right, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(4) })
    button(left, "Tomar foto") { requestCamera(target) }
    button(right, "Galería") { photoTarget = target; launchGallery() }
    if (vm.photoOf(target).isNotBlank()) button(parent, "Quitar foto") {
        AlertDialog.Builder(this).setTitle("Quitar foto")
            .setMessage("La imagen se borrará de este dispositivo.")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Quitar") { _, _ -> Fotos.eliminar(vm.removePhoto(target)) }.show()
    }
}

/** Flujo de permiso: concedido → cámara; explicación previa si Android lo sugiere; si no, se solicita. */
internal fun TutorScreenHost.requestCamera(target: String) {
    if (!packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
        vm.message("Este dispositivo no tiene cámara. Elige una foto de la galería."); return
    }
    photoTarget = target
    when {
        checkSelfPermission(TutorScreenHost.CAMERA) == PackageManager.PERMISSION_GRANTED -> launchCamera()
        shouldShowRequestPermissionRationale(TutorScreenHost.CAMERA) -> AlertDialog.Builder(this)
            .setTitle("Permiso de cámara")
            .setMessage("La cámara se usa solo para fotografiar tu evidencia o tu foto de perfil. La imagen queda en este dispositivo.")
            .setNegativeButton("Ahora no") { _, _ -> photoTarget = null }
            .setPositiveButton("Continuar") { _, _ -> cameraPermission.launch(TutorScreenHost.CAMERA) }.show()
        else -> cameraPermission.launch(TutorScreenHost.CAMERA)
    }
}

internal fun TutorScreenHost.onCameraPermission(granted: Boolean) {
    if (granted) { launchCamera(); return }
    photoTarget = null
    if (!shouldShowRequestPermissionRationale(TutorScreenHost.CAMERA)) {
        // Denegado de forma permanente: solo se puede habilitar desde Ajustes de Android.
        AlertDialog.Builder(this).setTitle("Cámara bloqueada")
            .setMessage("Activa el permiso de cámara en Ajustes o elige una foto de la galería.")
            .setNegativeButton("Cerrar", null)
            .setPositiveButton("Abrir Ajustes") { _, _ ->
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
            }.show()
    } else vm.message("Sin permiso de cámara. Puedes elegir una foto de la galería.")
}

private fun TutorScreenHost.launchCamera() {
    try { takePicture.launch(Fotos.uriCamara(this)) }
    catch (_: android.content.ActivityNotFoundException) { photoTarget = null; vm.message("No hay una aplicación de cámara disponible.") }
    catch (_: IllegalArgumentException) { photoTarget = null; vm.message("No se pudo preparar la cámara. Elige una foto de la galería.") }
}

/** La imagen (cámara o galería) se copia al almacenamiento interno de la cuenta en segundo plano. */
internal fun TutorScreenHost.onPhotoReady(uri: Uri) {
    val target = photoTarget ?: return
    photoTarget = null
    val appContext = applicationContext
    val accountFolder = AuthRepository(appContext).dataFile
    val name = if (target == TutorViewModel.PROFILE_PHOTO) "perfil" else "evidencia_$target"
    vm.processPhoto(target) { Fotos.guardar(appContext, uri, accountFolder, name) }
}
