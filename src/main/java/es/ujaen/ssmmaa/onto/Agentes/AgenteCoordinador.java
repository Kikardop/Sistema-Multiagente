package es.ujaen.ssmmaa.onto.Agentes;

import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Asignacion_Tareas.EnvioAsignaTarea;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Coalicion.EnvioCoalicion;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Mensajes_UI.TareaEnviarMensajeInterfaz;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Monitoreo_Proyectos.Envio_Cancelar_Suscripcion_Monitoreo;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Propuesta_Proyectos.R_PropuestaProyectos;
import es.ujaen.ssmmaa.onto.elementos.Tareas.TareaSubscripcionDF;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerCoalicion;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerProyecto;
import es.ujaen.ssmmaa.onto.elementos.Tareas.SubscripcionDF;
import es.ujaen.ssmmaa.onto.elementos.conceptos.EstadoTareaInfo;
import es.ujaen.ssmmaa.onto.elementos.predicados.InfoEstadoTarea;
import es.ujaen.ssmmaa.onto.soporte.Proyecto;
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

public class AgenteCoordinador extends Agent implements SubscripcionDF{

    Map<String, ProponerProyecto> propuestasProyecto;
    List<ProponerProyecto> propuestasCompletadas;
    ContentManager contentManager = getContentManager();
    List<AID> agentesTarea;
    AID agenteDecision;
    Map<String,List<InfoEstadoTarea>> tareasCompletadas;
    Map<AID,List<AsignarTarea>> tareasActivas;
    Map<String,AsignarTarea> tareasEnvio;
    Queue<AsignarTarea> tareasRestantes;
    Map<AID, AsignarTarea> tareasSuscritas=new HashMap<>();
    private AID agenteInterfaz;
    private int contador = 0;
    private Map<String, ProponerCoalicion> coalicionMap=new HashMap<>();



    // El lenguaje utilizado por el agente para la comunicación es SL
    private final Codec codec = new SLCodec();

    // La ontología que utilizará el agente
    private Ontology ontologia;

    @Override
    protected void setup(){

        tareasActivas = new HashMap<>();
        tareasRestantes = new LinkedList<>();
        agentesTarea = new ArrayList<>();
        propuestasProyecto = new HashMap<>();
        propuestasCompletadas = new ArrayList<>();
        tareasEnvio = new HashMap<>();
        tareasCompletadas = new HashMap<>();

        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType(Vocabulario.TIPO_SERVICIO);
        sd.setName(Vocabulario.NombreServicio.COORDINADOR.name());
        dfd.addServices(sd);

        try{
            DFService.register(this,dfd);
        }
        catch (FIPAException fipaException){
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
                MessageTemplate.MatchPerformative(ACLMessage.PROPOSE),
                MessageTemplate.MatchProtocol(FIPANames.InteractionProtocol.FIPA_PROPOSE)
        );

        addBehaviour(new R_PropuestaProyectos(this,plantilla));
        addBehaviour(new EnvioAsignaTarea(this,8000));
    }


    public Ontology getOntology() {
        return ontologia;
    }

    public void addPropuesta(ProponerProyecto propuesta) {
        propuestasProyecto.put(propuesta.getIdProyecto(), propuesta);
    }

    private void subscribe(String tipo, Vocabulario.NombreServicio servicio) {
        DFAgentDescription tpl = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType(tipo);
        sd.setName(servicio.name());
        tpl.addServices(sd);
        addBehaviour(new TareaSubscripcionDF(this, tpl));
    }

    @Override
    public void addAgent(AID agente, Vocabulario.NombreServicio servicio) {
        switch (servicio) {
            case DECISION -> agenteDecision = agente;
            case DESARROLLO -> {
                agentesTarea.add(agente);
                // experienciaAgentes.putIfAbsent(agente, Vocabulario.ExperienciaEquipo.INICIAL);
                // registrar habilidades default si se recibe info
                // cargaTrabajo.putIfAbsent(agente, 0);
            }
            case INTERFAZ -> agenteInterfaz = agente;
            default -> {}
        }
    }

    @Override
    public boolean removeAgent(AID agente, Vocabulario.NombreServicio servicio) {
        switch (servicio) {
            case DECISION -> {
                agenteDecision = null;
                return true;
            }
            case RECURSOS  -> {
                return true;
            }
            case INTERFAZ -> {
                agenteInterfaz = null;
                return true;
            }
            /*
            case DESARROLLO -> {
            case DESARROLLAR -> {
                cargaTrabajo.remove(agente);
                return agentesTarea.remove(agente,EstadoAgenteTarea.DISPONIBLE);
            }
             */

            default -> {return false;}
        }
    }

    /**
     * Busca en el DF todos los agentes que ofrezcan el servicio de desarrollo.
     * @return array de AID de agentes Desarrollo
     */
    public AID[] buscarAgentesDesarrollo() {
        try {
            // Plantilla de búsqueda
            DFAgentDescription template = new DFAgentDescription();
            ServiceDescription sd = new ServiceDescription();
            sd.setType(Vocabulario.TIPO_SERVICIO);
            // Aquí usamos el nombre concreto del servicio Desarrollo
            sd.setName(Vocabulario.NombreServicio.DESARROLLO.name());
            template.addServices(sd);

            // Ejecuta la búsqueda en el DF
            DFAgentDescription[] results = DFService.search(this, template);

            // Extrae los AID
            AID[] agentes = new AID[results.length];
            for (int i = 0; i < results.length; i++) {
                agentes[i] = results[i].getName();
            }
            return agentes;

        } catch (FIPAException fe) {
            fe.printStackTrace();
            return new AID[0];
        }
    }

