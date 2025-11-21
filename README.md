# Ontología para Gestión Colaborativa de Proyectos de Software

# Introducción

Esta práctica consiste en la implementación de protocolos JADE para la comunicación de los distintos agentes mediante una ontología. El objetivo es conseguir que los distintos agentes funcionen independientemente pudiendo intercambiar información para completar los distintos objetivos, desde crear proyectos hasta finalizarlos.

## Información sobre el funcionamiento de la práctica:

El funcionamiento de la práctica es el esperado en el diagrama de *GitLab*, sin embargo aquí van algunas consideraciones:
1. Los proyectos se proponen cada 25 segundos.
2. La asignación de las tareas una vez propuesto el proyecto es cada 8 segundos.
3. La consulta de estados es cada 5 segundos.
4. La coalición se propone cada 3 proyectos, es decir, de cada 3, dos proyectos son normales y el tercero compone la coalición.

Estas consideraciones las hemos tomado teniendo en cuenta la eficiencia de la interfaz, ya que si proponemos muchos proyectos a la vez, obviando que no tiene sentido que los agentes trabajen en tantos proyectos simultáneamente, pierde eficiencia al no poder hacer desaparecer los datos de los proyectos completados.

### Consideraciones:
    La interfaz que maneja el agenteInterfaz no actualiza las consolas de los agentes (Decision, Recursos y Coordinador), cuando hemos probado a ejecutarlo en suleiman y en local con el fichero jar, a pesar de esto el funcionamiento de la practica no se ve afectado, y se pueden ver los mensajes por la terminal en la que se ejecuta el comando.
    Probando la ejecucion del proyecto en intellij si se puede ver el correcto funcionamiento de la interfaz.   

## Información sobre Agentes

Entre los métodos importantes no se incluirán todos aquellos que incluyen o borran en las estructuras de datos junto a los *Getters* y *Setters* de los distintos atributos.

### Agente Monitor: 

Este agente es el agente principal que se encarga de lanzar todos los agentes restantes, en el caso de la práctica será:

	- Agente Coordinador 
	- Agente Decisión
	- Agente Recursos
	- Agente Interfaz
	- Agente Tarea 1, 2, 3

#### Métodos importantes:

- `tareaCrearAgentes():`Es un comportamiento privado que se encarga de definir a los agentes y lanzarlos en la plataforma.

<br>

### Agente Coordinador:

Este agente es el eje central de la práctica, ya que no es el que inicia la comunicación pero sí que es el que le da sentido a la práctica. Permite asignar tareas y comunicarse con distintos agentes tarea, además de proponer la coalición con el objetivo de terminar antes un proyecto.

#### Atributos Importantes:

- `propuestasProyecto:` `Map<String, ProponerProyecto>` que almacena las propuestas activas de proyecto, indexadas por su identificador.
- `propuestasCompletadas:` `List<ProponerProyecto>` con las propuestas que ya han sido gestionadas y completadas.
- `agentesTarea:` `List<AID>` con los identificadores de los agentes encargados de ejecutar tareas.
- `agenteDecision:` `AID` del agente responsable de tomar decisiones globales en el sistema.
- `tareasCompletadas:` `Map<String, List<InfoEstadoTarea>>` que asocia cada tarea completada con una lista de estados registrados durante su ejecución.
- `tareasActivas:` `Map<AID, AsignarTarea>` que vincula cada agente con la tarea que tiene actualmente asignada.
- `tareasEnvio:` `Map<String, AsignarTarea>` con las tareas enviadas pero aún no confirmadas, indexadas por su identificador.
- `tareasRestantes:` `Queue<AsignarTarea>` que contiene las tareas pendientes que aún no han sido asignadas ni procesadas.
- `estadoTareaMap:` `Map<String, InfoEstadoTarea>` que mantiene el último estado conocido de cada tarea, indexado por su identificador.


#### Métodos importantes:

- `public AID buscaAgentePorNombreServicio(String nombreServicio):` Este método permite encontrar agentes para poder comunicarse con ellos.
- `public void crearAsignaTarea(ProponerProyecto pp):` Este método permite crear las diferentes tareas dado una propuesta de proyecto previamente aceptada, estas tareas serán utilizadas para ser asignadas a los agentes *Tarea*
- `public void comprobarProyecto(InfoEstadoTarea it, ACLMessage inform):` Este método permite saber cuál es el progreso real de la tarea que está siendo realizada por el agente *Tarea*.

<br>

### Agente Decisión:

#### Atributos importantes:

