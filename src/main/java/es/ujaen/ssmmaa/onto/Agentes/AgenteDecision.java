package es.ujaen.ssmmaa.onto.Agentes;

import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.Tareas.*;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Asignacion_Recursos.EnvioAsignacionRecursos;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Coalicion.PropuestaDecision;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Propuesta_Proyectos.EnvioPropuestaProyectos;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarRecursos;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerProyecto;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.AID;
import jade.core.Agent;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

import java.util.*;

import static es.ujaen.ssmmaa.onto.Vocabulario.Gestores.INTERFAZ_USUARIO;

public class AgenteDecision extends Agent implements SubscripcionDF {

    Map<AID,Vocabulario.NombreServicio> agentes;

    Map<String,ProponerProyecto> propuestasActivas = new HashMap<>();
    Map<String,ProponerProyecto> propuestasProceso = new HashMap<>();
    Queue<ProponerProyecto> propuestasRechazadas = new LinkedList<>();
    Map<String, AsignarRecursos> recursosActivos = new HashMap<>();
    Queue <AsignarRecursos> recursosRechazados = new LinkedList<>();
    Map<String,Integer> intentosProyecto = new HashMap<>();
    Map<String,Integer> intentosRecursos = new HashMap<>();

    private AID agenteInterfaz;
    // El lenguaje utilizado por el agente para la comunicación es SL
    private Codec codec = null;

    ContentManager  contentManager = getContentManager();

    // La ontología que utilizará el agente
    private Ontology ontology;

    @Override
    protected void setup() {

        codec = new SLCodec();
        propuestasActivas = new HashMap<>();
        agentes = new HashMap<>();

        //Registro del agente en las Páginas Amarrillas
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType(Vocabulario.TIPO_SERVICIO);
        sd.setName(Vocabulario.NombreServicio.DECISION.name());
        dfd.addServices(sd);
        try {
            DFService.register(this, dfd);
        } catch (FIPAException fe) {
            fe.printStackTrace();
        }

        ontology = OntoGestionProyectos.getInstance();

        contentManager.registerLanguage(codec);
        contentManager.registerOntology(ontology);

        System.out.println("Se inicia la ejecución del agente: " + this.getName());

        // Suscripción a Agente Interfaz
        DFAgentDescription tpl = new DFAgentDescription();
        ServiceDescription sdTpl = new ServiceDescription();
        sdTpl.setType(Vocabulario.NombreServicio.INTERFAZ.name());
        sdTpl.setName(INTERFAZ_USUARIO.name());
        tpl.addServices(sdTpl);
        addBehaviour(new TareaSubscripcionDF(this, tpl));

        addBehaviour(new EnvioPropuestaProyectos(this,25000));

        MessageTemplate template = MessageTemplate.and(
                MessageTemplate.MatchPerformative(ACLMessage.CFP),
                MessageTemplate.MatchProtocol(FIPANames.InteractionProtocol.FIPA_CONTRACT_NET)
        );

        addBehaviour(new PropuestaDecision(this, template));
    }

    @Override
    protected void takeDown() {
        try {
            DFService.deregister(this);
        }
        catch (FIPAException fe) {
            fe.printStackTrace();
        }

    }

    @Override
    public void addAgent(AID agente, Vocabulario.NombreServicio servicio) {
        if(servicio == Vocabulario.NombreServicio.INTERFAZ) agenteInterfaz = agente;
        else if ( !agentes.containsKey(agente) ) {
            agentes.put(agente, servicio);
        }
    }

    @Override
    public boolean removeAgent(AID agente, Vocabulario.NombreServicio servicio) {
        if(servicio == Vocabulario.NombreServicio.INTERFAZ){
            agenteInterfaz = null;
            return true;
        }else return agentes.remove(agente, servicio);
    }

    public AID buscaAgentePorNombreServicio( String nombreServicio) {

        Random r = new Random();
        int index;
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType(Vocabulario.TIPO_SERVICIO);
        sd.setName(nombreServicio);
        template.addServices(sd);

        try {
            DFAgentDescription[] result = DFService.search(this, template);
            if (result.length > 0) {
                index = r.nextInt(result.length);
                return result[index].getName(); // El primer agente que coincide
            }
        } catch (FIPAException e) {
            e.printStackTrace();
        }

        return null; // No encontrado
    }

    public Ontology getOntology() {
        return ontology;
    }

    /**
     * Empieza el request para la asignación de recursos
     * @param idProyecto
     * @throws Exception
     */
    public void iniciaAsignacion(String idProyecto) throws Exception {

        AID agenteR = buscaAgentePorNombreServicio(Vocabulario.NombreServicio.RECURSOS.name());

        if ( agenteR == null)
            throw new Exception("El agente al que se asigna el proyecto: " + idProyecto +" no existe");

        if ( propuestasActivas.containsKey(idProyecto) ) {

            System.out.println("Empezando el request para la asignación de recursos.... ");
            addBehaviour(new EnvioAsignacionRecursos(this, agenteR, idProyecto));
        }
        else throw new Exception("No se puede iniciar la asignación de recursos para el proyeto: " + idProyecto +
                    "porque no existe.");
    }

