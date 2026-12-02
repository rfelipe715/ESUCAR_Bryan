package cl.esucar.tutor.data.local

import cl.esucar.tutor.domain.model.*
import java.time.LocalDate

/**
 * Contenido institucional transcrito del material entregado por la contraparte ESUCAR (carpeta material/):
 * programas 19.2, 20.3 y 20.4, Calendario Académico 2026 y Guía metodológica de preguntas frecuentes.
 * Las 120 preguntas de la guía están en assets/faq_esucar.json y las lee Repository.
 */
object Catalog {
    private fun d(month: Int, day: Int) = LocalDate.of(2026, month, day)

    private val sampieri = Referencia(tipo = TipoFuente.LIBRO, autores = "Sampieri, R. H.", anio = "2018",
        titulo = "Metodología de la investigación: las rutas cuantitativa, cualitativa y mixta", fuente = "McGraw Hill México")
    private val stake = Referencia(tipo = TipoFuente.LIBRO, autores = "Stake, R. E.", anio = "2020",
        titulo = "Investigación con estudio de casos", fuente = "Ediciones Morata")
    private val quintero = Referencia(tipo = TipoFuente.ARTICULO,
        autores = "Quintero, V. L.\nPalet, D.\nÁvila, J. E.\nOlivares, D.\nOlivares, S. L.", anio = "2017",
        titulo = "Desarrollo del pensamiento crítico mediante la aplicación del Aprendizaje Basado en Problemas",
        fuente = "Psicologia Escolar e Educacional", detalle = "21, 65-77", url = "https://www.redalyc.org/pdf/2823/282351997008.pdf")
    private val batthyany = Referencia(tipo = TipoFuente.LIBRO, autores = "Batthyány, K.\nCabrera, M.", anio = "2011",
        titulo = "Metodología de la investigación en Ciencias Sociales: apuntes para un curso inicial", fuente = "Udelar. CSE",
        url = "https://www.colibri.udelar.edu.uy/jspui/bitstream/20.500.12008/26551/1/Metodologia%20de%20la%20investigaci%c3%b3n%20en%20CCSS_Batthyany_Cabrera.pdf")
    private val flick = Referencia(tipo = TipoFuente.LIBRO, autores = "Flick, U.", anio = "2015",
        titulo = "El diseño de la investigación cualitativa", fuente = "Ediciones Morata")
    private val apa = Referencia(tipo = TipoFuente.LIBRO, autores = "American Psychological Association", anio = "2022",
        titulo = "Manual de Publicaciones de la APA", fuente = "Editorial El Manual Moderno")

