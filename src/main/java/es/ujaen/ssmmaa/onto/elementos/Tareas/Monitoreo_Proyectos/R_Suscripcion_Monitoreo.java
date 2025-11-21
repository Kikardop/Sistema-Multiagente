package es.ujaen.ssmmaa.onto.elementos.Tareas.Monitoreo_Proyectos;

import es.ujaen.ssmmaa.onto.Agentes.AgenteTarea;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.acciones.CancelacionSuscripcion;
import es.ujaen.ssmmaa.onto.elementos.acciones.SuscribirMonitoreo;
import es.ujaen.ssmmaa.onto.elementos.predicados.*;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.BeanOntologyException;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.SubscriptionResponder;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class R_Suscripcion_Monitoreo extends SubscriptionResponder {
    private ContentManager contentManager;
    private Codec codec;
    private Ontology ontology;
    private AgenteTarea agente;
    private AID agenteCoordinador;

    public R_Suscripcion_Monitoreo(Agent a, MessageTemplate mt) throws BeanOntologyException {
        super(a, mt);
        this.agente = (AgenteTarea) a;
        this.agenteCoordinador = agente.getAgenteCoordinador();
        this.contentManager = myAgent.getContentManager();
        codec = new SLCodec();
        ontology = agente.getOntology();
        contentManager.registerLanguage(codec);
        contentManager.registerOntology(ontology);
    }

    @Override
    protected ACLMessage handleSubscription(ACLMessage subscription) {
        ACLMessage reply = subscription.createReply();
        System.out.println("Se ha recibido la propuesta del proyecto");
        try {
            Object action = contentManager.extractContent(subscription);
            if ( !(action instanceof Action ac )) {
                throw new OntologyException("Lo que ha recibido el agenteTarea como propuesta de suscripción" +
                        " no es un Action");
            }
            Object posiblep = ac.getAction();
            if ( !(posiblep instanceof SuscribirMonitoreo sm)) {
                throw new OntologyException("El agentAction que ha recibido el agenteTarea no es SuscribirMonitoreo");
            }
            if(agenteCoordinador != null || agente.isSuscripcionActiva()) {
                reply.setPerformative(ACLMessage.REFUSE);
                RechazoSuscripcion rechazo = new RechazoSuscripcion(sm.getIdSuscripcion(), new Date(), Vocabulario.MotivoRechazoSuscripcion.LIMITE_SUSCRIPCIONES_ALCANZADO);
                contentManager.fillContent(reply, rechazo);
            }
            RechazoSuscripcion rs = comprobarSuscripcion(sm);

            if (!subscription.getOntology().equals(ontology.getName())) {
                reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                RechazoSuscripcion rechazo = new RechazoSuscripcion(sm.getIdSuscripcion(), new Date(), Vocabulario.MotivoRechazoSuscripcion.FORMATO_SOLICITUD_INVALIDO);
                contentManager.fillContent(reply, rechazo);

            } else if (rs != null) {
                System.out.println("El agente Tarea ha rechazado la propuesta.");
                reply.setPerformative(ACLMessage.REFUSE);
                contentManager.fillContent(reply, rs);

            }

            System.out.println("El agente Tarea ha aceptado la suscripcion.");
            reply.setPerformative(ACLMessage.AGREE);
            AceptacionSuscripcion as = new AceptacionSuscripcion(sm.getIdSuscripcion(), new Date());
            agente.setAgenteCoordinador(subscription.getSender());
            agente.setSuscripcionActiva(true);
            agente.setIdTareaSuscrita(sm.getIdProyecto());
            contentManager.fillContent(reply, as);
            agente.setCid(subscription.getConversationId());
            agente.setReplyWidth(subscription.getReplyWith());

        } catch (Codec.CodecException | OntologyException e) {
            reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);
            System.out.println("Las ontologías no se corresponden en el [R-Suscripcion]. ");
            e.printStackTrace();

        } catch (Exception e){
            e.printStackTrace();
        }
        return reply;
    }

    @Override
    protected ACLMessage handleCancel(ACLMessage cancel) {
        ACLMessage reply = cancel.createReply();
        System.out.println("Se ha recibido la cancelación de la suscripción.");
        try {
            Object action = contentManager.extractContent(cancel);
            if ( !(action instanceof Action ac )) {
                throw new OntologyException("Lo que ha recibido el agenteTarea como propuesta de suscripción" +
                        " no es un Action");
            }
            Object posiblep = ac.getAction();
            if ( !(posiblep instanceof CancelacionSuscripcion cs)) {
                throw new OntologyException("El agentAction que ha recibido el agenteTarea no es CancelacionSuscripcion");
            }
            agente.setAgenteCoordinador(null);
            agente.setSuscripcionActiva(false);
            // Confirmar cancelación
            reply.setPerformative(ACLMessage.INFORM);
            ConfirmacionCancelacion confirm = new ConfirmacionCancelacion(cs.getIdSuscripcion(), new Date(), "Suscripción cancelada.");
            contentManager.fillContent(reply, confirm);

        } catch (Codec.CodecException | OntologyException e) {
            reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);
            System.out.println("Las ontologías no se corresponden en el [R-Suscripcion]. ");
            e.printStackTrace();

        } catch (Exception e){
            e.printStackTrace();
        }
        return reply;
    }

    private RechazoSuscripcion comprobarSuscripcion(SuscribirMonitoreo sm) throws Exception {
        RechazoSuscripcion rechazo = null;
        if (agente.getTareasAgentes().isEmpty()){
            rechazo = new RechazoSuscripcion(sm.getIdSuscripcion(), new Date(), Vocabulario.MotivoRechazoSuscripcion.PROYECTO_NO_ACTIVO);
        }
        return rechazo;
    }
}

