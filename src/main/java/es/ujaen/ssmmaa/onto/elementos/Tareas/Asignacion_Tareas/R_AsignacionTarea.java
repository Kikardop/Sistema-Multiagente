package es.ujaen.ssmmaa.onto.elementos.Tareas.Asignacion_Tareas;

import es.ujaen.ssmmaa.onto.Agentes.AgenteTarea;
import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Mensajes_UI.TareaEnviarMensajeInterfaz;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Solicitud_Recursos.EnvioSolicitudRecursos;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import es.ujaen.ssmmaa.onto.elementos.predicados.AceptacionTarea;
import es.ujaen.ssmmaa.onto.elementos.predicados.RechazoTarea;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.ProposeResponder;

import java.util.Date;

public class R_AsignacionTarea extends ProposeResponder {

    AgenteTarea agente;
    ContentManager contentManager;
    Ontology ontology;
    Codec codec;

    public R_AsignacionTarea(Agent a, MessageTemplate tp) {
        super(a, tp);
        this.codec = new SLCodec();
        this.agente = (AgenteTarea) a;
        this.ontology = OntoGestionProyectos.getInstance();
        contentManager = agente.getContentManager();
    }

    @Override
    protected ACLMessage prepareResponse(ACLMessage request) {

        if (request == null) return null;

        ACLMessage response = request.createReply();

        try {
            Object contenido = contentManager.extractContent(request);

            if (!(contenido instanceof Action ac)) {
                System.out.println("Contenido no es una acción válida. [R_AsignacionTarea]");
                response.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                return response;
            }

            Object accion = ac.getAction();
            if (!(accion instanceof AsignarTarea at)) {
                System.out.println("Acción no es una AsignarTarea válida. [R_AsignacionTarea]");
                response.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                return response;
            }

            // Validar semánticamente si el agente puede hacer la tarea
            RechazoTarea rechazo = agente.esCapaz(at);

            if (rechazo == null) {
                System.out.println("El agente " + agente.getLocalName() + " puede realizar la tarea.");
                response.setPerformative(ACLMessage.ACCEPT_PROPOSAL);
                agente.addTarea(at);
                agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Tarea->Coordinador]: Propuesta de Tarea aceptada: "+at));
                agente.addBehaviour(new TareaEnviarMensajeInterfaz(at));
                AceptacionTarea aceptacionTarea = new AceptacionTarea(at.getIdTarea(),new Date(),at.getFechaInicio(),at.getFechaFin());
                agente.addBehaviour(new TareaEnviarMensajeInterfaz(aceptacionTarea));
                String s = at.getHabilidadesRequeridas().toString();
                agente.addBehaviour(new TareaEnviarMensajeInterfaz("[ID-AgenteTarea]: "+agente.getLocalName()+" [ID-Proyecto]: "+at.getIdProyecto()+s));
                agente.addBehaviour(new EnvioSolicitudRecursos(agente,at));
                contentManager.fillContent(response, aceptacionTarea);
            } else {
                System.out.println("El agente " + agente.getLocalName() + " NO puede realizar la tarea. Razón: " + rechazo.getRazonPrincipal());
                response.setPerformative(ACLMessage.REJECT_PROPOSAL);
                agente.pasaTarea(at);
                contentManager.fillContent(response, rechazo);
                agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Tarea->Coordinador]: Propuesta de Tarea rechazada: "+rechazo));
            }

        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("Error de codec/ontología en [R_AsignacionTarea]:");
            e.printStackTrace();
            response.setPerformative(ACLMessage.NOT_UNDERSTOOD);
        } catch (Exception e) {
            System.out.println("Error inesperado en [R_AsignacionTarea]:");
            e.printStackTrace();
            response.setPerformative(ACLMessage.FAILURE);
        }

        return response;
    }
}
