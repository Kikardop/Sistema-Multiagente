package es.ujaen.ssmmaa.onto.Agentes;

import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Asignacion_Tareas.R_AsignacionTarea;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Coalicion.PropuestaTarea;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Consulta_Estados.R_Consulta_Estado;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Monitoreo_Proyectos.R_Suscripcion_Monitoreo;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Solicitud_Recursos.RelanzamientoTareas;
import es.ujaen.ssmmaa.onto.elementos.Tareas.SubscripcionDF;
import es.ujaen.ssmmaa.onto.elementos.Tareas.TareaSubscripcionDF;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Trabajar_Tarea;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerCoalicion;
import es.ujaen.ssmmaa.onto.elementos.acciones.SolicitarRecursos;
import es.ujaen.ssmmaa.onto.elementos.conceptos.EstadoTareaInfo;
import es.ujaen.ssmmaa.onto.elementos.conceptos.RecursoEntregado;
import es.ujaen.ssmmaa.onto.elementos.predicados.InfoEstadoTarea;
import es.ujaen.ssmmaa.onto.elementos.predicados.RechazoCoalicion;
import es.ujaen.ssmmaa.onto.elementos.predicados.RechazoTarea;
import es.ujaen.ssmmaa.onto.elementos.predicados.RecursoAsignado;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.BeanOntologyException;
import jade.content.onto.Ontology;
import jade.core.AID;
import jade.core.Agent;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.*;
import jade.domain.FIPAException;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

import javax.xml.crypto.Data;
import java.util.*;

import static es.ujaen.ssmmaa.onto.Vocabulario.EstadoTarea.COMPLETADA;
import static es.ujaen.ssmmaa.onto.Vocabulario.EstadoTarea.EN_PROGRESO;
import static es.ujaen.ssmmaa.onto.Vocabulario.Gestores.INTERFAZ_USUARIO;
import static es.ujaen.ssmmaa.onto.Vocabulario.MAX_TAREAS_POR_AGENTE;
import static es.ujaen.ssmmaa.onto.Vocabulario.RecursoDesarrollo.SERVIDOR_DESARROLLO;

public class AgenteTarea extends Agent implements SubscripcionDF {

    ContentManager contentManager;
    Ontology ontologia;
    Codec codec;
    String idSolicitud;
    List<AsignarTarea> tareasAgentes = new ArrayList<>();
    List<AsignarTarea> tareasPendientes = new ArrayList<>();
    Map<String,EstadoTareaInfo> tareasActivas = new HashMap<>();
    Map<String, EstadoTareaInfo> tareasCompletadas = new HashMap<>();
    List<Vocabulario.LineasDesarrollo> habilidadesAgente = new ArrayList<>();
    Vocabulario.ExperienciaEquipo experienciaAgente;
    AID agenteCoordinador;
    AID agenteRecursos;
    Map<String,RecursoAsignado> recursosAsignados = new HashMap<>();
    Map<String,InfoEstadoTarea>infoActual = new HashMap<>();
    String cid;
    String replyWidth;
    private AID agenteInterfaz;
    private String idTareaSuscrita;
    private boolean suscripcionActiva = false;
    private Map<String, List<AID>> coalicion = new HashMap<>();



