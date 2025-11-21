package es.ujaen.ssmmaa.onto.elementos.Tareas.Asignacion_Tareas;

import es.ujaen.ssmmaa.onto.Agentes.AgenteCoordinador;
import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Mensajes_UI.TareaEnviarMensajeInterfaz;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerProyecto;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.util.leap.ArrayList;
import jade.util.leap.List;

import java.util.Date;
import java.util.Random;
import java.util.UUID;

public class EnvioAsignaTarea extends TickerBehaviour {

    AgenteCoordinador agente;
    AID agenteTarea;
    ContentManager contentManager;
    Codec codec;
    Ontology ontology;

    private static final int TIME_OUT = 3000;

    public EnvioAsignaTarea(Agent a, long period) {
        super(a, period);
        this.agente = (AgenteCoordinador) a;
        this.codec = new SLCodec();
        this.contentManager = agente.getContentManager();
        ontology = OntoGestionProyectos.getInstance();
    }

    @Override
    public void onTick() {

        try {
            AsignarTarea at = agente.sacarTareaRestante();
            if(at == null) return;
            agente.getTareasEnvio().put(at.getIdTarea(),at);
            ACLMessage msg = new ACLMessage(ACLMessage.PROPOSE);
            Date respuesta = new Date(System.currentTimeMillis() + TIME_OUT);

            msg.setReplyByDate(respuesta);
            msg.setProtocol(FIPANames.InteractionProtocol.FIPA_PROPOSE);

            msg.setLanguage(codec.getName());
            msg.setOntology(ontology.getName());

            // Se busca un agente del tipo tarea al azar entre los que hayan
            agenteTarea = agente.buscaAgentePorNombreServicio(Vocabulario.NombreServicio.DESARROLLO.name());
            msg.addReceiver(agenteTarea);

            if ( agenteTarea == null ){

                System.out.println("No se puede enviar el servicio del agente Tarea porque no se encuentra..");
                return;
            }

            Action ac = new Action(agente.getAID(), at);
            // Se saca la primera tarea Restante
            contentManager.fillContent(msg, ac); // Se saca la primera y se manda al primer agente
            agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Coordinador->Tarea]: Propuesta de Tarea enviada: "+at));
            agente.addBehaviour(new AsignacionTarea(agente, msg));

        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("Error en la ontología en el [EnvioAsignaTarea]: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }
}
