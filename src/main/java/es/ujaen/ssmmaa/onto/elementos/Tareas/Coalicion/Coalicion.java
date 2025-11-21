package es.ujaen.ssmmaa.onto.elementos.Tareas.Coalicion;

import es.ujaen.ssmmaa.onto.Agentes.AgenteCoordinador;
import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Consulta_Estados.Envio_Consulta_Estado;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Monitoreo_Proyectos.Envio_Suscripcion_Monitoreo;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerCoalicion;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerProyecto;
import es.ujaen.ssmmaa.onto.elementos.predicados.*;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.proto.ContractNetInitiator;
import jade.util.leap.ArrayList;
import jade.util.leap.List;

import java.util.Date;
import java.util.Vector;

public class Coalicion extends ContractNetInitiator {

    private AgenteCoordinador agente;
    private ContentManager contentManager;
    private SLCodec codec;
    private Ontology ontology;
    private ProponerProyecto proyecto;

    public Coalicion (Agent a, ACLMessage msg, ProponerProyecto pp) {
        super(a, msg);
        this.agente =  (AgenteCoordinador) a;
        this.contentManager = agente.getContentManager();
        this.codec = new SLCodec();
        this.ontology = OntoGestionProyectos.getInstance();
        contentManager.registerLanguage(codec);
        contentManager.registerOntology(ontology);
        this.proyecto = pp;
    }

    @Override
    protected void handlePropose(ACLMessage propose, Vector aceptados){

        System.out.println("[Coalicion] Ha aceptado la propuesta: " + propose.getSender().getLocalName());
    }

    @Override
    protected void handleRefuse(ACLMessage propose){
        ProponerCoalicion pc=agente.getCoalicionMap().get(proyecto.getIdProyecto());
        if(pc!=null) {
            agente.getCoalicionMap().remove(proyecto.getIdProyecto());
            agente.crearAsignaTarea(proyecto);
        }
        System.out.println("[Coalicion] Ha rechazado la propuesta: " + propose.getSender().getLocalName());
    }

    @Override
    protected void handleFailure(ACLMessage failure) {
        ProponerCoalicion pc=agente.getCoalicionMap().get(proyecto.getIdProyecto());
        if(pc!=null) {
            agente.getCoalicionMap().remove(proyecto.getIdProyecto());
            agente.crearAsignaTarea(proyecto);
        }
        System.out.println("Falló la tarea en " + failure.getSender().getLocalName());
    }


