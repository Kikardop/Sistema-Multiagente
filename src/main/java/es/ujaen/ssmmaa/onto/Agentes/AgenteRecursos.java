package es.ujaen.ssmmaa.onto.Agentes;

import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Coalicion.PropuestaRecursos;
import es.ujaen.ssmmaa.onto.elementos.Tareas.R_Recursos;
import es.ujaen.ssmmaa.onto.elementos.Tareas.SubscripcionDF;
import es.ujaen.ssmmaa.onto.elementos.Tareas.TareaSubscripcionDF;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarRecursos;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerCoalicion;
import es.ujaen.ssmmaa.onto.elementos.conceptos.AsignacionRecurso;
import es.ujaen.ssmmaa.onto.elementos.conceptos.Recurso;
import es.ujaen.ssmmaa.onto.elementos.predicados.ErrorAsignacion;
import es.ujaen.ssmmaa.onto.elementos.predicados.RechazoAsignacionRecursos;
import es.ujaen.ssmmaa.onto.elementos.predicados.RechazoCoalicion;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.BeanOntologyException;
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
import jade.util.leap.List;

import java.util.*;

import static es.ujaen.ssmmaa.onto.Vocabulario.Gestores.INTERFAZ_USUARIO;


public class AgenteRecursos extends Agent implements SubscripcionDF {

    private final ContentManager contentManager = getContentManager();
    private final Codec codec = new SLCodec();
    private Ontology ontologia;
    private AID agenteInterfaz;


    // Mapa que guarda los recursos a los que va destinada una tarea
    private Map<String, java.util.List<Recurso>> recursosProyecto = new HashMap<>();
    private Map<String, RechazoAsignacionRecursos> rechazosAsignacionRecursos = new HashMap<>();

    @Override
    protected void setup() {

        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType(Vocabulario.TIPO_SERVICIO);
        sd.setName(Vocabulario.NombreServicio.RECURSOS.name());
        dfd.addServices(sd);

        try {
            DFService.register(this, dfd);
        } catch (FIPAException fipaException) {
            fipaException.printStackTrace();
        }

        ontologia = OntoGestionProyectos.getInstance();

        contentManager.registerLanguage(codec);
        contentManager.registerOntology(ontologia);

        System.out.println("Se inicia la ejecución del agente: " + this.getName());

        // Suscripción a Agente Interfaz
        DFAgentDescription tpl = new DFAgentDescription();
        ServiceDescription sdTpl = new ServiceDescription();
        sdTpl.setType(Vocabulario.NombreServicio.INTERFAZ.name());
        sdTpl.setName(INTERFAZ_USUARIO.name());
        tpl.addServices(sdTpl);
        addBehaviour(new TareaSubscripcionDF(this, tpl));

        MessageTemplate plantilla = MessageTemplate.and(
                MessageTemplate.MatchPerformative(ACLMessage.REQUEST),
                MessageTemplate.MatchProtocol(FIPANames.InteractionProtocol.FIPA_REQUEST)
        );

        try {
            addBehaviour(new R_Recursos(this,plantilla));
        } catch (BeanOntologyException e) {
            throw new RuntimeException(e);
        }

        MessageTemplate template = MessageTemplate.and(
                MessageTemplate.MatchPerformative(ACLMessage.CFP),
                MessageTemplate.MatchProtocol(FIPANames.InteractionProtocol.FIPA_CONTRACT_NET)
        );
        addBehaviour(new PropuestaRecursos(this,template));
    }

    @Override
    protected void takeDown() {
        System.out.println("AgenteRecursos takeDown");
    }

    public Ontology getOntologia() {
        return ontologia;
    }

    /**
     * Metodo que comprueba si los recursos de un AsignarRecurso son validos o existen
     * @param asignarRecursos
     * @return
     */
    public boolean comprueba(AsignarRecursos asignarRecursos) {

        List recursos = asignarRecursos.getRecursosAsignar();

        if ( asignarRecursos.getFechaAsignacion().after(new Date())){
            rechazosAsignacionRecursos.putIfAbsent(asignarRecursos.getIdProyecto(), new RechazoAsignacionRecursos(asignarRecursos.getIdProyecto(), new Date(),Vocabulario.RazonRechazo.CONFLICTO_CALENDARIO));
            return false;
        }

        for ( int i = 0; i < recursos.size(); i++ ){
            Object recursoObj = recursos.get(i);
            AsignacionRecurso r = (AsignacionRecurso) recursoObj;

            if (r == null){
                rechazosAsignacionRecursos.putIfAbsent(asignarRecursos.getIdProyecto(), new RechazoAsignacionRecursos(asignarRecursos.getIdProyecto(),new Date(),Vocabulario.RazonRechazo.INVIABILIDAD_TECNICA) );
                return false;
            }
            Vocabulario.RecursoDesarrollo recurso = r.getTipoRecurso();

            boolean encontrado = false;
            for (Vocabulario.RecursoDesarrollo rd : Vocabulario.RecursoDesarrollo.values()) {

                if (rd == recurso) {
                    encontrado = true;
                    break;
                }
            }

            /* En este caso no existiria */
            if (!encontrado) {
                rechazosAsignacionRecursos.putIfAbsent(asignarRecursos.getIdProyecto(), new RechazoAsignacionRecursos(asignarRecursos.getIdProyecto(), new Date(), Vocabulario.RazonRechazo.RECURSOS_NO_DISPONIBLES));
                return false;
            }
        }
        return true;
    }