    public Map<String, ProponerProyecto> getPropuestasProyecto() {
        return propuestasProyecto;
    }
    public Map<AID, List<AsignarTarea>> getTareasActivas() { return tareasActivas; }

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

    public AsignarTarea sacarTareaRestante(){
        return tareasRestantes.poll();
    }

    public Queue<AsignarTarea> getTareasRestantes() {
        return tareasRestantes;
    }

    public void addTareaRestantes(AsignarTarea asignarTarea){
        tareasRestantes.add(asignarTarea);
    }

    public Map<String,AsignarTarea> getTareasEnvio() {
        return tareasEnvio;
    }


    public void crearAsignaTarea(ProponerProyecto pp){
        jade.util.leap.List habilidades;
        Random r = new Random();
        habilidades = pp.getHabilidadesRequeridas();
        Vocabulario.Prioridad [] prioridades  = Vocabulario.Prioridad.values();
        int indexp = r.nextInt(prioridades.length);

        for ( int i = 0; i < habilidades.size(); i++ ) {
            jade.util.leap.List habilidad = new jade.util.leap.ArrayList();
            habilidad.add(habilidades.get(i));
            AsignarTarea at = new AsignarTarea("Tarea " + UUID.randomUUID().toString().substring(0, 8),pp.getIdProyecto(),habilidad,new Date(),new Date(System.currentTimeMillis()+6000),prioridades[indexp]);
            addTareaRestantes(at);
        }
    }

    public AID getAgenteInterfaz() {
        return agenteInterfaz;
    }

    public List<ProponerProyecto> getPropuestasCompletadas() {
        return propuestasCompletadas;
    }

    public Map<String, List<InfoEstadoTarea>> getTareasCompletadas() {
        return tareasCompletadas;
    }

    public void comprobarProyecto(InfoEstadoTarea it, ACLMessage inform){
        List<AID> borrarSuscritas = new ArrayList<>();
        List<AID> borrarActivas = new ArrayList<>();
        for(int i=0;i<it.getEstadosTareas().size();i++){
            EstadoTareaInfo eti= (EstadoTareaInfo) it.getEstadosTareas().get(i);
            if(eti.getProgresoPorcentaje()>=100){
                if(getTareasSuscritas().containsKey(inform.getSender()) &&
                        eti.getIdTarea().equals(getTareasSuscritas().get(inform.getSender()).getIdTarea())){
                    borrarSuscritas.add(inform.getSender());
                }
                addBehaviour(new TareaEnviarMensajeInterfaz("[TareaTerminada]: "+it.getIdProyecto()+": "+inform.getSender().getLocalName()+": "+"[Tarea]"+eti.getIdTarea()+" Tiempo de tarea "+eti.getHorasInvertidas()));
                for(AsignarTarea at:getTareasActivas().get(inform.getSender())){
                    if(at.getIdTarea().equals(eti.getIdTarea())) {
                        borrarActivas.add(inform.getSender());
                    }
                }
            }
        }
        if(!borrarSuscritas.isEmpty()){
            addBehaviour(new Envio_Cancelar_Suscripcion_Monitoreo(this,inform.getSender()));
            for(AID a:borrarSuscritas){
                getTareasSuscritas().remove(a);
            }
        }
        if(!borrarActivas.isEmpty()){
            for(AID a:borrarActivas){
                getTareasActivas().get(a).remove(a);
            }
        }
        if(getTareasActivas().get(inform.getSender()).isEmpty()){
            getTareasActivas().remove(inform.getSender());
        }
        if(it.getProgresoGlobalPorcentaje()>=100){
            if(!getTareasCompletadas().containsKey(it.getIdProyecto())){
                List<InfoEstadoTarea> tareasCompletadas=new ArrayList<>();
                getTareasCompletadas().put(it.getIdProyecto(),tareasCompletadas);
            }else {
                getTareasCompletadas().get(it.getIdProyecto()).add(it);
            }
            boolean completo=true;

            for(List<AsignarTarea> l:getTareasActivas().values()){
                for(AsignarTarea at:l){
                    if(at.getIdProyecto().equals(it.getIdProyecto())){
                        completo=false;
                    }
                }
            }
            if(completo){
                getPropuestasCompletadas().add(getPropuestasProyecto().get(it.getIdProyecto()));
                getPropuestasProyecto().remove(it.getIdProyecto());
            }
        }
    }
    public int getContador() {
        return contador;
    }
    public void sumaContador(){
        contador++;
    }
    public void resetContador(){
        contador =0;
    }
    public Map<String, ProponerCoalicion> getCoalicionMap() {
        return coalicionMap;
    }

    public Map<AID, AsignarTarea> getTareasSuscritas() {
        return tareasSuscritas;
    }
}