    @Override
    protected void handleInform(ACLMessage inform) {

        try {

            Object obj = contentManager.extractContent(inform);

            if ( obj instanceof ConfirmacionParticipacion ) {
                ProponerCoalicion pc = agente.getCoalicionMap().get(proyecto.getIdProyecto());
                AsignarTarea tarea= new AsignarTarea(pc.getIdCoalicion(),pc.getIdProyecto(),pc.getHabilidadesRequeridas()
                        ,pc.getFechaInicio(),pc.getFechaFin(),pc.getPrioridad());
                java.util.List<AsignarTarea> tareas = agente.getTareasActivas().get(inform.getSender());
                if (tareas == null) {
                    tareas = new java.util.ArrayList<>();
                }
                tareas.add(tarea);
                agente.getTareasActivas().put(inform.getSender(),tareas);
                System.out.println( " Confirmación de Participacion del agente : " + inform.getSender());
                //se intenta suscribir al agente para el monitoreo
                agente.addBehaviour(new Envio_Suscripcion_Monitoreo(agente, inform.getSender(),tarea));
            }
            if ( obj instanceof ReservaRecursosConfirmada rr){
                System.out.println(" Reserva de los recursos confirmada");
            }
            if ( obj instanceof RegistroCoalicionConfirmado rcc) {
                System.out.println(" Registro de la coalicion confirmada");
            }

        }catch (Codec.CodecException | OntologyException e) {
            System.out.println("[ERROR] Fallo al manejar las ontologías: " + e.getMessage());
            e.printStackTrace();

        } catch (Exception e) {
            System.out.println("[ERROR] Excepción inesperada: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    protected void handleAllResponses(Vector responses, Vector acceptances) {
        if (responses.isEmpty()) {
            System.out.println("Nadie respondió a la propuesta...");
            agente.getCoalicionMap().remove(proyecto.getIdProyecto());
            agente.crearAsignaTarea(proyecto);
            return;
        }

        boolean todosProponen = true;
        List proposes = new ArrayList(); // Lista cruda

        // Verificamos si todos los mensajes son PROPOSE
        for (Object o : responses) {
            ACLMessage msg = (ACLMessage) o;
            if (msg.getPerformative() == ACLMessage.PROPOSE) {
                proposes.add(msg);
            } else {
                todosProponen = false;
                break;
            }
        }

        for (Object o : responses) {
            ACLMessage msg = (ACLMessage) o;
            ACLMessage reply = msg.createReply();

            try {
                Object obj = contentManager.extractContent(msg);

                if (todosProponen && msg.getPerformative() == ACLMessage.PROPOSE) {
                    reply.setPerformative(ACLMessage.ACCEPT_PROPOSAL);

                    ConfirmacionCoalicion confirmacion = creaConfirmacion(obj, responses);
                    if (confirmacion == null)
                        throw new OntologyException("Error en el tipo de mensaje recibido en la [Coalición] por parte de: " + msg.getSender().getLocalName());

                    contentManager.fillContent(reply, confirmacion);
                    acceptances.add(reply);

                } else {
                    reply.setPerformative(ACLMessage.REJECT_PROPOSAL);
                    ProponerCoalicion pc=agente.getCoalicionMap().get(proyecto.getIdProyecto());
                    if(pc!=null) {
                        agente.getCoalicionMap().remove(proyecto.getIdProyecto());
                        agente.crearAsignaTarea(proyecto);
                    }
                    CancelacionCoalicion cancelacion = creaCancelacion(obj, responses);
                    if (cancelacion == null)
                        throw new OntologyException("Error en el tipo de mensaje recibido en la [Coalición] por parte de: " + msg.getSender().getLocalName());

                    contentManager.fillContent(reply, cancelacion);
                    acceptances.add(reply);
                }

            } catch (Codec.CodecException | OntologyException e) {
                System.out.println("[ERROR] Fallo al manejar las ontologías: " + e.getMessage());
                e.printStackTrace();
            } catch (Exception e) {
                System.out.println("[ERROR] Excepción inesperada: " + e.getMessage());
                e.printStackTrace();
            }
        }

        if (!todosProponen) {

            System.out.println("Algún agente rechazó la propuesta. Se cancela la coalición.");
            ProponerCoalicion pc=agente.getCoalicionMap().get(proyecto.getIdProyecto());
            if(pc!=null) {
                agente.getCoalicionMap().remove(proyecto.getIdProyecto());
                agente.crearAsignaTarea(proyecto);
            }
        }
    }


    public List buscaParticipantes(Vector responses){

        List participantes = new ArrayList();
        for ( int i = 0; i < responses.size(); i++ ) {

            ACLMessage msg = (ACLMessage) responses.get(i);
            participantes.add(msg.getSender().getLocalName());
        }

        return participantes;
    }

    public ConfirmacionCoalicion creaConfirmacion(Object ob, Vector responses) {

        List participantes = buscaParticipantes(responses);
        if (ob instanceof RespuestaParticipacion rp) {
            return new ConfirmacionCoalicion(rp.getIdCoalicion(),
                    new Date(), new Date(System.currentTimeMillis() + 5), new Date(System.currentTimeMillis() + 10), participantes);
        }
        if ( ob instanceof DisponibilidadRecursos dr) {
            return new ConfirmacionCoalicion(dr.getIdCoalicion(),
                    new Date(), new Date(System.currentTimeMillis() + 5), new Date(System.currentTimeMillis() + 10), participantes);
        }
        if ( ob instanceof AprobacionCoalicion ac) {
            return new ConfirmacionCoalicion(ac.getIdCoalicion(),
                    new Date(), new Date(System.currentTimeMillis() + 5), new Date(System.currentTimeMillis() + 10), participantes);
        }
        return null;
    }

    public CancelacionCoalicion creaCancelacion(Object ob, Vector responses) {

        List participantes = buscaParticipantes(responses);
        if (ob instanceof RechazoCoalicion rp) {

            System.out.println("[Coalicion] Propuesta: " + rp.getIdCoalicion() + " rechazada del Agente: " + rp.getIdAgente());
            return new CancelacionCoalicion(rp.getIdCoalicion(),new Date(), rp.getRazonPrincipal());
        }
        if (ob instanceof RechazoAsignacionRecursos dr) {

            System.out.println("[Coalicion] Propuesta: " + dr.getIdSolicitud() + " rechazada del Agente Recursos ");
            return new CancelacionCoalicion(dr.getIdSolicitud(),new Date(), dr.getRazonPrincipal().toString());
        }
        if (ob instanceof RespuestaParticipacion rp) {
            return new CancelacionCoalicion(rp.getIdCoalicion(),
                    new Date(), Vocabulario.RazonRechazo.DEPENDENCIAS_NO_CUMPLIDAS.toString());
        }
        if ( ob instanceof DisponibilidadRecursos dr) {
            return new CancelacionCoalicion(dr.getIdCoalicion(),
                    new Date(), Vocabulario.RazonRechazo.DEPENDENCIAS_NO_CUMPLIDAS.toString());
        }
        if ( ob instanceof AprobacionCoalicion ac) {
            return new CancelacionCoalicion(ac.getIdCoalicion(),
                    new Date(), Vocabulario.RazonRechazo.DEPENDENCIAS_NO_CUMPLIDAS.toString());
        }
        return null;
    }
}