    val programs = listOf(
        Program("tt1_2026", 1, "Trabajo de Título I", "ESU-19-02-IP-C-2026", "Promoción 2026-2027",
            "Segundo semestre · Presencial", "2 h semanales · 36 h semestrales · 18 semanas", "2.º semestre 2026",
            "Introduce la investigación aplicada en el ámbito policial: identificar y formular problemas vinculados a la prevención del delito, el orden público y la gestión de la seguridad pública; delimitar el fenómeno, formular objetivos y preguntas, y elaborar un marco conceptual inicial con fuentes institucionales usadas de manera responsable. Sienta las bases del anteproyecto de investigación aplicada.",
            listOf(
                ProgramUnit("Unidad 1 · Introducción a la investigación aplicada en contextos policiales", listOf(
                    "Investigación aplicada a la prevención y a la seguridad pública en el ámbito operativo y administrativo institucional.",
                    "Rol del carabinero como observador desde la investigación aplicada.",
                    "Características de la investigación en ciencias sociales adaptadas al ámbito policial.",
                    "Problemáticas frecuentes en las reparticiones y unidades policiales (ejemplos guiados).")),
                ProgramUnit("Unidad 2 · Formulación del problema y objetivos de investigación", listOf(
                    "Identificación del problema de investigación.",
                    "Delimitación del fenómeno (qué, quiénes, dónde, cuándo).",
                    "Criterios para plantear problemas de investigación viables en contextos policiales.",
                    "Formulación del objetivo general y objetivos específicos.",
                    "Preguntas de investigación aplicadas.",
                    "Justificación: relevancia operativa, administrativa institucional y social.")),
                ProgramUnit("Unidad 3 · Marco conceptual inicial", listOf(
                    "Fuentes de información: tipos y selección de información confiable.",
                    "Mapeo conceptual del problema (nubes, esquemas, matrices).",
                    "Normas básicas APA 7 para citas y referencias."))),
            listOf("Anteproyecto I · 25 %", "Anteproyecto II · 25 %", "Defensa del anteproyecto · 10 %", "Evaluación final: informe del anteproyecto · 40 %"),
            listOf(batthyany, flick, sampieri, quintero)),
        Program("tt1_2025", 1, "Trabajo de Título I", "ESU-20-03-IP-C-2025", "Promoción 2025-2026",
            "Tercer semestre · Disciplina núcleo", "4 h semanales · 72 h semestrales · 18 semanas", "1.er semestre 2026",
            "Curso teórico-práctico centrado en el estudio de casos como herramienta para analizar situaciones desde una perspectiva técnica. Los estudiantes aplican estos conocimientos iniciando el planteamiento del problema; las sesiones prácticas grupales refuerzan los contenidos teóricos.",
            listOf(
                ProgramUnit("Unidad 1 · Introducción al estudio de caso como metodología de investigación", listOf(
                    "Los 3 modelos de estudio de casos: centrado en el análisis, aplicación de principios y normas legales, y resolución de situaciones.",
                    "Tipos de casos: de valores, incidente, solución razonada, de imaginación, de búsqueda real y temático.",
                    "Cómo convertir una situación en un caso de estudio.",
                    "Las fases del estudio de caso.",
                    "El estudio de casos como herramienta de metaanálisis de procesos y reflexión crítica.")),
                ProgramUnit("Unidad 2 · Las fases del estudio de caso I", listOf(
                    "Planteamiento del problema: objetivos, delimitación, relación entre variables, preguntas o hipótesis.",
                    "Desarrollo de las preguntas de investigación.",
                    "Justificación: conveniencia, relevancia, implicancias prácticas, valor teórico y utilidad metodológica.",
                    "Análisis de viabilidad.",
                    "Proposiciones o hipótesis.",
                    "Unidad o unidades de análisis (caso o casos).",
                    "Contexto del caso o casos.")),
                ProgramUnit("Unidad 3 · Las fases del estudio de caso II", listOf(
                    "Fuentes de información e instrumentos de recolección de datos (estilo APA).",
                    "Lógica que vincula los datos con preguntas y proposiciones.",
                    "Análisis de toda la información.",
                    "Criterios para interpretar los datos y efectuar inferencias.",
                    "Reporte del caso (resultado)."))),
            listOf("Primera parcial · 30 %", "Segunda parcial · 30 %", "Evaluación final · 40 %"),
            listOf(sampieri, stake, quintero)),
        Program("tt2_2025", 2, "Trabajo de Título II", "ESU-20-04-IP-C-2025", "Promoción 2025-2026",
            "Cuarto semestre · Disciplina núcleo", "4 h semanales · 72 h semestrales · 18 semanas", "2.º semestre 2026",
            "Desarrolla habilidades investigativas aplicando la metodología de estudio de casos. Cada estudiante selecciona un tema relevante para su profesión y realiza una investigación completa, con dos estados de avance, un informe final y una defensa solemne.",
            listOf(
                ProgramUnit("Unidad 1 · Planteamiento del problema, justificación y marco teórico", listOf(
                    "Identificación del problema.",
                    "Planteamiento: objetivos, delimitación, relación entre variables, preguntas o hipótesis.",
                    "Desarrollo de las preguntas de investigación.",
                    "Justificación: conveniencia, relevancia, implicancias prácticas, valor teórico y utilidad metodológica.",
                    "Análisis de viabilidad.",
                    "Búsqueda y selección de la información para el marco teórico.")),
                ProgramUnit("Unidad 2 · Marco metodológico, resultados, análisis y conclusiones", listOf(
                    "Diseño, tipo y enfoque de la investigación.",
                    "Universo, población o muestra.",
                    "Técnicas, instrumentos y recolección de la información.",
                    "Rigor metodológico, ético y trabajo de campo.",
                    "Análisis de resultados y los objetivos o hipótesis.",
                    "Propuesta de alternativas de solución por medio de los resultados.")),
                ProgramUnit("Unidad 3 · Preparación de la defensa como ceremonia solemne", listOf(
                    "Preparación de la exposición (creación del material de apoyo).",
                    "Entrega final del informe."))),
            listOf("Primer estado de avance · 20 %", "Segundo estado de avance · 30 %", "Informe final y defensa · 50 %"),
            listOf(sampieri, stake, apa))
    )

