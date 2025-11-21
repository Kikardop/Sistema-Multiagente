package es.ujaen.ssmmaa.onto.elementos.Tareas.Monitoreo_Proyectos;

import es.ujaen.ssmmaa.onto.Agentes.AgenteCoordinador;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import es.ujaen.ssmmaa.onto.elementos.acciones.SuscribirMonitoreo;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;

import java.util.UUID;

public class Envio_Suscripcion_Monitoreo extends OneShotBehaviour {
    private AID agenteTarea;
    private AgenteCoordinador agente;
    private ContentManager contentManager;
    private Codec codec;
    private Ontology ontology;
    private AsignarTarea at;


    public Envio_Suscripcion_Monitoreo(Agent a, AID agenteTarea, AsignarTarea at) {
        super(a);
        this.agente = (AgenteCoordinador) a;
        this.agenteTarea = agenteTarea;
        this.contentManager = myAgent.getContentManager();
        codec = new SLCodec();
        ontology = agente.getOntology();
        this.at = at;
    }

    @Override
    public void action() {

        ACLMessage sub = new ACLMessage(ACLMessage.SUBSCRIBE);
        sub.addReceiver(agenteTarea);
        sub.setProtocol(FIPANames.InteractionProtocol.FIPA_SUBSCRIBE);
        sub.setLanguage(codec.getName());
        sub.setOntology(ontology.getName());

        SuscribirMonitoreo sus = new SuscribirMonitoreo(UUID.randomUUID().toString(), at.getIdProyecto());
        Action wrapper = new Action(agenteTarea, sus);
        System.out.println("Enviada Propuesta Suscripcion Monitoreo");
        try {
            contentManager.fillContent(sub, wrapper);
            myAgent.addBehaviour(new Suscripcion_Monitoreo(myAgent, sub, at));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
