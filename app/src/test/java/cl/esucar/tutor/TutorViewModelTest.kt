package cl.esucar.tutor

import cl.esucar.tutor.data.local.Catalog
import cl.esucar.tutor.domain.model.*
import cl.esucar.tutor.domain.validacion.*
import cl.esucar.tutor.domain.repository.*
import cl.esucar.tutor.ui.navegacion.*
import cl.esucar.tutor.ui.components.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class MemoryStore : TutorStore {
    override var role=Role.STUDENT
    override var name="Estudiante"
    override var endpoint=""
    override var reminders=false
    override var program="tt2_2025"
    override var photo=""
    override var finalChecked=emptySet<Int>()
    override val syncTime="Sin actualizaciones"
    private val progresses=mutableMapOf<String,Progress>()
    private val formats=mutableMapOf<String,String>()
    private val rubrics=mutableMapOf<String,String>()
    override fun progress(stage: Stage)=progresses.getOrPut(stage.id) { Progress(date=LocalDate.of(2026,12,1)) }
    override fun save(stage: Stage,progress: Progress) { progresses[stage.id]=progress }
    override fun format(stage: Stage)=formats[stage.id] ?: stage.format
    override fun rubric(stage: Stage)=rubrics[stage.id] ?: stage.rubric.joinToString("\n")
    override fun setGuidelines(stage: Stage,format: String,rubric: String) { formats[stage.id]=format; rubrics[stage.id]=rubric }
    override fun faqs()=Catalog.faqs
}

