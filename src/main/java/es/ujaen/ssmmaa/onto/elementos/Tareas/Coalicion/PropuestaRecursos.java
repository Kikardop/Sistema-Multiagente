package es.ujaen.ssmmaa.onto.elementos.Tareas.Coalicion;

import es.ujaen.ssmmaa.onto.Agentes.AgenteRecursos;
import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.elementos.Tareas.R_Recursos;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerCoalicion;
import es.ujaen.ssmmaa.onto.elementos.conceptos.Recurso;
import es.ujaen.ssmmaa.onto.elementos.conceptos.RecursoEntregado;
import es.ujaen.ssmmaa.onto.elementos.predicados.*;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.Agent;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.ContractNetResponder;
import jade.util.leap.ArrayList;
import jade.util.leap.List;

import java.util.Date;

public class PropuestaRecursos extends ContractNetResponder {

    private AgenteRecursos agente;
    private ContentManager contentManager;
    private Codec codec;
    private Ontology ontology;

    public PropuestaRecursos(Agent a, MessageTemplate mt){
        super(a,mt);
        agente = (AgenteRecursos) a;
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
                    contentManager.fillContent(reply,creaReservaRecursos(cc));

                    MessageTemplate plantilla = MessageTemplate.and(
                            MessageTemplate.MatchPerformative(ACLMessage.REQUEST),
                            MessageTemplate.MatchProtocol(FIPANames.InteractionProtocol.FIPA_REQUEST)
                    );
                    agente.addBehaviour( new R_Recursos(agente,plantilla));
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


        try {

            Object obj = contentManager.extractContent(cfp);
            RechazoAsignacionRecursos rechazo = null;

            if ( obj instanceof Action action  && action.getAction() instanceof ProponerCoalicion pc) {

                rechazo = agente.puedeCoalicion(pc);

                if ( rechazo != null ) {

                    reply.setPerformative(ACLMessage.REFUSE);
                    contentManager.fillContent(reply,rechazo);
                    System.out.println("Se ha rechazado la  propuesta de coalicion por parte del agente: " + agente.getLocalName());
                }
                else {
                    reply.setPerformative(ACLMessage.PROPOSE);
                    //agente
                    List lista = getCoalicion(pc.getIdProyecto());
                    DisponibilidadRecursos dr = new  DisponibilidadRecursos(pc.getIdCoalicion(),new Date(),lista, new Date( System.currentTimeMillis() + 10000) );
                    System.out.println("Se ha aceptado la propuesta de coalición desde el agente: " + agente.getLocalName());
                    contentManager.fillContent(reply,dr);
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

    public List getCoalicion(String idProyecto){

        List lista = new ArrayList();

        java.util.List<Recurso> recursos = agente.getRecursosProyecto().get(idProyecto);

        for ( int i = 0; i < recursos.size(); i++ ) {

            lista.add(new RecursoEntregado(recursos.get(i).getTipoRecurso(),1,new Date(), new Date(System.currentTimeMillis() + 10000)));
        }
        return lista;
    }

    public ReservaRecursosConfirmada creaReservaRecursos(ConfirmacionCoalicion cc){

        return new ReservaRecursosConfirmada(cc.getIdCoalicion(),new Date());
    }
}
