package es.ujaen.ssmmaa.onto.elementos.Tareas.Monitoreo_Proyectos;

import es.ujaen.ssmmaa.onto.Agentes.AgenteCoordinador;
import es.ujaen.ssmmaa.onto.elementos.acciones.CancelacionSuscripcion;
import es.ujaen.ssmmaa.onto.elementos.acciones.SuscribirMonitoreo;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;

import java.util.UUID;

public class Envio_Cancelar_Suscripcion_Monitoreo extends OneShotBehaviour {
    private AID agenteTarea;
    private AgenteCoordinador agente;
    private ContentManager contentManager;
    private Codec codec;
    private Ontology ontology;

    public Envio_Cancelar_Suscripcion_Monitoreo(Agent a, AID agenteTarea) {
        super(a);
        this.agente = (AgenteCoordinador) a;
        this.agenteTarea = agenteTarea;
        this.contentManager = myAgent.getContentManager();
        codec = new SLCodec();
        ontology = agente.getOntology();
    }

    @Override
    public void action() {
        ACLMessage sub = new ACLMessage(ACLMessage.CANCEL);
        sub.addReceiver(agenteTarea);
        sub.setProtocol(FIPANames.InteractionProtocol.FIPA_SUBSCRIBE);
        sub.setLanguage(codec.getName());
        sub.setOntology(ontology.getName());

        CancelacionSuscripcion sus = new CancelacionSuscripcion(UUID.randomUUID().toString());
        try {
            contentManager.fillContent(sub, sus);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