- `agentes:` `Map<AID, Vocabulario.NombreServicio>` que relaciona cada agente con el tipo de servicio que ofrece dentro del sistema.
- `propuestasActivas:` `Map<String, ProponerProyecto>` que contiene las propuestas de proyecto que están actualmente en evaluación o negociación.
- `propuestasProceso:` `Map<String, ProponerProyecto>` con las propuestas que ya han sido aceptadas y se encuentran en fase de ejecución.
- `propuestasRechazadas:` `Queue<ProponerProyecto>` que guarda las propuestas que han sido rechazadas por el agente decisor o por falta de recursos.
- `recursosActivos:` `Map<String, AsignarRecursos>` que almacena la asignación actual de recursos para cada proyecto en curso.
- `recursosRechazados:` `Queue<AsignarRecursos>` con los intentos de asignación de recursos que han sido descartados.
- `intentosProyecto:` `Map<String, Integer>` que lleva un conteo del número de intentos realizados para aceptar o validar una propuesta de proyecto.
- `intentosRecursos:` `Map<String, Integer>` que contabiliza los intentos de asignación de recursos fallidos para cada tarea o proyecto.

#### Métodos importantes:

- `public void iniciaAsignacion(String idProyecto):` Este método permite al agente Decisión comenzar la asignación de los recursos asociados a este proyecto en concreto.

<br>


### Agente Interfaz:
 
#### Atributos importantes:

En este agente se tienen diversas estructuras de datos para mantener y poder mostrar la información de todos los proyectos.

- `proyectosActivos:` `Map<String, ProponerProyecto>` que contiene los proyectos actualmente en ejecución o pendientes de finalización.
- `estadosAgentes:` `Map<String, String>` que registra el estado actual de cada agente identificado por su nombre o AID.
- `tiposAgentesConocidos:` `Set<String>` que guarda los tipos de agentes identificados durante la ejecución del sistema.
- `lineasDesarrolloProyectos:` `Map<String, Set<Vocabulario.LineasDesarrollo>>` que asigna a cada proyecto las líneas de desarrollo que requiere o utiliza.
- `progresoLineasDesarrollo:` `Map<String, Map<Vocabulario.LineasDesarrollo, Double>>` que almacena el progreso numérico (porcentaje) de cada línea de desarrollo dentro de cada proyecto.
- `recursosLineasDesarrollo:` `Map<String, Map<Vocabulario.LineasDesarrollo, List<RecursoEntregado>>>` que contiene los recursos entregados por línea de desarrollo para cada proyecto.
- `recursosEstimadosProyectos:` `Map<String, List<RecursoProyecto>>` con los recursos inicialmente estimados para cada proyecto, usados como referencia para validación o planificación.
- `tareaALineaEspecifica:` `Map<String, Vocabulario.LineasDesarrollo>` que asigna cada tarea a una única línea de desarrollo específica.
- `tareaADesarrollador:` `Map<String, String>` que vincula cada tarea con el desarrollador asignado para ejecutarla.
- `tareaALineasDisponibles:` `Map<String, Set<Vocabulario.LineasDesarrollo>>` que indica qué líneas de desarrollo puede utilizar cada tarea.
- `desarrolladorATareaActual:` `Map<String, String>` que registra la tarea que está realizando actualmente cada desarrollador.
- `desarrolladoresPorLineaProyecto:` `Map<String, Map<Vocabulario.LineasDesarrollo, String>>` que asocia cada proyecto con un mapeo interno de líneas de desarrollo y los desarrolladores asignados a cada una de ellas.

#### Métodos importantes:

- `public void procesarProponerProyecto(ProponerProyecto pp):` Este método procesa en la interfaz todos los proyectos que le llegan.
- `public void procesarAsignarTarea(AsignarTarea at):` Este método procesa en la interfaz todos los *AsignarTarea* que le llegan por parte del agente *Coordinador*.
- `public void procesarAsignarRecursos(AsignarRecursos ar):` Este método procesa en la interfaz todos los *AsignarRecursos* que se asignan al agente *Recursos*.
- `public void procesarSolicitarRecursos(SolicitarRecursos sr):` Este método procesa en la interfaz todas las solicitudes de recursos que realizan todos los agentes tarea.
- `public void procesarTareaIndividualEstadoTareaInfo tareaInfo, String idProyecto,  
                                     Map<Vocabulario.LineasDesarrollo, Double> progresoLineas,  
                                     Set<Vocabulario.LineasDesarrollo> lineasProyecto):` Este método procesa en la interfaz toda la información de algunas tareas individuales de los agentes Tarea.

<br>

### Agente Recursos:

