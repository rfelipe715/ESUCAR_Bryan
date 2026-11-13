package cl.esucar.tutor.ui.auth

import android.graphics.Color
import android.text.InputType
import android.text.method.PasswordTransformationMethod
import android.widget.*
import cl.esucar.tutor.ui.components.*
import cl.esucar.tutor.ui.navegacion.TutorScreenHost

// Pantalla de login como función de extensión. Lee el estado actual una vez (auth.state.value) y dibuja según él.
internal fun TutorScreenHost.loginScreen() {
    val state=auth.state.value
    addText(content,"Bienvenido a tu tutor virtual",24f,ink,true)
    addText(content,"Tu guía para avanzar en Trabajo de Título.",15f,muted)
    card { box ->
        addText(box,if(state.register) "Crear tu cuenta" else "Inicia sesión",24f,ink,true)
        // Función local con un parámetro por defecto (password=false); se reutiliza para cada campo del formulario.
        fun field(key: String,title: String,value: String,password: Boolean=false) {
            val component=cl.esucar.tutor.ui.components.ValidatedField(this,title,value,false,if(password) "De 8 a 128 caracteres" else if(key=="email") "Correo de tu cuenta local" else "De 2 a 60 caracteres")
            component.editor.isSaveEnabled=false
            component.editor.inputType=when { password -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD; key=="email" -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS; else -> InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS }
            if(password) component.editor.transformationMethod=PasswordTransformationMethod.getInstance()
            authFields[key]=component; box.addView(component)
            // Cada tecla envía el texto al ViewModel; este valida y publica los errores en su StateFlow.
            watch(component.editor) { auth.edit(key,it) }
            component.showResult(state.errors[key],false)
        }
        if(state.register) field("name","Nombre completo",state.name)
        field("email","Correo electrónico",state.email)
        field("password","Contraseña",state.password,true)
        if(state.register) field("confirmation","Confirmar contraseña",state.confirmation,true)
        box.addView(com.google.android.material.checkbox.MaterialCheckBox(this).apply {
            text="Mostrar contraseña"; minHeight=dp(48)
            // `_` marca un parámetro que no se usa (el propio checkbox); `shown` es el nuevo valor marcado.
            setOnCheckedChangeListener { _,shown ->
                listOf("password","confirmation").forEach { key -> authFields[key]?.editor?.let { edit ->
                    edit.transformationMethod=if(shown) null else PasswordTransformationMethod.getInstance(); edit.setSelection(edit.text?.length ?: 0)
                } }
            }
        })
        // also { }: hace algo extra con el objeto (agregarlo a la tarjeta) y devuelve el mismo objeto para asignarlo.
        authError=label(state.message,14f,Color.rgb(160,32,32)).also { it.accessibilityLiveRegion=android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE; box.addView(it) }
        if(state.busy) box.addView(com.google.android.material.progressindicator.CircularProgressIndicator(this).apply { contentDescription="Comprobando tu cuenta" },LinearLayout.LayoutParams(dp(40),dp(40)))
        // submit() lanza una corrutina y retorna enseguida; el resultado llega después por el StateFlow.
        button(box,if(state.register) "Crear cuenta" else "Ingresar",true) { auth.submit() }
        (box.getChildAt(box.childCount-1) as Button).isEnabled=!state.busy
        button(box,if(state.register) "Ya tengo cuenta · Iniciar sesión" else "Primera vez · Crear cuenta") { auth.mode(!state.register) }
        (box.getChildAt(box.childCount-1) as Button).isEnabled=!state.busy
    }
    addText(content,"Acceso local de este dispositivo. No utiliza cuentas institucionales ni sincroniza con un servidor. Al desinstalar la app se eliminan las cuentas y los datos.",14f,muted)
    if(state.register) addText(content,"La primera cuenta recuperará los avances de la versión anterior. Después, cada cuenta tendrá sus propios datos. El perfil docente sigue siendo una demostración académica.",14f,muted)
}

