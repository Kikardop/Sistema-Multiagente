package es.ujaen.ssmmaa.onto.elementos.Tareas.Propuesta_Proyectos;

import es.ujaen.ssmmaa.onto.Agentes.AgenteDecision;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerProyecto;
import es.ujaen.ssmmaa.onto.elementos.predicados.AceptacionProyecto;
import es.ujaen.ssmmaa.onto.elementos.predicados.RechazoProyecto;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.onto.OntologyException;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.proto.ProposeInitiator;

import java.util.Vector;

public class PropuestaProyectos extends ProposeInitiator {

    private ContentManager contentManager = myAgent.getContentManager();
    private AgenteDecision agente;
    private ProponerProyecto propuesta;

    public PropuestaProyectos(Agent a, ACLMessage msg, ProponerProyecto pp) {
        super(a, msg);
        this.agente = (AgenteDecision) myAgent;
        this.propuesta = pp;
    }

    /**
     * Acepta la propuesta el agente Coordinador
     * @param proposal
     */
    @Override
    protected void handleAcceptProposal(ACLMessage proposal) {

        System.out.println("El agente: " + agente.getName() + " ha recibido la aceptación del proyecto");
        try{
            AceptacionProyecto ap = (AceptacionProyecto) contentManager.extractContent(proposal);

            if ( ap == null ){
                System.out.println("El proyecto se rechaza debido a que la aceptación es nula.");
                agente.addPropuestaRechazada(propuesta.getIdProyecto());
                return;
            }

            System.out.println("La propuesta con id: " + ap.getIdProyecto() + " ha sido aceptada. ");
            agente.iniciaAsignacion(ap.getIdProyecto());

        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("Las ontologías no se corresponden en el [PropuestaProyectos]. ");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Rechaza la propuesta el agenteCoordinador
     * @param proposal
     */
    @Override
    protected void handleRejectProposal(ACLMessage proposal) {

        try {
            RechazoProyecto rp = (RechazoProyecto) contentManager.extractContent(proposal);

            if ( rp != null ) {

                System.out.println("La propuesta con id: " + rp.getIdProyecto() +
                        " ha sido rechazada por la razón: " + rp.getRazonPrincipal());
            }
            agente.addPropuestaRechazada(propuesta.getIdProyecto());
        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("Las ontologías no se corresponden en el [AsignacionRecursos]. ");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Metodo que se ejecuta cuando se acaba el tiempo
     * @param responses
     */
    @Override
    protected void handleAllResponses(Vector responses){

        if ( responses.isEmpty() ){
            System.out.println("Se ha acabado el tiempo para aceptar el proyecto. Eliminando la propuesta ...");

            // Se borra la propuesta del proyecto y se pone a la cola
            agente.addPropuestaRechazada(propuesta.getIdProyecto());
        }

        boolean aceptado = false;
        for (Object o : responses) {
            ACLMessage msg = (ACLMessage) o;
            if (msg.getPerformative() == ACLMessage.ACCEPT_PROPOSAL) {
                aceptado = true;
            }
        }
        if ( !aceptado ){
            agente.addPropuestaRechazada(propuesta.getIdProyecto());
        }
    }

    @Override
    protected void handleNotUnderstood(ACLMessage msg) {
        System.out.println("El agente " + msg.getSender().getLocalName() + " no entendió la propuesta.");
    }

}