#### Atributos importantes:

- `recursosProyecto:` `Map<String, List<Recurso>>` que guarda los recursos asignados a cada tarea, agrupados por el identificador del proyecto.
- `rechazosAsignacionRecursos:` `Map<String, RechazoAsignacionRecursos>` que almacena los rechazos de asignación de recursos para tareas concretas, permitiendo su trazabilidad y posterior reintento o análisis.


#### Métodos importantes:

- `public boolean comprueba(AsignarRecurso asignarRecurso):` Este método comprueba si el agente *Recursos* es capaz, o está lo suficientemente libre como para tomar estos recursos, y comprobar que no haya fallos en su contenido.
- `public ErrorAsignacion asignaRecurso(AsignarRecursos asignarRecurso): ` Método que lista todos los *AsignaciónRecurso* de un *AsignarRecurso* y los convierte en Recursos para que el agente *Recursos* los guarde como tal.
- `public RechazoAsignacionRecursos puedeCoalicion(ProponerCoalicion coalicion): ` Este método permite comprobar que el agente *Recursos* posee al proyecto encargado de la coalición para saber si tiene los recursos suficientes o no para gestionarlo. En caso de no tenerlos, se devolverá un error correspondiente.

<br>


### Agente Tarea

#### Atributos Importantes:

- `idSolicitud:` `String` que representa el identificador único de la solicitud actual o en curso, útil para trazar conversaciones.
- `tareasAgentes:` `List<AsignarTarea>` que contiene las tareas asignadas a los agentes durante la ejecución del sistema.
- `tareasPendientes:` `List<AsignarTarea>` que guarda las tareas aún no asignadas o en espera de ser procesadas.
- `tareasActivas:` `Map<String, EstadoTareaInfo>` que mapea tareas en ejecución con su estado actual.
- `tareasCompletadas:` `Map<String, EstadoTareaInfo>` que registra el estado final de las tareas ya completadas.
- `habilidadesAgente:` `List<Vocabulario.LineasDesarrollo>` que indica las líneas de desarrollo (habilidades) que posee el agente.
- `experienciaAgente:` `Vocabulario.ExperienciaEquipo` que describe el nivel de experiencia general del agente dentro del sistema.
- `agenteCoordinador:` `AID` del agente encargado de coordinar las decisiones o distribución general de tareas.
- `agenteRecursos:` `AID` del agente responsable de gestionar los recursos asociados a las tareas.
- `recursosAsignados:` `Map<String, RecursoAsignado>` que vincula tareas o proyectos con los recursos que les han sido efectivamente asignados.
- `infoActual:` `Map<String, InfoEstadoTarea>` que mantiene la última información actualizada sobre el estado de ejecución de cada tarea.

#### Métodos importantes:

- `public RechazoTarea escapaz(AsignarTarea asignar):` Este método comprueba si el agente *Tarea* es capaz en ese momento de recibir una tarea, y además comprobar su veracidad. En caso contrario devolverá el error correspondiente.
- `public RechazoCoalición puedeCoalicion(ProponerCoalicion tarea):` Este método comprueba si el agente *Tarea* es capaz en ese momento de aceptar una coalición, comprobando así que es válida. En caso contrario devolverá el error correspondiente.
 

## Clases a tener en cuenta:

Vamos a obviar las clases que provienen del punto de partida de la práctica.
El paquete es: **es.ujaen.ssmmaa.onto.elementos.Tareas** en este paquete se encuentran todos los subdirectorios con las clases principales de comunicación junto a la interfaz utilizada para la practica.

### Protocolo FIPA-Propose: Propuesta de Proyectos:

**Agente Decisión ----> Agente Coordinador**

#### Propuesta_Proyectos:
-  `EnvioPropuestaProyectos(Agent a, long period):` Esta clase extiende de **TicketBehaviour** que lanza la propuesta de proyectos, pudiendo encapsular la generación de mensajes para ello. Implementa una lógica de proyectos pendientes y activos, para saber cuáles están en funcionamiento, y en caso de que haya pendientes, que se puedan volver a proponer.

- `PropuestaProyectos(Agent a, ACLMessage msg, ProponerProyecto pp):` Esta clase extiende de **ProposeInitiator** que propone a los agentes en cuestión el proyecto *ProponerProyecto*. Esta clase maneja las peticiones tanto aceptadas como rechazadas del agente *Decisión*.

