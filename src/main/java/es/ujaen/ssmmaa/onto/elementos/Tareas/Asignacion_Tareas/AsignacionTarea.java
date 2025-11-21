package es.ujaen.ssmmaa.onto.elementos.Tareas.Asignacion_Tareas;

import es.ujaen.ssmmaa.onto.Agentes.AgenteCoordinador;
import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Consulta_Estados.Consulta_Estado;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Consulta_Estados.Envio_Consulta_Estado;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Monitoreo_Proyectos.Envio_Suscripcion_Monitoreo;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import es.ujaen.ssmmaa.onto.elementos.predicados.AceptacionTarea;
import es.ujaen.ssmmaa.onto.elementos.predicados.RechazoTarea;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.core.AID;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.proto.ProposeInitiator;

import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

public class AsignacionTarea extends ProposeInitiator {

    AgenteCoordinador agente;
    ContentManager contentManager;
    Codec codec;
    Ontology ontologia;

    public AsignacionTarea(Agent agent, ACLMessage msg) {
        super(agent,msg);
        this.agente = (AgenteCoordinador) agent;
        this.codec = new SLCodec();
        this.contentManager = agente.getContentManager();
        this.ontologia = OntoGestionProyectos.getInstance();
    }

    @Override
    protected void handleAcceptProposal(ACLMessage msg) {

        try {
            AceptacionTarea a = (AceptacionTarea) contentManager.extractContent(msg);

            if (a != null) {
                // La tarea pasa a activa y se elimina de envio
                AID agenteTarea = msg.getSender();
                AsignarTarea at = agente.getTareasEnvio().get(a.getIdTarea());
                List<AsignarTarea> tareasActivas = agente.getTareasActivas().get(agenteTarea);
                if (tareasActivas == null) {
                    tareasActivas = new ArrayList<>();
                }
                tareasActivas.add(at);
                agente.getTareasActivas().put(agenteTarea,tareasActivas);
                agente.getTareasEnvio().remove(a.getIdTarea());

                // Se intenta suscribir al agente que la ha aceptado
                agente.addBehaviour(new Envio_Suscripcion_Monitoreo(agente, agenteTarea, at));
                System.out.println("El agente: " + msg.getSender().getName() + " puede hacer la tarea: " + a.getIdTarea());
            }

        } catch (Codec.CodecException | OntologyException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    protected void handleRejectProposal(ACLMessage msg) {

        try {
            RechazoTarea a = (RechazoTarea) contentManager.extractContent(msg);

            if ( a != null ) {
                System.out.println("El agente: " + msg.getSender().getName() + " no puede hacer la tarea: " + a.getIdTarea());
                agente.addTareaRestantes(agente.getTareasEnvio().get(a.getIdTarea()));
                agente.getTareasEnvio().remove(a.getIdTarea());
            }

        } catch (Codec.CodecException e) {
            throw new RuntimeException(e);
        } catch (OntologyException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    protected void handleAllResponses(Vector responses) {
        if (responses.isEmpty()) {
            System.out.println("No se recibió respuesta para la asignación de la tarea. Timeout.");
            // Reintentar, registrar como fallida, etc.
            return;
        }

        for (Object obj : responses) {
            ACLMessage msg = (ACLMessage) obj;

            try {
                switch (msg.getPerformative()) {
                    case ACLMessage.ACCEPT_PROPOSAL -> {
                        AceptacionTarea at = (AceptacionTarea) contentManager.extractContent(msg);
                        System.out.println("Tarea aceptada por: " + msg.getSender().getLocalName() +
                                ". ID tarea: " + at.getIdTarea());
                    }

                    case ACLMessage.REJECT_PROPOSAL -> {
                        RechazoTarea rt = (RechazoTarea) contentManager.extractContent(msg);
                        System.out.println("Tarea rechazada por: " + msg.getSender().getLocalName() +
                                ". Razón: " + rt.getRazonPrincipal());
                    }

                    default -> {
                        System.out.println("Respuesta inesperada: " + ACLMessage.getPerformative(msg.getPerformative()));
                    }
                }

            } catch (Exception e) {
                System.out.println("Error al procesar la respuesta de asignación:");
                e.printStackTrace();
            }
        }
    }

    @Override
    protected void handleNotUnderstood(ACLMessage msg) {
        System.out.println("El agente " + msg.getSender().getLocalName() +
                " no entendió la propuesta de tarea");
        //Aqui hay que buscar la tarea para no perderla y borrarla del mapa
        List<AsignarTarea> borrar = new ArrayList<>();
        for (AsignarTarea t : agente.getTareasEnvio().values()) {
            for (AsignarTarea t2 : agente.getTareasRestantes()) {
                if (!t.getIdTarea().equals(t2.getIdTarea())&&!borrar.contains(t)) {
                    borrar.add(t);
                }
            }
        }
        for (AsignarTarea t : borrar) {
            agente.getTareasRestantes().add(t);
            agente.getTareasEnvio().remove(t.getIdTarea());
        }

    }
}
