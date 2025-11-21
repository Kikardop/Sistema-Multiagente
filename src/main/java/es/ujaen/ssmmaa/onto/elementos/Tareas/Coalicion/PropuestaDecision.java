package es.ujaen.ssmmaa.onto.elementos.Tareas.Coalicion;

import es.ujaen.ssmmaa.onto.Agentes.AgenteDecision;
import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerCoalicion;
import es.ujaen.ssmmaa.onto.elementos.predicados.*;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.ContractNetResponder;

import java.util.Date;
import java.util.Random;

public class PropuestaDecision extends ContractNetResponder {

    private AgenteDecision agente;
    private ContentManager contentManager;
    private Codec codec;
    private Ontology ontology;

    public PropuestaDecision(Agent a, MessageTemplate mt){

        super(a,mt);
        agente = (AgenteDecision) a;
        contentManager = agente.getContentManager();
        ontology = OntoGestionProyectos.getInstance();
        codec = new SLCodec();
    }


    @Override
    protected ACLMessage handleAcceptProposal(ACLMessage cfp, ACLMessage propose, ACLMessage accept) {

        ACLMessage reply = cfp.createReply();
        try{

            Object obj = contentManager.extractContent(accept);

            if ( obj instanceof ConfirmacionCoalicion cc){
                System.out.println("[AgenteRecursos] - La coalición se ha confirmado por parte del agente: "
                        + accept.getSender().getLocalName());

                reply.setPerformative(ACLMessage.INFORM);
                RegistroCoalicionConfirmado registro = new  RegistroCoalicionConfirmado(cc.getIdCoalicion(),new Date());
                contentManager.fillContent(reply,registro);

            }

        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("[ERROR] Fallo al manejar las ontologías: " + e.getMessage());
            e.printStackTrace();
            reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);

        } catch (Exception e) {
            System.out.println("[ERROR] Excepción inesperada: " + e.getMessage());
            e.printStackTrace();
            reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);
        }
        return reply;
    }


    @Override
    protected void handleRejectProposal(ACLMessage cfp, ACLMessage propose, ACLMessage reject) {

        try{

            Object obj = contentManager.extractContent(reject);

            if ( obj instanceof CancelacionCoalicion cc){
                System.out.println("[AgenteRecursos] - La coalición se ha cancelado por parte del agente: "
                        + reject.getSender().getLocalName());
            }

        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("[ERROR] Fallo al manejar las ontologías: " + e.getMessage());
            e.printStackTrace();

        } catch (Exception e) {
            System.out.println("[ERROR] Excepción inesperada: " + e.getMessage());
            e.printStackTrace();
        }
    }


    @Override
    public ACLMessage handleCfp(ACLMessage cfp){

        contentManager.registerOntology(ontology);
        contentManager.registerLanguage(codec);

        System.out.println("[AgenteRecursos] CFP recibido de " + cfp.getSender().getLocalName());

        ACLMessage reply = cfp.createReply();
        Random rand  = new Random();

        int random = rand.nextInt(0,10);

        try {

            Object obj = contentManager.extractContent(cfp);

            if ( obj instanceof Action action  && action.getAction() instanceof ProponerCoalicion pc) {

                if ( random > 5 ) {

                    RechazoCoalicion rechazo = new  RechazoCoalicion(pc.getIdCoalicion(),agente.getAID().getLocalName(),new Date(), Vocabulario.RazonRechazo.INVIABILIDAD_TECNICA.toString());
                    reply.setPerformative(ACLMessage.REFUSE);
                    contentManager.fillContent(reply,rechazo);
                    System.out.println("Se ha rechazado la  propuesta de coalicion por parte del agente: " + agente.getLocalName());
                }
                else {
                    reply.setPerformative(ACLMessage.PROPOSE);
                    //agente
                    AprobacionCoalicion aprobacion = new AprobacionCoalicion(pc.getIdCoalicion(), new Date(), new Date(System.currentTimeMillis() + 5000));
                    System.out.println("Se ha aceptado la propuesta de coalición desde el agente: " + agente.getLocalName());
                    contentManager.fillContent(reply,aprobacion);
                }
            }

        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("[ERROR] Fallo al manejar las ontologías: " + e.getMessage());
            e.printStackTrace();
            reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);

        } catch (Exception e) {
            System.out.println("[ERROR] Excepción inesperada: " + e.getMessage());
            e.printStackTrace();
            reply.setPerformative(ACLMessage.FAILURE);
        }
        return reply;
    }
}
