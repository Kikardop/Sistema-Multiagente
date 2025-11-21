package es.ujaen.ssmmaa.onto.elementos.Tareas.Monitoreo_Proyectos;


import es.ujaen.ssmmaa.onto.Agentes.AgenteTarea;
import es.ujaen.ssmmaa.onto.elementos.predicados.InfoEstadoTarea;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;



public class Monitoreo_Proyecto extends OneShotBehaviour {
    private AID agenteCoordinador;
    private AgenteTarea agente;
    private ContentManager contentManager;
    private Codec codec;
    private Ontology ontology;
    private String idTarea;

    public Monitoreo_Proyecto(Agent a, String idTarea) {
        super(a);
        this.agente = (AgenteTarea) a;
        this.idTarea = idTarea;
        this.agenteCoordinador = agente.getAgenteCoordinador();
        this.contentManager = myAgent.getContentManager();
        codec = new SLCodec();
        ontology = agente.getOntology();
    }

    @Override
    public void action() {

        if (agenteCoordinador == null) return;
        ACLMessage inform = new ACLMessage(ACLMessage.INFORM);
        inform.addReceiver(agenteCoordinador);
        inform.setProtocol(FIPANames.InteractionProtocol.FIPA_SUBSCRIBE);
        inform.setLanguage(codec.getName());
        inform.setOntology(ontology.getName());
        inform.setConversationId(agente.getCid());
        inform.setInReplyTo(agente.getReplyWidth());
        InfoEstadoTarea nuevo = agente.actualizarInfo().get(idTarea);

        try {
            contentManager.fillContent(inform, nuevo);
            agente.send(inform);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}