    fun program(id: String) = programs.firstOrNull { it.id == id } ?: programs.first()

    private const val TOPIC_FORMAT = "Propuesta de tema para Trabajo de Título II entregada a la Jefatura de Estudio. Usa el formato que indique la Jefatura."
    private val topicSteps = listOf(
        "Define un tema concreto: fenómeno, población, lugar y período.",
        "Comprueba que el problema es investigable con datos a tu alcance.",
        "Verifica la viabilidad: acceso a la población, permisos y tiempo del calendario académico.",
        "Redacta una pregunta de investigación preliminar.",
        "Revisa la propuesta con tu profesor guía antes de entregarla.")
    private val topicRubric = listOf("Tema delimitado e investigable", "Viabilidad y pertinencia institucional", "Coherencia entre tema y pregunta")

    /** Lista fija de todos los hitos. El índice se usa como código de alarma: agrega hitos al final. */
    val stages = listOf(
        // TT I · ESU-19-02 · Promoción 2026-2027 · 2.º semestre 2026 (inicio de clases: 27 de julio).
        Stage("t1b_ante1", "tt1_2026", 1, "Anteproyecto I",
            "Identifica y delimita un problema de investigación aplicada en el ámbito policial.",
            "Documento de anteproyecto: contexto, identificación del problema y delimitación del fenómeno (qué, quiénes, dónde, cuándo).",
            listOf("Describe una problemática real de tu repartición o unidad, sin datos personales ni operativos sensibles.",
                "Distingue el tema (área amplia) del problema (situación concreta).",
                "Delimita el fenómeno: qué, quiénes, dónde y cuándo.",
                "Respalda que el problema existe con cifras, normativa o estudios citados.",
                "Comprueba que el problema es viable de investigar en contexto policial."),
            listOf("Problema identificado y delimitado", "Evidencia citada de la existencia del problema", "Viabilidad en contexto policial"),
            32, "25 %", d(8, 28), units = listOf("Unidad 1", "Unidad 2"), chapters = listOf("cap1")),
        Stage("t1b_ante2", "tt1_2026", 1, "Anteproyecto II",
            "Formula objetivos, preguntas y justificación, y construye un marco conceptual inicial con APA 7.",
            "Anteproyecto ampliado: pregunta, objetivo general, objetivos específicos, justificación y marco conceptual inicial con citas y referencias APA 7.",
            listOf("Formula la pregunta con qué, quiénes, dónde y cuándo.",
                "Redacta un objetivo general con verbo en infinitivo, objeto, unidad de análisis, espacio y tiempo.",
                "Define entre 3 y 5 objetivos específicos que sumados logran el general.",
                "Justifica la relevancia operativa, administrativa institucional y social.",
                "Elabora un mapa conceptual del problema con fuentes confiables.",
                "Cita y referencia todas las fuentes con APA 7."),
            listOf("Coherencia entre pregunta y objetivos", "Justificación con relevancia institucional y social", "Marco conceptual con fuentes confiables y APA 7"),
            67, "25 %", d(10, 2), units = listOf("Unidad 2", "Unidad 3"), chapters = listOf("cap1", "cap2")),
        Stage("t1b_defensa", "tt1_2026", 1, "Defensa del anteproyecto",
            "Presenta y defiende tu anteproyecto ante el docente.",
            "Exposición oral del anteproyecto. El Calendario Académico 2026 no publica la fecha: confírmala con tu docente.",
            listOf("Prepara una presentación con problema, pregunta, objetivos y justificación.",
                "Explica por qué elegiste el problema y su aporte.",
                "Ensaya al menos 4 veces para ajustar tiempos y contenidos.",
                "Prepara respuestas sobre la viabilidad y las fuentes que usaste."),
            listOf("Dominio del problema y los objetivos", "Claridad de la exposición", "Respuestas fundamentadas"),
            102, "10 %", units = listOf("Unidad 2", "Unidad 3"), chapters = listOf("cap1", "trans")),
        Stage("t1b_informe", "tt1_2026", 1, "Informe del anteproyecto",
            "Integra el anteproyecto corregido en un informe final.",
            "Informe del anteproyecto con las correcciones del docente, citas y referencias APA 7. Fecha: Informe Final Trabajo de Título I y II.",
            listOf("Incorpora las correcciones de Anteproyecto I, II y de la defensa.",
                "Verifica que pregunta, objetivo general y título dicen lo mismo.",
                "Revisa que cada cita esté en las referencias y viceversa (APA 7).",
                "Pasa el documento por el software antiplagio (Turnitin) y una revisión de ortografía.",
                "Cumple el formato de la pauta: márgenes, fuente, interlineado, portada e índices."),
            listOf("Integración de correcciones", "Coherencia del anteproyecto", "Citas, referencias y formato"),
            102, "40 %", d(11, 6), units = listOf("Unidades 1 a 3"), chapters = listOf("cap1", "cap2", "trans")),
        Stage("t1b_tema", "tt1_2026", 1, "Entrega del tema para Trabajo de Título II",
            "Presenta a la Jefatura de Estudio el tema que investigarás en Trabajo de Título II. El resultado de la validación se informa el 18 de diciembre.",
            TOPIC_FORMAT, topicSteps, topicRubric, 133, officialDate = d(12, 7), officialEnd = d(12, 11), chapters = listOf("cap1")),

        // TT I · ESU-20-03 · Promoción 2025-2026 · 1.er semestre 2026 (inicio de clases: 4 de marzo).
        Stage("t1a_parcial1", "tt1_2025", 1, "Primera parcial · Estado de avance",
            "Selecciona tu caso y comienza el planteamiento del problema aplicando el estudio de caso.",
            "Estado de avance: modelo y tipo de caso, situación convertida en caso de estudio y planteamiento inicial del problema.",
            listOf("Elige el modelo de estudio de caso: análisis, aplicación de normas o resolución de situaciones.",
                "Identifica el tipo de caso que trabajarás.",
                "Convierte una situación real en un caso de estudio.",
                "Describe el contexto del caso con evidencia citada.",
                "Redacta un primer planteamiento del problema."),
            listOf("Pertinencia del caso elegido", "Claridad del contexto", "Planteamiento inicial coherente"),
            51, "30 %", d(4, 24), units = listOf("Unidad 1", "Unidad 2"), chapters = listOf("cap1")),
        Stage("t1a_parcial2", "tt1_2025", 1, "Segunda parcial · Estado de avance",
            "Completa las fases iniciales del estudio de caso: objetivos, preguntas, justificación y unidad de análisis.",
            "Estado de avance: objetivos, preguntas, justificación, viabilidad, proposiciones o hipótesis, unidad de análisis y contexto del caso.",
            listOf("Formula objetivos y preguntas de investigación coherentes.",
                "Justifica con conveniencia, relevancia, implicancias prácticas, valor teórico y utilidad metodológica.",
                "Analiza la viabilidad del estudio.",
                "Plantea proposiciones o hipótesis si el enfoque lo requiere.",
                "Define la unidad o unidades de análisis y el contexto del caso."),
            listOf("Coherencia entre objetivos y preguntas", "Justificación y viabilidad", "Unidad de análisis bien definida"),
            86, "30 %", d(5, 29), units = listOf("Unidad 2"), chapters = listOf("cap1")),
        Stage("t1a_final", "tt1_2025", 1, "Evaluación final · Informe",
            "Reporta el caso: fuentes, instrumentos, análisis e interpretación de la información.",
            "Informe final del estudio de caso con fuentes en estilo APA. Fecha: Informe Final Trabajo de Título I y II.",
            listOf("Identifica fuentes de información e instrumentos de recolección (APA).",
                "Explica la lógica que vincula los datos con preguntas y proposiciones.",
                "Analiza toda la información reunida.",
                "Declara los criterios para interpretar los datos y efectuar inferencias.",
                "Redacta el reporte del caso (resultado)."),
            listOf("Calidad de fuentes e instrumentos", "Análisis vinculado a las preguntas", "Reporte claro del caso"),
            107, "40 %", d(6, 19), units = listOf("Unidad 3"), chapters = listOf("cap2", "cap3", "cap4")),
        Stage("t1a_tema", "tt1_2025", 1, "Entrega del tema para Trabajo de Título II",
            "Presenta a la Jefatura de Estudio el tema que investigarás en Trabajo de Título II. El resultado de la validación se informa el 11 de julio.",
            TOPIC_FORMAT, topicSteps, topicRubric, 124, officialDate = d(7, 6), officialEnd = d(7, 8), chapters = listOf("cap1")),

        // TT II · ESU-20-04 · Promoción 2025-2026 · 2.º semestre 2026 (inicio de clases: 27 de julio).
        Stage("t2_avance1", "tt2_2025", 2, "Primer estado de avance",
            "Capítulo I completo y búsqueda de información para el marco teórico.",
            "Estado de avance: planteamiento del problema (antecedentes, pregunta, objetivos, justificación, viabilidad, delimitación) y fuentes seleccionadas para el marco teórico.",
            listOf("Antecedentes con cifras, estudios o normativa recientes (5 a 10 años).",
                "Pregunta con qué, quiénes, dónde y cuándo.",
                "Objetivo general y 3 a 5 objetivos específicos con verbos acordes al alcance.",
                "Justificación con los cinco criterios y análisis de viabilidad.",
                "Delimitación espacial, temporal, poblacional y temática.",
                "Matriz de consistencia del capítulo.",
                "Fuentes seleccionadas para el marco teórico en una matriz bibliográfica."),
            listOf("Problema y pregunta delimitados", "Objetivos coherentes con el alcance", "Justificación, viabilidad y fuentes pertinentes"),
            32, "20 %", d(8, 28), units = listOf("Unidad 1"), chapters = listOf("cap1", "cap2")),
        Stage("t2_avance2", "tt2_2025", 2, "Segundo estado de avance",
            "Marco teórico y diseño metodológico listos para el trabajo de campo.",
            "Estado de avance: marco teórico organizado por variables o categorías y diseño metodológico (enfoque, diseño, muestra, técnicas, instrumentos, ética).",
            listOf("Marco teórico organizado por variables o categorías, no por autores.",
                "Conceptos clave con definición propia basada en autores.",
                "Enfoque, alcance y diseño justificados.",
                "Población, muestra y criterios de inclusión y exclusión.",
                "Técnicas e instrumentos validados (juicio de expertos o piloto).",
                "Resguardos éticos: consentimiento informado y confidencialidad."),
            listOf("Sustento teórico de variables o categorías", "Coherencia del diseño con los objetivos", "Rigor metodológico y ético"),
            67, "30 %", d(10, 2), units = listOf("Unidad 1", "Unidad 2"), chapters = listOf("cap2", "cap3")),
        Stage("t2_informe", "tt2_2025", 2, "Informe final",
            "Integra resultados, análisis, conclusiones y propuesta de solución.",
            "Informe final completo: capítulos I a V, resumen, introducción, referencias APA 7 y anexos. Evaluado junto a la defensa (50 %).",
            listOf("Resultados ordenados por objetivo específico.",
                "Discusión que compara hallazgos con el marco teórico.",
                "Conclusiones por objetivo que responden la pregunta, sin datos nuevos.",
                "Propuesta de alternativas de solución basada en los resultados.",
                "Resumen de 150 a 300 palabras con 3 a 5 palabras clave.",
                "Revisión con Turnitin, APA 7 y la lista de verificación final."),
            listOf("Análisis vinculado a los objetivos", "Conclusiones y propuesta sustentadas", "Formato, citas y referencias"),
            102, "50 % con la defensa", d(11, 6), units = listOf("Unidad 2", "Unidad 3"), chapters = listOf("cap4", "cap5", "trans")),
        Stage("t2_defensa", "tt2_2025", 2, "Defensa solemne",
            "Expón tu investigación ante la comisión en ceremonia solemne.",
            "Presentación de 20 a 25 minutos centrada en problema, objetivos, metodología, resultados clave y conclusiones. Repetición: 22 al 26 de noviembre.",
            listOf("Crea el material de apoyo de la exposición.",
                "Estructura: problema, objetivos, metodología, resultados y conclusiones.",
                "Ensaya al menos 4 veces para ajustar tiempos y oratoria.",
                "Prepara respuestas a las preguntas típicas de la comisión por capítulo.",
                "Lleva la matriz de consistencia como apoyo."),
            listOf("Dominio de la investigación", "Claridad y manejo del tiempo", "Respuestas a la comisión"),
            112, "50 % con el informe", d(11, 16), d(11, 20), units = listOf("Unidad 3"), chapters = listOf("trans"))
    )