- `R_PropuestaProyectos(Agent a, MessageTemplate mt):` Esta clase extiende de **ProposeResponder** que recibe la propuesta de proyecto. Intentará dar una respuesta ante poder o no manejar el proyecto propuesto. De ser aceptado, comenzará la preparación de las tareas del proyecto para ser manejadas más adelante. Cada **4** proyectos propuestos, se lanzará el comportamiento correspondiente, para iniciar la coalición entre varios agentes.
<br>

### Protocolo FIPA-Request: Asignación de Recursos

Tanto en este protocolo como en el siguiente no está la clase que recibe las peticiones tanto para asignar unos recursos como para solicitarlos, en su lugar, decidimos que era mejor opción hacer una clase global ya que la plantilla del agente era la misma y podían perderse o malinterpretarse los mensajes de algunos agentes. Esta clase está situada fuera de ambos directorios. Se explicará más adelante. 

**Agente Decisión ----> Agente Recursos**

#### Asignación Recursos:

- `EnvioAsignaciónRecursos(Agent a, AID agenteRecursos, String idProyecto):` Esta clase extiende de **OneShotBehaviour**, que comienza la petición de la asignación de recursos al agente Recursos. Cuenta con creación y manejo de recursos rechazados para volver a ser pedidos en el futuro.

- `AsignaciónRecursos(Agent a, ACLMessage msg, AsignarRecursos asignarRecurso):` Esta clase extiende de **AchieveREInitiator**, que maneja el envío de las peticiones al agente *Recursos* y el resultado de las diferentes respuestas de los agentes.

<br>

### Protocolo FIPA-Request: Solicitud de Recursos

**Agente Tarea ----> Agente Recursos**

#### Solicitud Recursos:

- `EnvioSolicitudRecursos(Agent a, AsignarTarea asignarTarea, ProponerCoalicion proponerCoalicion):` Esta clase extiende de  **OneShotBehaviour** que permite comenzar la petición de la solicitud de los recursos al agente *Recursos*, sin embargo, se utilizará la misma clase para la petición de los recursos en coalición o de manera normal, utilizando el objeto *AsignarTarea* o en su lugar *ProponerCoalición*

- `RelanzamientoTareas(Agent a, long interval)`: Esta clase extiende de **TicketBehaviour** que permite llamar a la clase *EnvioSolicitudRecursos()* cuando algún recurso de algún proyecto ha sido rechazado en algún momento para poder continuar con él y no tener que descartar el proyecto.

- `SolicitudRecursos(Agent a, ACLMessage msg, AsignarTarea asignarTarea)`: Esta clase extiende de **AchieveREInitiator**, que maneja el envío de las solicitudes de recursos al agente *Recursos* y el resultado de las diferentes respuesta de los agentes.

- `R_Recursos(Agent a, MessageTemplate mt):` Esta clase extiende de **AchieveResponder**, que maneja la lógica para aceptar o no tanto las peticiones de *AsignarRecursos* como de *SolicitudRecursos*. Esta lógica funciona comprobando el tipo del objeto y lanzando su correspondiente *prepareResponse* y su *prepareResultNotification*. Pudiendo evitar el problema de tener dos clases que reciban los mismos mensajes filtrados por una plantilla y pueda haber errores.

<br>

### Protocolo FIPA-Propose: Asignación de Tareas

**Agente Coordinador ----> Agente Tarea**

#### Asignación_Tareas:

- `EnvioAsignaTarea(Agent a, long period): ` Esta clase extiende de **TicketBehaviour**, que permite tomar un AsignarTarea de los creados cuando se acepta un proyecto, y lanzar el comportamiento `AsignaciónTarea()`para que se vayan asignando a los distintos agentes *Tarea*. También se maneja la posibilidad de que alguna de las tareas quede pendiente por si el agente en cuestión no puede en el momento que se asigna la tarea, se solicite periódicamente. 

- `AsignaciónTarea(Agent a, ACLMessage msg):`  Esta clase extiende de **ProposeInitiator**, que maneja el envío de las peticiones para asignar al agente *Tarea* las tareas y el resultado de las diferentes respuestas de estos.

- `R_AsignacionTarea(Agent a, MessageTemplate mt): ` Esta clase extiende de **ProposeResponder**, que maneja la posibilidad de aceptar o no la tarea asignada. En caso de aceptarla, inicia el comportamiento *EnvioSolicitudRecursos* para comenzar a realizarlas.

<br>

### Protocolo para Consulta de Estados (adaptación FIPA-Request)

**Agente Coordinador ----> Agente Tarea**

#### Consulta_Estados:

- `Envio_Consulta_Estados(Agent a, long period, AID agenteTarea, String idTarea):` Esta  extiende de **TicketBehaviour**, que permite iniciar el protocolo `ConsultaEstado()` para que el agente *Coordinador* sepa cuál es el progreso de todos sus proyectos activos.

