package cl.esucar.tutor

import cl.esucar.tutor.ui.navegacion.TutorScreenHost

/** Punto de entrada Android. Las pantallas y su estado viven en ui/. */
// Las referencias "guía §N" en los comentarios del proyecto apuntan a guia.md, en la raíz del repositorio.
// Kotlin: `class A : B()` significa "A hereda de B" y llama a su constructor sin argumentos.
// TutorScreenHost está marcada como `open`, porque en Kotlin las clases son finales por defecto (guía §3.7).
class MainActivity : TutorScreenHost()