    val chapters = listOf(
        Chapter("cap1", "I", "Planteamiento del problema", "Cap. I · Planteamiento del problema",
            "Responde qué se investiga, por qué importa y hasta dónde llega el estudio. Todo lo demás de la tesis se desprende de aquí."),
        Chapter("cap2", "II", "Marco teórico", "Cap. II · Marco teórico",
            "Sustenta el estudio con conceptos, teorías e investigaciones previas, y define con precisión las variables o categorías que luego se medirán o analizarán."),
        Chapter("cap3", "III", "Diseño metodológico", "Cap. III · Diseño metodológico",
            "Explica cómo se obtuvo la respuesta: enfoque, diseño, participantes, técnicas, procedimientos, análisis y resguardos éticos. Debe permitir replicar el estudio."),
        Chapter("cap4", "IV", "Análisis de resultados", "Cap. IV · Análisis de resultados",
            "Presenta lo que se encontró, ordenado por objetivo específico, y lo interpreta a la luz del marco teórico."),
        Chapter("cap5", "V", "Conclusiones", "Cap. V · Conclusiones",
            "Responde la pregunta de investigación y da cuenta del cumplimiento de cada objetivo, sin agregar datos nuevos."),
        Chapter("trans", "+", "Preguntas transversales", "Transversales",
            "Cruzan todos los capítulos: orden de escritura, resumen, matriz de consistencia, trabajo con el profesor guía y defensa.")
    )