- `Consulta_Estado(Agent a, ACLMessage msg):` Esta clase representa el comportamiento que extiende del **AchieveReinitiator**, que permite solicitar información de una tarea a un agente *Tarea* , y manejar las respuestas de los distintos agentes.

- `R_Consulta_Estado(Agent a, MessageTemplate mt): `Esta clase representa el comportamiento que extiende del **AchieveResponder**, que permite responder a un agente *Tarea* con la información sobre el estado de la tarea que le ha solicitado el agente *Coordinador*.


<br>

### Protocolo FIPA-Contract-Net: Formación de Coaliciones

**Agente Coordinador ----> Agente Tarea 1, Agente Tarea 2, Agente Recursos, Agente Decisión**

#### Coalición

- `EnvioCoalicion(Agent a, ProponerProyecto pp):` Esta clase extiende de **OneShotBehaviour**, se encarga de buscar a los agentes a los que pedir la coalición, crear el objeto y enviarlo mediante el comportamiento `Coalicion()`.

- `Coalicion(Agent a, ACLMessage msg, ProponerProyecto pp):` Esta clase extiende de **ContractNetIntiator**,  se encarga de manejar las respuestas de los agentes a los que ha enviado la negociación. Si todos aceptan la negociación, manda a todos los agentes *AcceptProposal* y si alguno de ellos falla manda *RejectProposal* en su lugar cancelando la coalición. Además maneja el mensaje *Inform* que los agentes le mandan cuando dan por completada la coalición.

- `PropuestaDecisión(Agent a, MessageTemplate mt): ` Esta clase extiende de **ContractNetResponder** , el agente *Decisión* se encarga de recibir la coalición y decidir si aceptarla o no. **NOTA** "En este caso no sabíamos que decisión podía tomar el agente sin que otras comprobaciones fueran hechas anteriormente, entonces decidimos ponerlo con un número aleatorio. " Además se encarga de generar el *Inform* una vez la propuesta ha sido aceptada o de conocer que ha sido rechazada en su lugar.

- `PropuestaRecursos(Agent a, MessageTemplate mt):` Esta clase extiende de **ContractNetResponder**, el agente *Recursos* se encarga de recibir la coalición y decidir si aceptarla o no. En este caso el agente tiene que buscar que el proyecto de la coalición ha sido aceptado, para ello solo tiene que comprobar que proyectos han sido guardados previamente. Si existe, significará que ha sido aceptado y por tanto tiene recursos. De cualquier forma se hacen las comprobaciones necesarias. Además se encarga de generar el *Inform* una vez la propuesta ha sido aceptada o de conocer que ha sido rechazada en su lugar.

- `PropuestaTarea(Agent a, MessageTemplate mt):`l Esta clase extiende de **ContractNetResponder**, el agente *Tarea* se encarga de recibir la coalición y decidir si aceptarla o no. En este caso los agentes tienen que saber si están disponibles para optar a nuevas tareas de este proyecto, si es así, las dividirán para que todos puedan trabajar conjuntamente y disminuir el tiempo que se tarda en completar.

<br>

### Protocolo FIPA-Subscribe: Monitoreo de Proyectos

**Agente Coordinador ----> Agente Tarea**

#### Monitoreo_Proyectos:

- `Envio_Suscripción_Monitoreo(Agent a, AID agenteTarea):` Esta clase extiende de **OneShotBehaviour** y permite lanzar el comportamiento `SubscripciónMonitoreo()` que permite al agente *Coordinador* suscribirse al agente *Tarea*.

- `Envio_Cancelar_Suscripción_Monitoreo(Agent a, AID agenteTarea):` Esta clase extiende de **OneShotBehaviour** y permite lanzar el comportamiento `SubscripciónMonitoreo()` que permite al agente *Coordinador* cancelar la suscripción al agente *Tarea*.

- `SubscripciónMonitoreo(Agent a, ACLMessage msg):` Esta clase extiende de **SubscriptionInitiator** y permite completar o terminar las subscripciones de los distintos agentes que lanzan el comportamiento a los subscritos además de manejar las posibles respuestas de los agentes que reciben la solicitud.

- `R_Subscripción_Monitoreo(Agent a, MessageTemplate mt): ` Esta clase extiende de **SubscriptionResponder**, permite que el agente Tarea en este caso, compruebe si otro agente puede subscribirse a él o no. En caso de ser así se comunica devolviendo la aceptación de la subscripción.

<br>

