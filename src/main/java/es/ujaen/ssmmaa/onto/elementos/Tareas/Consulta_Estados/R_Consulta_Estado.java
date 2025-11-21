package es.ujaen.ssmmaa.onto.elementos.Tareas.Consulta_Estados;

import es.ujaen.ssmmaa.onto.Agentes.AgenteRecursos;
import es.ujaen.ssmmaa.onto.Agentes.AgenteTarea;
import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarRecursos;
import es.ujaen.ssmmaa.onto.elementos.acciones.ConsultarEstado;
import es.ujaen.ssmmaa.onto.elementos.acciones.SolicitarRecursos;
import es.ujaen.ssmmaa.onto.elementos.predicados.InfoEstadoTarea;
import es.ujaen.ssmmaa.onto.elementos.predicados.RechazoConsulta;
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
import jade.proto.AchieveREResponder;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;

public class R_Consulta_Estado extends AchieveREResponder {
    private final ContentManager contentManager;
    private final Codec codec;
    private final Ontology ontology;
    private final AgenteTarea agente;

    public R_Consulta_Estado(Agent a, MessageTemplate mt) {
        super(a, mt);
        this.agente = (AgenteTarea) a;
        this.contentManager = a.getContentManager();
        this.codec = new SLCodec();
        this.ontology = OntoGestionProyectos.getInstance();
        contentManager.registerLanguage(codec);
        contentManager.registerOntology(ontology);
    }

    @Override
    protected ACLMessage handleRequest(ACLMessage req) {
        ACLMessage reply = req.createReply();
        try {
            Object action = contentManager.extractContent(req);
            if ( !(action instanceof Action ac )) {
                throw new OntologyException("Lo que ha recibido el agenteTarea como propuesta de suscripción" +
                        " no es un Action");
            }
            Object posiblep = ac.getAction();
            if(posiblep instanceof ConsultarEstado consulta) {
                List<InfoEstadoTarea> info=new ArrayList<>();
                for(int i=0;i<consulta.getIdsTareas().size();i++){
                    InfoEstadoTarea inf=agente.actualizarInfo().get(consulta.getIdsTareas().get(i));
                    if(inf!=null)
                        info.add(inf);
                }

                if (!info.isEmpty()) {
                    for(InfoEstadoTarea inf: info){
                        reply.setPerformative(ACLMessage.INFORM);
                        reply.setProtocol(FIPANames.InteractionProtocol.FIPA_REQUEST);
                        contentManager.fillContent(reply, inf);
                    }
                } else {
                    RechazoConsulta rej = new RechazoConsulta(consulta.getIdConsulta(), new Date(),"La tarea no se ha empezado");
                    reply.setPerformative(ACLMessage.REFUSE);
                    contentManager.fillContent(reply, rej);
                }
            }
            else {
                reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                return reply;
            }
        } catch (Exception e) {
            System.err.println("Error en R_Consulta_Estado:");
            e.printStackTrace();
            reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);
        }
        return reply;
    }

}