    fun chapter(id: String) = chapters.firstOrNull { it.id == id }

    /** Guía metodológica · «Lista de verificación antes de entregar». */
    val finalChecklist = listOf(
        "La pregunta de investigación, el objetivo general y el título dicen lo mismo.",
        "Cada objetivo específico tiene su apartado en el análisis y su conclusión.",
        "Los verbos de los objetivos coinciden con el alcance y el diseño declarados.",
        "Cada variable o categoría está definida en el marco teórico y operacionalizada en la metodología.",
        "El instrumento está validado y su confiabilidad o rigor están informados.",
        "Los resguardos éticos están descritos y los consentimientos están en anexos.",
        "Las tablas y figuras están numeradas, tituladas y comentadas en el texto.",
        "La discusión compara los hallazgos con los antecedentes del marco teórico.",
        "Las conclusiones no presentan datos nuevos y declaran limitaciones.",
        "Todas las citas del texto están en las referencias y viceversa, en la misma norma.",
        "El documento pasó por el software antiplagio y una revisión de ortografía.",
        "El formato (márgenes, fuente, interlineado, portada, índices) cumple la pauta de la carrera."
    )

    /** Calendario de Actividades Académicas 2026 · ESUCAR. (*) Las fechas pueden ser modificadas. */
    val calendar = listOf(
        AcademicEvent("Ingreso de alumnos promoción", d(1, 5)),
        AcademicEvent("Diagnóstico, nivelación y acompañamiento · Bienio 2025-2026", d(1, 5), d(1, 30)),
        AcademicEvent("Bienvenida a docentes", d(3, 2)),
        AcademicEvent("Capacitación docente Trabajo de Título (metodólogos y tutores)", d(3, 3), thesis = true),
        AcademicEvent("Inicio del semestre académico y clases en aula", d(3, 4)),
        AcademicEvent("Evaluación diagnóstica", d(3, 9), d(3, 13)),
        AcademicEvent("Evaluaciones parciales", d(4, 6), d(4, 17)),
        AcademicEvent("Estado de avance Trabajo de Título I y II", d(4, 24), thesis = true),
        AcademicEvent("Evaluaciones parciales", d(5, 18), d(5, 29)),
        AcademicEvent("Estado de avance Trabajo de Título I y II", d(5, 29), thesis = true),
        AcademicEvent("Informe final Trabajo de Título I y II", d(6, 19), thesis = true),
        AcademicEvent("Receso académico", d(6, 22), d(7, 3)),
        AcademicEvent("Exámenes semestrales", d(7, 6), d(7, 17)),
        AcademicEvent("Entrega de temas Trabajo de Título II a Jefatura de Estudio", d(7, 6), d(7, 8), thesis = true),
        AcademicEvent("Resultado de validación del tema a investigar", d(7, 11), thesis = true),
        AcademicEvent("Exámenes de repetición", d(7, 20), d(7, 23)),
        AcademicEvent("Término del primer semestre académico", d(7, 23)),
        AcademicEvent("Capacitación docente Trabajo de Título (metodólogos y tutores)", d(7, 24), thesis = true),
        AcademicEvent("Inicio de clases en aula · segundo semestre", d(7, 27)),
        AcademicEvent("Evaluaciones parciales", d(8, 10), d(8, 21)),
        AcademicEvent("Estado de avance Trabajo de Título I y II", d(8, 28), thesis = true),
        AcademicEvent("Receso académico (contingencia, fiestas)", d(9, 9), d(9, 24)),
        AcademicEvent("Estado de avance Trabajo de Título I y II", d(10, 2), thesis = true),
        AcademicEvent("Evaluaciones parciales", d(10, 19), d(10, 30)),
        AcademicEvent("Informe final Trabajo de Título I y II", d(11, 6), thesis = true),
        AcademicEvent("Defensas solemnes Trabajo de Título II", d(11, 16), d(11, 20), thesis = true),
        AcademicEvent("Repetición de defensas solemnes", d(11, 22), d(11, 26), thesis = true),
        AcademicEvent("Término de clases en aula", d(11, 27)),
        AcademicEvent("Exámenes semestrales", d(12, 7), d(12, 11)),
        AcademicEvent("Entrega de temas Trabajo de Título II a Jefatura de Estudio", d(12, 7), d(12, 11), thesis = true),
        AcademicEvent("Exámenes de repetición", d(12, 14), d(12, 17)),
        AcademicEvent("Término del semestre y cierre académico", d(12, 17)),
        AcademicEvent("Resultado de validación del tema a investigar", d(12, 18), thesis = true)
    )