    public boolean buscaRechazados(String idProyecto) {

        for ( ProponerProyecto p : propuestasRechazadas ){
            if ( p.getIdProyecto().equals(idProyecto) ){
                return true;
            }
        }
        return false;
    }
    public Codec getCodec() {
        return codec;
    }
    public AID getAgenteInterfaz() {
        return agenteInterfaz;
    }


    /**
     * <-- PROPUESTAS DE PROYECTOS -->
     * Devuelve una propuesta de proyecto Activa al azar
     * @return
     */
    public ProponerProyecto getPropuestaActiva() {
        if (!propuestasActivas.isEmpty()) {
            List<ProponerProyecto> valores = new ArrayList<>(propuestasActivas.values());
            int indiceAleatorio = new Random().nextInt(valores.size());
            deletePropuestasActivas(valores.get(indiceAleatorio));
            addPropuestasProceso(valores.get(indiceAleatorio));
            return valores.get(indiceAleatorio);
        }
        return null;
    }


    /**
     * Añade la propuesta de proyecto activa al mapa
     * @param propuesta
     */
    public void addPropuestasActivas(ProponerProyecto propuesta) {
        propuestasActivas.put(propuesta.getIdProyecto(),propuesta);
    }

    public void deletePropuestasActivas(ProponerProyecto propuesta) {
        propuestasActivas.remove(propuesta.getIdProyecto());
    }

    public void addPropuestasProceso(ProponerProyecto propuesta) {
        propuestasProceso.put(propuesta.getIdProyecto(),propuesta);
    }

    /**
     * Getter del Queue <ProponerProyecto>
     * @return
     */
    public Queue<ProponerProyecto> getPropuestasRechazadas() {
        return propuestasRechazadas;
    }

    /**
     * Añade una propuesta rechazada de proyecto al Queue
     * @param idProyecto
     */
    public void addPropuestaRechazada(String idProyecto) {

        ProponerProyecto pp = propuestasActivas.remove(idProyecto);
        if ( pp != null && !propuestasRechazadas.contains(pp) ) {
            propuestasRechazadas.add(pp);
        }
    }

    /**
     * Devuelve el número de intentos de la propuesta del proyecto
     * @param idProyecto
     * @return
     */
    public Integer getIntentosProyecto(String idProyecto) {
        return intentosProyecto.get(idProyecto);
    }

    /**
     * Si es la primera vez que se incluye se mete un 1, y si ya existe se suma 1 al valor anterior
     * @param idProyecto
     */
    public void addIntentosProyecto(String idProyecto) {

        intentosProyecto.merge(idProyecto,1,Integer::sum);
    }

    /**
     * Se ejecuta cuando los recursos de un proyecto no se pueden asignar, entonces elimina
     * el proyecto asociado
     * @param idProyecto
     * @return
     */
    public boolean deletePropuestaPorRecurso(String idProyecto) {
        if (propuestasActivas.containsKey(idProyecto) ) {
            propuestasActivas.remove(idProyecto);
            return true;
        }
        return false;
    }

    /**
     * <-- INTENTOS DE RECURSOS -->
     * Getter de los intentos que lleva el AsignarRecurso
     * @param idProyecto
     * @return
     */
    public Integer getIntentosRecursos(String idProyecto) {
        return intentosRecursos.get(idProyecto);
    }

    /**
     * Añade los intentos del AsignarRecurso
     * Al guardar el asignarRecurso de un proyecto se puede borrar
     * @param idProyecto
     */
    public void addIntentosRecursos(String idProyecto) {
        intentosProyecto.merge(idProyecto, 1, Integer::sum);
    }

    /**
     * <-- RECURSOS ACTIVOS -->
     * Añade al mapa de recursos activos aquellos que se vayan a procesar
     * @param recurso
     */
    public void addRecursosActivos(AsignarRecursos recurso) {
        recursosActivos.put(recurso.getIdProyecto(),recurso);
    }

    public boolean deleteRecursosActivos(String idProyecto) {
        if (recursosActivos.containsKey(idProyecto)) {
            recursosActivos.remove(idProyecto);
            return true;
        }
        return false;
    }

    /**
     * <-- RECURSOS RECHAZADOS -->
     * Devuelve la cola de los recursos rechazados anteriormente
     * @return
     * @throws Exception
     */
    public Queue<AsignarRecursos> getRecursosRechazados() throws Exception {
        if ( recursosRechazados.isEmpty() ){
            throw new Exception("No hay recursos rechazados para devolver");
        }
        return recursosRechazados;
    }

    /**
     * Añade el recurso Rechazado al Queue
     * @param recurso
     */
    public void addRecursosRechazados(AsignarRecursos recurso) {
        recursosRechazados.add(recurso);
    }

    /**
     * Comprueba si hay recursos Rechazados está vacío
     * @return
     */
    public boolean recursosRechazadosisEmpty() {
        return recursosRechazados.isEmpty();
    }
}