class TutorViewModelTest {
    private val store=MemoryStore()
    private val vm=TutorViewModel(store) { LocalDate.of(2026,12,2) }
    private val stage=vm.stages.first()
    @Test fun invalidProfileNeverPersistsAndPublishesFieldError() {
        vm.edit("name",FieldKind.NAME,"")
        assertFalse(vm.saveName())
        assertEquals("Estudiante",store.name)
        assertTrue(vm.ui.errors.containsKey("name"))
        vm.edit("name",FieldKind.NAME,"Ana Pérez")
        assertTrue(vm.saveName())
        assertEquals("Ana Pérez",store.name)
        assertFalse(vm.ui.errors.containsKey("name"))
    }
    @Test fun incompleteChecklistCannotBeSubmitted() {
        assertTrue(vm.transition(stage,DeliveryStatus.IN_PROGRESS))
        assertFalse(vm.transition(stage,DeliveryStatus.SUBMITTED))
        assertTrue(vm.ui.errors.containsKey("delivery"))
        stage.steps.indices.forEach { vm.check(stage,it,true) }
        assertTrue(vm.transition(stage,DeliveryStatus.SUBMITTED))
    }
    @Test fun submittedWorkCannotBeMutatedByStudent() {
        store.save(stage,store.progress(stage).copy(status=DeliveryStatus.SUBMITTED))
        vm.saveNotes(stage,"Cambiar después del envío")
        vm.check(stage,0,true)
        assertEquals("",store.progress(stage).notes)
        assertTrue(store.progress(stage).checked.isEmpty())
        assertFalse(vm.attach(stage,"content://documents/42"))
    }
    @Test fun correctionRequiresExplanationAndUpdatesProgress() {
        store.save(stage,store.progress(stage).copy(status=DeliveryStatus.SUBMITTED))
        vm.switchRole()
        assertFalse(vm.transition(stage,DeliveryStatus.IN_PROGRESS))
        assertTrue(vm.ui.errors.containsKey("feedback_${stage.id}"))
        vm.saveFeedback(stage,"Delimita la población y el período de estudio.")
        assertTrue(vm.transition(stage,DeliveryStatus.IN_PROGRESS))
        assertEquals(DeliveryStatus.IN_PROGRESS,store.progress(stage).status)
    }
    @Test fun invalidDraftSurvivesNavigationWithoutOverwritingValidData() {
        vm.saveNotes(stage,"Nota válida")
        vm.saveNotes(stage,"x".repeat(2001))
        vm.navigate(Pages.PROFILE); vm.navigate(Pages.DELIVERIES,stage.id)
        assertEquals(2001,vm.draft("notes_${stage.id}","").length)
        assertEquals("Nota válida",store.progress(stage).notes)
    }
    @Test fun stateCanBeRestoredAfterProcessRecreation() {
        vm.navigate(Pages.DELIVERIES,stage.id)
        vm.edit("name",FieldKind.NAME,"Nombre sin guardar")
        val recreated=TutorViewModel(store)
        recreated.restore(vm.ui)
        assertEquals(stage.id,recreated.ui.selected)
        assertEquals("Nombre sin guardar",recreated.draft("name",""))
    }
    @Test fun dateAndRubricRequireTeacherAndValidFields() {
        vm.edit("date_${stage.id}",FieldKind.DATE,"2026-12-20")
        assertFalse(vm.changeDate(stage))
        vm.switchRole()
        assertTrue(vm.changeDate(stage))
        assertEquals(LocalDate.of(2026,12,20),store.progress(stage).date)
        vm.edit("rubric_${stage.id}",FieldKind.RUBRIC,"")
        assertFalse(vm.saveGuidelines(stage))
    }
    @Test fun approvalReflectsInDashboardAndPersistence() {
        store.save(stage,store.progress(stage).copy(status=DeliveryStatus.SUBMITTED))
        vm.switchRole()
        assertTrue(vm.transition(stage,DeliveryStatus.APPROVED))
        assertEquals(1,vm.approved)
        assertEquals(1,TutorViewModel(store).approved)
    }
    @Test fun deniedNotificationPermissionDisablesPreference() {
        vm.setReminders(true)
        vm.permissionResult(false)
        assertFalse(store.reminders)
    }
    @Test fun backReturnsToListThenHome() {
        vm.navigate(Pages.DELIVERIES,stage.id)
        assertTrue(vm.back()); assertEquals(Pages.DELIVERIES,vm.ui.page); assertNull(vm.ui.selected)
        assertTrue(vm.back()); assertEquals(Pages.HOME,vm.ui.page)
        assertFalse(vm.back())
    }
    @Test fun subPagesReturnToTheirParentTab() {
        vm.navigate(Pages.REFERENCES)
        assertTrue(vm.back()); assertEquals(Pages.GUIDE,vm.ui.page)
        vm.navigate(Pages.CALENDAR)
        assertTrue(vm.back()); assertEquals(Pages.DELIVERIES,vm.ui.page)
    }
    @Test fun programDefinesVisibleStagesAndIgnoresUnknownIds() {
        assertTrue(vm.stages.all { it.program=="tt2_2025" })
        assertEquals(4,vm.stages.size)
        vm.setProgram("tt1_2026")
        assertEquals("tt1_2026",store.program)
        assertTrue(vm.stages.all { it.program=="tt1_2026" })
        vm.setProgram("tt3_inexistente")
        assertEquals("tt1_2026",store.program)
    }
    @Test fun searchInChapterOpensFaqFilteredByCategory() {
        val chapter=Catalog.chapters.first()
        vm.setQuery("muestra")
        vm.searchIn(chapter.category)
        assertEquals(Pages.FAQ,vm.ui.page)
        assertEquals(chapter.category,vm.ui.category)
        assertEquals("",vm.ui.query)
    }
    @Test fun finalChecklistPersistsOnlyValidItems() {
        vm.checkFinal(0,true); vm.checkFinal(11,true); vm.checkFinal(99,true)
        assertEquals(setOf(0,11),store.finalChecked)
        vm.checkFinal(0,false)
        assertEquals(setOf(11),store.finalChecked)
    }
    @Test fun evidencePhotoCanOnlyChangeWhileStageIsEditable() {
        assertTrue(vm.canChangePhoto(TutorViewModel.PROFILE_PHOTO))
        assertTrue(vm.canChangePhoto(stage.id))
        store.save(stage,store.progress(stage).copy(status=DeliveryStatus.SUBMITTED,photo="/ruta/foto.jpg"))
        assertFalse(vm.canChangePhoto(stage.id))
        assertEquals("",vm.removePhoto(stage.id))
        assertEquals("/ruta/foto.jpg",store.progress(stage).photo)
    }
    @Test fun removingProfilePhotoReturnsPreviousPathForDeletion() {
        store.photo="/ruta/perfil.jpg"
        assertEquals("/ruta/perfil.jpg",vm.removePhoto(TutorViewModel.PROFILE_PHOTO))
        assertEquals("",store.photo)
    }
}
