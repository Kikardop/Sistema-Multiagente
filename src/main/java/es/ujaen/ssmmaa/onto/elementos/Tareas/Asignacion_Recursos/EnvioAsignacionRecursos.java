package es.ujaen.ssmmaa.onto.elementos.Tareas.Asignacion_Recursos;

import es.ujaen.ssmmaa.onto.Agentes.AgenteDecision;
import es.ujaen.ssmmaa.onto.Vocabulario.RecursoDesarrollo;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Mensajes_UI.TareaEnviarMensajeInterfaz;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarRecursos;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerProyecto;
import es.ujaen.ssmmaa.onto.elementos.conceptos.AsignacionRecurso;
import es.ujaen.ssmmaa.onto.elementos.conceptos.RecursoProyecto;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;

import jade.core.behaviours.OneShotBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.util.leap.List;
import jade.util.leap.ArrayList;
import java.util.Date;
import java.util.Random;

/**
 * Clase que manda un Request al agente Recursos para que empiece la asignación de los recursos
 */
public class EnvioAsignacionRecursos extends OneShotBehaviour {

    AgenteDecision agente;
    ProponerProyecto proyecto;
    ContentManager contentManager;
    Ontology ontology;
    AID agenteRecursos;
    Codec codec;
    private static final int TIME_OUT = 3000;
    String idProyectoAceptado;

    public EnvioAsignacionRecursos(Agent a, AID agenteRecursos, String idProyecto) {
        super(a);
        this.agente = (AgenteDecision) a;
        this.contentManager = agente.getContentManager();
        this.agenteRecursos = agenteRecursos;
        this.codec = new SLCodec();
        this.ontology = agente.getOntology();
        this.idProyectoAceptado = idProyecto;
    }

    @Override
    public void action() {

        try {
            if (agenteRecursos == null) {
                throw new NullPointerException("Agente recursos nulo");
            }

            ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
            msg.setProtocol(FIPANames.InteractionProtocol.FIPA_REQUEST);
            msg.addReceiver(agenteRecursos);
            msg.setLanguage(codec.getName());
            msg.setOntology(ontology.getName());

            Date respuesta = new Date(System.currentTimeMillis() + TIME_OUT);
            msg.setReplyByDate(respuesta);

            AsignarRecursos ar  = getRecursos();
            if ( ar == null ){
                throw new Exception("No hay proyectos activos para poder dar recursos.");
            }
            agente.addRecursosActivos(ar);
            agente.addIntentosRecursos(ar.getIdProyecto());

            Action ac = new Action(agente.getAID(), ar);

            contentManager.fillContent(msg,ac);
            agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Decision->Recursos] Envio de Asignación de recursos "+ar));
            agente.addBehaviour(new AsignacionRecursos(myAgent,msg,ar));

        } catch (OntologyException | Codec.CodecException e) {
            System.err.println("Error de ontología: recursosAsignar no cumple alguna de las condiciones.");
            e.printStackTrace();
        } catch (Exception e){

            System.out.println("Excepción captada en el método [EnvioAsigacionRecursos] \n" + e.getMessage());
        }
    }

    /**
     * Metodo que comprueba de todas las habilidades requeridas de una propuesta de proyecto que recursos pueden ser
     * necesarios para completar las tareas asociadas a él.
     * @param recursosEstimados List de Líneas de Desarrollo
     * @return List con todos los recursos necesarios
     */
    public static List obtenerRecursosNecesarios(List recursosEstimados) {
        List recursosNecesarios = new ArrayList(); // jade.util.leap.ArrayList de AsignacionRecurso

        for (int i = 0; i < recursosEstimados.size(); i++) {
            RecursoProyecto recursoProyecto = (RecursoProyecto) recursosEstimados.get(i);
            RecursoDesarrollo recurso = recursoProyecto.getTipoRecurso();

            // Buscar si ya hay una asignación para este recurso
            boolean yaAsignado = false;
            for (int j = 0; j < recursosNecesarios.size(); j++) {
                AsignacionRecurso ar = (AsignacionRecurso) recursosNecesarios.get(j);
                if (ar.getTipoRecurso().equals(recurso)) {
                    // Acumulamos cantidad y horas
                    ar.setCantidad(ar.getCantidad() + recursoProyecto.getCantidad());
                    yaAsignado = true;
                    break;
                }
            }

                    if (!yaAsignado) {
                        Random r= new Random();
                        AsignacionRecurso nueva = new AsignacionRecurso();
                        nueva.setIdTarea("");
                        nueva.setTipoRecurso(recurso);
                        nueva.setCantidad(r.nextInt(4)+1);
                        nueva.setFechaInicio(new Date());
                        nueva.setFechaFin(new Date(System.currentTimeMillis() + 3 * 60 * 1000));
                        recursosNecesarios.add(nueva);
                    }
            }
        return recursosNecesarios;
    }

    /**
     * Crea el AsignarRecurso obteniendo una propuesta de proyecto al azar que esté activa
     * Busca todos los recursos que necesite ese proyecto y los junta en el List recursosProyecto
     * @return
     */
    public AsignarRecursos creaAsignarRecurso() {

        proyecto = agente.getPropuestaActiva();
        if ( proyecto != null ){

            List recursosProyecto = obtenerRecursosNecesarios(proyecto.getRecursosEstimados());

            return new AsignarRecursos(proyecto.getIdProyecto(), recursosProyecto, proyecto.getPrioridad(), new Date(), "");
        }
        return null;
    }

    /**
     * Getter de un AsignarRecurso, si hay alguno que haya sido rechazado anteriormente se utiliza y comprueba
     * que no se haya intentado más de 3 veces, si se ha intentado se borra el asignarRecursos y su proyecto asociado
     * Además se busca que haya otra propuesta activa para crear el AsignarRecursos
     * @return
     */
    public AsignarRecursos getRecursos() {

        AsignarRecursos a = null;
        try {
            if (!agente.recursosRechazadosisEmpty()) {

                a = agente.getRecursosRechazados().peek();

                if (agente.getIntentosRecursos(a.getIdProyecto()) > 3) {
                    if ( !agente.deletePropuestaPorRecurso(a.getIdProyecto()) )
                        throw new Exception("No se puede eliminar el proyecto de un recurso no asignable");

                    agente.getRecursosRechazados().poll();
                    a = creaAsignarRecurso();
                } else {
                    a = agente.getRecursosRechazados().poll();
                }
            } else {
                a = creaAsignarRecurso();
            }
            return a;
        }
        catch (Exception e){
            e.getMessage();
        }
        return a;
    }

}