    public Ontology getOntology() {
        return ontologia;
    }

    /**
     * Metodo que busca la razon por la cual se rechaza un proyecto
     * @param idProyecto
     * @return
     */
    public RechazoAsignacionRecursos buscaRechazo(String idProyecto){
        return rechazosAsignacionRecursos.get(idProyecto);
    }
    public Map<String,java.util.List<Recurso>> getRecursosProyecto() {
        return recursosProyecto;
    }

    /**
     * Metodo que lista todos los AsignaciónRecurso de un AsignarRecurso y los convierte en Recursos para
     * que el agenteRecursos los guarde como tal
     * @param asignarRecurso
     * @return
     */
    public ErrorAsignacion asignaRecurso(AsignarRecursos asignarRecurso) {

        for (int i = 0; i < asignarRecurso.getRecursosAsignar().size(); i++){

            Object obj = asignarRecurso.getRecursosAsignar().get(i);

            if (obj instanceof AsignacionRecurso){

                AsignacionRecurso asignar = (AsignacionRecurso) obj;
                if ( asignar.getCantidad() <= 0){
                    String idSolicitud = "SOL-" + UUID.randomUUID().toString().substring(0, 8);
                    ErrorAsignacion err = new ErrorAsignacion(idSolicitud, new Date(), Vocabulario.ErrorAsignacionRecurso.CANTIDAD_INSUFICIENTE);
                    return err;
                }
                Recurso recurso = new Recurso(asignar.getTipoRecurso(),asignar.getCantidad());

                if (recursosProyecto.get(asignarRecurso.getIdProyecto()) == null) {
                    recursosProyecto.putIfAbsent(asignarRecurso.getIdProyecto(), new Vector<>());
                }

                recursosProyecto.get(asignarRecurso.getIdProyecto()).add(recurso);
            } else {
                String idSolicitud = "SOL-" + UUID.randomUUID().toString().substring(0, 8);
                ErrorAsignacion err = new ErrorAsignacion(idSolicitud, new Date(), Vocabulario.ErrorAsignacionRecurso.ERROR_CONFIGURACION);
                return err;
            }
        }

        for (Recurso r : recursosProyecto.get(asignarRecurso.getIdProyecto())) {
            System.out.println("Asignados en el vector del mapa:" + r.getTipoRecurso().toString());
        }
        return null;
    }

    @Override
    public void addAgent(AID agente, Vocabulario.NombreServicio servicio) {
        switch (servicio) {
            case INTERFAZ -> agenteInterfaz = agente;
            default -> {}
        }
    }

    @Override
    public boolean removeAgent(AID agente, Vocabulario.NombreServicio servicio) {
        switch (servicio) {
            case INTERFAZ -> {
                agenteInterfaz = null;
                return true;
            }
            default -> {return false;}
        }
    }
    public AID getAgenteInterfaz() {
        return agenteInterfaz;
    }

    public RechazoAsignacionRecursos puedeCoalicion(ProponerCoalicion proponerCoalicion) throws Exception {

        RechazoAsignacionRecursos rechazo = null;

        if (proponerCoalicion.getFechaInicio().after(new Date()) || proponerCoalicion.getFechaFin().before(new Date())) {
            return new RechazoAsignacionRecursos(proponerCoalicion.getIdCoalicion(), new Date(), Vocabulario.RazonRechazo.CONFLICTO_CALENDARIO);
        }

        if (!recursosProyecto.containsKey(proponerCoalicion.getIdProyecto())) {

            return new RechazoAsignacionRecursos(proponerCoalicion.getIdCoalicion(),new Date(), Vocabulario.RazonRechazo.RECURSOS_NO_DISPONIBLES);
        }

        return rechazo;
    }
}