    @Override
    protected void setup() {

        contentManager = getContentManager();
        //habilidadesAgente = habilidadesAleatorias(3);
        habilidadesAgente.addAll(List.of(Vocabulario.LineasDesarrollo.values()));
        experienciaAgente = experienciaAleatoria();
        codec = new SLCodec();
        idSolicitud = "";

        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType(Vocabulario.TIPO_SERVICIO);
        sd.setName(Vocabulario.NombreServicio.DESARROLLO.name());
        dfd.addServices(sd);

        try{
            DFService.register(this,dfd);
        }
        catch (FIPAException fipaException){
            fipaException.printStackTrace();
        }
        this.agenteRecursos=buscaAgentePorNombreServicio(Vocabulario.NombreServicio.RECURSOS.name());
        ontologia = OntoGestionProyectos.getInstance();

        contentManager.registerLanguage(codec);
        contentManager.registerOntology(ontologia);

        // Suscripción a Agente Interfaz
        DFAgentDescription tpl = new DFAgentDescription();
        ServiceDescription sdTpl = new ServiceDescription();
        sdTpl.setType(Vocabulario.NombreServicio.INTERFAZ.name());
        sdTpl.setName(INTERFAZ_USUARIO.name());
        tpl.addServices(sdTpl);
        addBehaviour(new TareaSubscripcionDF(this, tpl));

        MessageTemplate plantilla = MessageTemplate.and(
                MessageTemplate.MatchPerformative(ACLMessage.PROPOSE),
                MessageTemplate.MatchProtocol(FIPANames.InteractionProtocol.FIPA_PROPOSE)
        );
        addBehaviour(new R_AsignacionTarea(this,plantilla));

        MessageTemplate plantilla2 = MessageTemplate.and(
                MessageTemplate.MatchPerformative(ACLMessage.SUBSCRIBE),
                MessageTemplate.MatchProtocol(FIPANames.InteractionProtocol.FIPA_SUBSCRIBE)
        );

        try {
            addBehaviour(new R_Suscripcion_Monitoreo(this, plantilla2));
        } catch (BeanOntologyException e) {
            throw new RuntimeException(e);
        }
        MessageTemplate plantilla3 = MessageTemplate.and(
                MessageTemplate.MatchPerformative(ACLMessage.REQUEST),
                MessageTemplate.MatchProtocol(FIPANames.InteractionProtocol.FIPA_REQUEST)
        );
        addBehaviour(new R_Consulta_Estado(this,plantilla3));


        MessageTemplate template = MessageTemplate.and(
                MessageTemplate.MatchPerformative(ACLMessage.CFP),
                MessageTemplate.MatchProtocol(FIPANames.InteractionProtocol.FIPA_CONTRACT_NET)
        );

        addBehaviour(new PropuestaTarea(this, template));

        addBehaviour(new RelanzamientoTareas(this,10000));
        System.out.println("Se inicia la ejecución del agente: " + this.getName());

    }

    public void sumarid(){
        idSolicitud += "1" ;
    }
    public String getIdSolicitud(){
        return idSolicitud;
    }
    public void addTarea(AsignarTarea tarea){
        tareasAgentes.add(tarea);
    }
    public List<AsignarTarea> getTareasPendientes() {
        return tareasPendientes;
    }

    public void pasaTarea(AsignarTarea tarea){
        tareasAgentes.remove(tarea);
        tareasPendientes.add(tarea);
    }

    public AsignarTarea getPendiente(){

        if ( !tareasPendientes.isEmpty() ){
            return tareasPendientes.remove(0);
        }
        return null;
    }

    public List<AsignarTarea> getTareasAgentes() {
        return tareasAgentes;
    }
    public AID getAgenteCoordinador() {
        return agenteCoordinador;
    }
    public AID getAgenteRecursos() {
        return agenteRecursos;
    }
    public Ontology getOntology() {
        return ontologia;
    }
    public void setAgenteCoordinador(AID agenteCoordinador) {
        this.agenteCoordinador = agenteCoordinador;
    }
    public List<Vocabulario.LineasDesarrollo> getHabilidadesAgente() {
        return habilidadesAgente;
    }
    public Map<String,RecursoAsignado> getRecursosAsignados() {
        return recursosAsignados;
    }

    public Vocabulario.ExperienciaEquipo getExperienciaAgente() {
        return experienciaAgente;
    }

    public Map<String, EstadoTareaInfo> getTareasActivas() {
        return tareasActivas;
    }

    public Map<String, EstadoTareaInfo> getTareasCompletadas() {
        return tareasCompletadas;
    }
    public void setRecursosAsignados(Map<String,RecursoAsignado> recursosAsignados) {
        this.recursosAsignados = recursosAsignados;
    }
    public void setCid(String cid){
        this.cid=cid;
    }
    public String getCid(){
        return this.cid;
    }
    public void setReplyWidth(String replyWidth){
        this.replyWidth=replyWidth;
    }
    public String getReplyWidth(){
        return this.replyWidth;
    }

    public RechazoTarea esCapaz(AsignarTarea tarea){

        RechazoTarea rechazo = null;

        if (tareasAgentes.size() >= MAX_TAREAS_POR_AGENTE){
            return new RechazoTarea(tarea.getIdTarea(),new Date(), Vocabulario.RazonRechazoTarea.SOBRECARGA_TRABAJO);
        }
        else if (tarea.getFechaInicio().after(tarea.getFechaFin())){
            return new RechazoTarea(tarea.getIdTarea(),new Date(), Vocabulario.RazonRechazoTarea.PLAZO_IRREALISTA);
        }

        jade.util.leap.List habilidades = tarea.getHabilidadesRequeridas();
        for ( int i  = 0; i < habilidades.size(); i++ ){

            Object o = habilidades.get(i);
            if ( o instanceof Vocabulario.LineasDesarrollo){

                Vocabulario.LineasDesarrollo linea = (Vocabulario.LineasDesarrollo) o;
                if (!habilidadesAgente.contains(linea)) {
                    rechazo = new RechazoTarea(tarea.getIdTarea(), new Date(), Vocabulario.RazonRechazoTarea.FALTA_HABILIDADES_TECNICAS);
                }
            }
        }
        return rechazo;
    }