    /** Preguntas sobre el uso de la app; las metodológicas vienen de la Guía (assets/faq_esucar.json). */
    const val APP_CATEGORY = "Uso de la app"
    val faqs = listOf(
        Faq("¿Qué significa «Enviado»?", APP_CATEGORY, "Que registraste tu avance para revisión en este dispositivo. La app no envía archivos al profesor por internet: entrega tu documento por el canal oficial de la asignatura.", "Entregas"),
        Faq("¿De dónde salen las fechas de mis entregas?", APP_CATEGORY, "Del Calendario Académico 2026 de ESUCAR (estados de avance, informe final, defensas y entrega de temas). Si la fecha oficial ya pasó cuando creaste tu cuenta, la app la proyecta desde ese día con el mismo espaciado. Las fechas pueden ser modificadas: tu profesor guía puede ajustarlas.", "Entregas"),
        Faq("¿Puedo usar la app sin internet?", APP_CATEGORY, "Sí. Programas, guía, preguntas, calendario, avances, referencias y fotos se guardan en el dispositivo. Internet solo se usa para la actualización opcional de preguntas desde una fuente HTTPS.", "Funcionamiento"),
        Faq("¿Cómo genero una referencia APA 7?", APP_CATEGORY, "En Guía → Mis referencias APA 7, elige el tipo de fuente y completa los campos. La app arma la referencia y la cita en el texto; puedes copiarlas. Revisa siempre el resultado con el manual APA.", "Citación"),
        Faq("¿Qué pasa si un hito se atrasa?", APP_CATEGORY, "La app lo marca como vencido en Inicio y Entregas. Revisa qué falta en tu lista de avance y acuerda un plan con tu profesor guía; solo el perfil docente puede modificar fechas y aprobar hitos.", "Entregas")
    )
}
