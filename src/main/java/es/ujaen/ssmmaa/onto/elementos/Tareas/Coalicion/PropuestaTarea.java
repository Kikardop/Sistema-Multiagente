package es.ujaen.ssmmaa.onto.elementos.Tareas.Coalicion;

import es.ujaen.ssmmaa.onto.Agentes.AgenteTarea;
import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Solicitud_Recursos.EnvioSolicitudRecursos;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerCoalicion;
import es.ujaen.ssmmaa.onto.elementos.predicados.*;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.ContractNetResponder;
import jade.util.leap.List;

import java.util.ArrayList;
import java.util.Date;

public class PropuestaTarea extends ContractNetResponder {

    private AgenteTarea agente;
    private ContentManager contentManager;
    private Codec codec;
    private Ontology ontology;
    private AsignarTarea tarea;

    public PropuestaTarea(Agent a, MessageTemplate mt) {
        super(a, mt);
        agente =  (AgenteTarea) a;
        codec = new SLCodec();
        contentManager = agente.getContentManager();
        ontology = OntoGestionProyectos.getInstance();
    }

    @Override
    protected ACLMessage handleAcceptProposal(ACLMessage cfp, ACLMessage propose, ACLMessage accept) {

        ACLMessage reply = cfp.createReply();
        try{

            Object obj = contentManager.extractContent(accept);
            Object coalicion = contentManager.extractContent(cfp);

            if ( obj instanceof ConfirmacionCoalicion cc){
                System.out.println("[AgenteTarea] - La coalición se ha confirmado por parte del agente: "
                        + accept.getSender().getLocalName());

                reply.setPerformative(ACLMessage.INFORM);
                java.util.List<AID> agentes = buscarAgentesDesarrollo(cc.getParticipantesConfirmados());
                agente.getCoalicion().put(cc.getIdCoalicion(),agentes);
                agente.addTarea(tarea);
                agente.addBehaviour(new EnvioSolicitudRecursos(agente,tarea));
                contentManager.fillContent(reply,creaParticipacion(cc));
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
    protected ACLMessage handleCfp(ACLMessage cfp){

        contentManager.registerOntology(ontology);
        contentManager.registerLanguage(codec);

        System.out.println("[AgenteTarea] CFP recibido de " + cfp.getSender().getLocalName());

        ACLMessage reply = cfp.createReply();

        try {

            Object obj = contentManager.extractContent(cfp);
            RechazoCoalicion rechazo = null;

            if ( obj instanceof Action action  && action.getAction() instanceof ProponerCoalicion pc) {
                rechazo = agente.puedeCoalicion(pc);

                if (rechazo != null) {
                    reply.setPerformative(ACLMessage.REFUSE);
                    contentManager.fillContent(reply, rechazo);
                    System.out.println("Se ha rechazo la propuesta de coalición desde el agenteTarea." + agente.getLocalName());
                }
                else {
                    reply.setPerformative(ACLMessage.PROPOSE);
                    tarea= new AsignarTarea(pc.getIdCoalicion(),pc.getIdProyecto(),pc.getHabilidadesRequeridas()
                            ,pc.getFechaInicio(),pc.getFechaFin(),pc.getPrioridad());
                    RespuestaParticipacion rp = new RespuestaParticipacion
                            (pc.getIdCoalicion(),agente.getLocalName(),
                                    pc.getHabilidadesRequeridas(), 0,new Date(),new Date(System.currentTimeMillis() + 4000));
                    System.out.println("Se ha aceptado la propuesta de coalición desde el agenteTarea." + agente.getLocalName());
                    contentManager.fillContent(reply, rp);
                }
            }
            else{ throw new OntologyException("[PROPUESTA TAREA] -- Agente: " + agente.getLocalName() +  " objetos no" +
                    "corresponden."); }

        }  catch (Codec.CodecException | OntologyException e) {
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

    public ConfirmacionParticipacion creaParticipacion(ConfirmacionCoalicion confirmacion){

        return new  ConfirmacionParticipacion(confirmacion.getIdCoalicion(),agente.getLocalName(),new Date());
    }
    public java.util.List<AID> buscarAgentesDesarrollo(List participantesConfirmados) {
        try {
            // Plantilla de búsqueda
            DFAgentDescription template = new DFAgentDescription();
            ServiceDescription sd = new ServiceDescription();
            sd.setType(Vocabulario.TIPO_SERVICIO);
            // Aquí usamos el nombre concreto del servicio Desarrollo
            sd.setName(Vocabulario.NombreServicio.DESARROLLO.name());
            template.addServices(sd);

            // Ejecuta la búsqueda en el DF
            DFAgentDescription[] results = DFService.search(agente, template);

            // Extrae los AID
            AID[] agentes = new AID[results.length];
            for (int i = 0; i < results.length; i++) {
                agentes[i] = results[i].getName();
            }
            java.util.List<AID> agentesConfirmados = new java.util.ArrayList<>();
            for(int i=0;i<agentes.length;i++){
                for(int j=0;j<participantesConfirmados.size();j++){
                    if(agente.getLocalName().equals(participantesConfirmados.get(j)) && agentes[i].getLocalName().equals(participantesConfirmados.get(j))){
                        agentesConfirmados.add(agentes[i]);
                        break;
                    }
                }
            }
            return agentesConfirmados;

        } catch (FIPAException fe) {
            fe.printStackTrace();
            return new ArrayList<>();
        }
    }

}
