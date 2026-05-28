package com.ipn.visionlsm.ui.screens.settings

/**
 * Almacén de contenidos y textos legales para la aplicación VisionLSM.
 * Centraliza las secciones y cláusulas del Aviso de Privacidad y los Términos de Uso,
 * estructuradas mediante objetos de tipo [LegalSection] para su renderizado dinámico.
 * @author Dilan Cuevas
 */

/** Contenido estructurado de los Términos y Condiciones de Uso del prototipo académico. */
val termsSections = listOf(
    LegalSection(
        title = "Aceptación de los términos",
        body = "El uso, instalación o acceso a la aplicación VisionLSM implica que el usuario ha leído, comprendido y aceptado los presentes términos y condiciones de uso, así como las disposiciones descritas en el aviso de privacidad.\n\nEn caso de no estar de acuerdo con alguna condición, el usuario deberá abstenerse de instalar o utilizar la aplicación.\n\nEl usuario reconoce que VisionLSM corresponde a un prototipo académico y experimental, por lo que acepta sus limitaciones técnicas, operativas y funcionales."
    ),
    LegalSection(
        title = "Uso permitido",
        body = "La aplicación deberá utilizarse únicamente con fines lícitos, éticos, académicos, educativos, experimentales y de demostración tecnológica.\n\nSu uso deberá respetar en todo momento la privacidad, integridad y derechos de terceros."
    ),
    LegalSection(
        title = "Restricciones de uso",
        body = "Queda prohibido modificar, descompilar, alterar o vulnerar el funcionamiento interno de la aplicación sin autorización.\n\nTambién queda prohibido utilizar VisionLSM con fines ilícitos, discriminatorios, ofensivos, fraudulentos o que afecten a terceros.\n\nLa aplicación no debe utilizarse como sustituto de intérpretes profesionales ni como herramienta oficial de traducción o asistencia crítica."
    ),
    LegalSection(
        title = "Limitaciones del sistema",
        body = "VisionLSM puede presentar errores o variaciones durante el reconocimiento de señas, ya que utiliza modelos de inteligencia artificial y visión por computadora.\n\nLa precisión puede verse afectada por iluminación, fondo, distancia, orientación de la mano, oclusiones, movimientos rápidos, características físicas del usuario y limitaciones propias del modelo.\n\nLos resultados deben considerarse orientativos y experimentales."
    ),
    LegalSection(
        title = "Responsabilidad del usuario",
        body = "El usuario es responsable del uso que realice de la aplicación, de la instalación del archivo APK y de la configuración de permisos necesarios.\n\nLos desarrolladores no se hacen responsables por uso indebido, configuraciones incorrectas, incompatibilidades del dispositivo o interpretaciones erróneas generadas por el sistema."
    ),
    LegalSection(
        title = "Propiedad intelectual",
        body = "El código fuente, arquitectura, modelos de inteligencia artificial, documentación, diseño de interfaces y demás componentes de VisionLSM forman parte de un Trabajo Terminal del Instituto Politécnico Nacional.\n\nSu reproducción, distribución, modificación o uso comercial requiere autorización expresa de los autores."
    )
)

/** Contenido estructurado del Aviso de Privacidad y directrices de tratamiento local de datos. */
val privacySections = listOf(
    LegalSection(
        title = "Información recopilada",
        body = "VisionLSM puede acceder a la cámara del dispositivo móvil e información técnica básica relacionada con el funcionamiento del sistema operativo y capacidades generales del dispositivo.\n\nEl acceso a la cámara es indispensable para capturar temporalmente imágenes durante el reconocimiento de señas."
    ),
    LegalSection(
        title = "Datos procesados",
        body = "Durante el funcionamiento de la aplicación se procesan temporalmente imágenes capturadas por la cámara, puntos de referencia de la mano y resultados generados por el modelo de inteligencia artificial, como letras reconocidas y niveles de confianza."
    ),
    LegalSection(
        title = "Datos no recopilados",
        body = "VisionLSM no recopila información bancaria, contraseñas, ubicación GPS, contactos personales, mensajes privados, fotografías almacenadas permanentemente ni datos biométricos persistentes orientados a identificación personal."
    ),
    LegalSection(
        title = "Procesamiento local",
        body = "El procesamiento principal de imágenes y la ejecución del modelo de inteligencia artificial se realizan directamente en el dispositivo móvil.\n\nDurante el uso normal de la aplicación, las inferencias no requieren enviar imágenes, videos o datos personales a servidores externos."
    ),
    LegalSection(
        title = "Cumplimiento normativo",
        body = "El tratamiento de información considera principios de privacidad, confidencialidad y minimización de datos establecidos en la legislación mexicana aplicable, particularmente la Ley Federal de Protección de Datos Personales en Posesión de los Particulares."
    ),
    LegalSection(
        title = "Aceptación del aviso de privacidad",
        body = "El uso, instalación o acceso a VisionLSM implica que el usuario ha leído, comprendido y aceptado el presente aviso de privacidad.\n\nEn caso de no estar de acuerdo, deberá abstenerse de instalar o utilizar la aplicación."
    )
)