    public static Vocabulario.ExperienciaEquipo experienciaAleatoria() {
        return Vocabulario.ExperienciaEquipo.values()[(int) (Math.random() * Vocabulario.ExperienciaEquipo.values().length)];
    }
    public static List<Vocabulario.LineasDesarrollo> habilidadesAleatorias(int n) {
        Vocabulario.LineasDesarrollo[] todas = Vocabulario.LineasDesarrollo.values();

        if (n <= 0 || n > todas.length) {
            throw new IllegalArgumentException("Número de habilidades fuera de rango");
        }

        List<Vocabulario.LineasDesarrollo> lista = new ArrayList<>(Arrays.asList(todas));
        Collections.shuffle(lista); // desordena los elementos


        return lista.subList(0, n); // devuelve los n primeros
    }

    @Override
    public void addAgent(AID agente, Vocabulario.NombreServicio servicio) {
        if(servicio == Vocabulario.NombreServicio.RECURSOS){
            agenteRecursos = agente;
        }
        if(servicio == Vocabulario.NombreServicio.COORDINADOR){
            agenteCoordinador = agente;
        }
        if(servicio == Vocabulario.NombreServicio.INTERFAZ){
            agenteInterfaz = agente;
        }
    }

    @Override
    public boolean removeAgent(AID agente, Vocabulario.NombreServicio servicio) {
        if(servicio == Vocabulario.NombreServicio.RECURSOS){
            agenteRecursos = null;
            return true;
        }
        if(servicio == Vocabulario.NombreServicio.COORDINADOR){
            agenteCoordinador = null;
            return true;
        }
        if(servicio == Vocabulario.NombreServicio.INTERFAZ){
            agenteInterfaz = null;
            return true;
        }
        return false;
    }
    public Map<String,InfoEstadoTarea> actualizarInfo(){
        return this.infoActual;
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
    public AID getAgenteInterfaz() {
        return agenteInterfaz;
    }

    public boolean isSuscripcionActiva() {
        return suscripcionActiva;
    }

    public void setSuscripcionActiva(boolean suscripcionActiva) {
        this.suscripcionActiva = suscripcionActiva;
    }

    public RechazoCoalicion puedeCoalicion(ProponerCoalicion tarea){

        RechazoCoalicion rechazo = null;

        if (tareasAgentes.size() > 5 || !coalicion.isEmpty()) {
            return new RechazoCoalicion(tarea.getIdCoalicion(),this.getLocalName(),new Date(), Vocabulario.RazonRechazo.INVIABILIDAD_TECNICA.toString());
        }
        else if (tarea.getFechaInicio().after(tarea.getFechaFin())){
            return new RechazoCoalicion(tarea.getIdCoalicion(),this.getLocalName(),new Date(), Vocabulario.RazonRechazoTarea.PLAZO_IRREALISTA.toString());
        }

        jade.util.leap.List habilidades = tarea.getHabilidadesRequeridas();
        for ( int i  = 0; i < habilidades.size(); i++ ){

            Object o = habilidades.get(i);
            if ( o instanceof Vocabulario.LineasDesarrollo) {

                Vocabulario.LineasDesarrollo linea = (Vocabulario.LineasDesarrollo) o;
                if (!habilidadesAgente.contains(linea)) {
                    rechazo = new RechazoCoalicion(tarea.getIdCoalicion(),this.getLocalName(), new Date(), Vocabulario.RazonRechazoTarea.FALTA_HABILIDADES_TECNICAS.toString());
                }
            }
        }
        return rechazo;
    }
    public Map<String, List<AID>> getCoalicion() {
        return coalicion;
    }

    public String getIdTareaSuscrita() {
        return idTareaSuscrita;
    }

    public void setIdTareaSuscrita(String idTareaSuscrita) {
        this.idTareaSuscrita = idTareaSuscrita;
    }
}
