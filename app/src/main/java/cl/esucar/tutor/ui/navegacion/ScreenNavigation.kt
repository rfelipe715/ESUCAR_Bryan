package cl.esucar.tutor.ui.navegacion

import android.graphics.Color
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import cl.esucar.tutor.R
import cl.esucar.tutor.domain.model.DeliveryStatus
import cl.esucar.tutor.domain.model.Role
import cl.esucar.tutor.domain.model.Stage
import cl.esucar.tutor.nativo.Reminders
import cl.esucar.tutor.ui.auth.loginScreen
import cl.esucar.tutor.ui.components.*
import cl.esucar.tutor.ui.estudiante.*
import cl.esucar.tutor.ui.perfil.settings
import cl.esucar.tutor.ui.referencias.referencesScreen
import cl.esucar.tutor.ui.theme.TutorTheme
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationBarView

internal fun TutorScreenHost.navigate(destination: String, selected: String? = null) { vm.navigate(destination, selected) }

/** Reconstruye la pantalla completa a partir del estado actual (página, selección, sesión). */
internal fun TutorScreenHost.render() {
        authFields.clear(); authError=null; fields.clear(); refFields.clear(); refPreview=null
        syncStatus=null; syncSpinner=null; syncButton=null; deliveryError=null; checklistLabel=null; checklistProgress=null; productosBox=null
        val root = column().apply { setBackgroundColor(TutorTheme.background) }
        root.setOnApplyWindowInsetsListener { view, insets ->
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.ime())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop, insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            }
            insets
        }
        val loggedIn = auth.state.value.session != null
        val header = column().apply { setPadding(dp(24), dp(14), dp(24), dp(6)) }
        // En pantallas internas el logotipo se reduce para dar más espacio al contenido (jerarquía visual).
        if (!loggedIn || page == Pages.HOME) institutionBrand(header)
        addText(header, "ESUCAR  /  TUTOR VIRTUAL", 13f, green, true)
        if (loggedIn) addText(header, if (vm.role == Role.STUDENT) "${vm.program.title} · ${vm.program.cohort}" else "Panel docente · demostración", 14f, muted)
        root.addView(header)
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val frame = FrameLayout(this)
        content = column().apply { setPadding(dp(20), dp(8), dp(20), dp(20)) }
        // Ancho máximo de 840 dp: en tableta el contenido queda centrado y legible.
        val maxWidth = minOf(resources.displayMetrics.widthPixels, dp(840))
        frame.addView(content, FrameLayout.LayoutParams(maxWidth, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        scroll.addView(frame)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        if(!loggedIn) {
            setContentView(root); loginScreen(); UiAnimations.enter(content); return
        }
        val nav=BottomNavigationView(this).apply {
            labelVisibilityMode=NavigationBarView.LABEL_VISIBILITY_LABELED
            setBackgroundColor(Color.WHITE)
        }
        val icons=listOf(R.drawable.ic_home,R.drawable.ic_tasks,R.drawable.ic_guide,R.drawable.ic_help,R.drawable.ic_person)
        Pages.tabs.forEachIndexed { index,title -> nav.menu.add(0,100+index,index,title).setIcon(icons[index]) }
        nav.selectedItemId=100+Pages.tabs.indexOf(Pages.parent(page)).coerceAtLeast(0)
        nav.setOnItemSelectedListener { item -> navigate(Pages.tabs[item.itemId-100]); true }
        nav.setOnItemReselectedListener { item -> navigate(Pages.tabs[item.itemId-100]) }
        root.addView(nav)
        setContentView(root)
        when (page) {
            Pages.HOME -> home()
            Pages.DELIVERIES -> vm.stage(selected)?.let { detail(it) } ?: deliveries()
            Pages.CALENDAR -> calendarScreen()
            Pages.GUIDE -> cl.esucar.tutor.data.local.Catalog.chapter(selected.orEmpty())?.let { chapterScreen(it) } ?: guide()
            Pages.PROGRAM -> programScreen()
            Pages.REFERENCES -> referencesScreen()
            Pages.FAQ -> faqs()
            else -> settings()
        }
        UiAnimations.enter(content)
    }

internal fun TutorScreenHost.transition(stage: Stage,to: DeliveryStatus) {
        if(vm.transition(stage,to)) Reminders.schedule(this) else focusFirstError()
    }
