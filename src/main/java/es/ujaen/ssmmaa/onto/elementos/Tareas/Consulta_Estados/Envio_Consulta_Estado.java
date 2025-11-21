package es.ujaen.ssmmaa.onto.elementos.Tareas.Consulta_Estados;

import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import jade.core.behaviours.OneShotBehaviour;

import es.ujaen.ssmmaa.onto.Agentes.AgenteCoordinador;
import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.elementos.acciones.ConsultarEstado;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.util.leap.List;


import java.util.Date;
import java.util.UUID;


public class Envio_Consulta_Estado extends TickerBehaviour {
    private final AgenteCoordinador agente;
    private final AID agenteTarea;
    private final AsignarTarea tarea;
    Codec codec;
    ContentManager contentManager;
    Ontology ontology;
    private static final int TIME_OUT = 3000;

    public Envio_Consulta_Estado(Agent a,long period, AID agenteTarea, AsignarTarea tarea) {
        super(a,period);
        this.agente = (AgenteCoordinador) a;
        this.agenteTarea = agenteTarea;
        this.tarea = tarea;
        this.codec = new SLCodec();
        this.ontology = agente.getOntology();
        this.contentManager = agente.getContentManager();
    }

    @Override
    public void onTick() {
        if(tarea==null){
            return;
        }
        ACLMessage req = new ACLMessage(ACLMessage.REQUEST);
        req.addReceiver(agenteTarea);
        req.setProtocol(FIPANames.InteractionProtocol.FIPA_REQUEST);
        req.setLanguage(codec.getName());
        req.setOntology(ontology.getName());
        Date respuesta = new Date(System.currentTimeMillis() + TIME_OUT);
        req.setReplyByDate(respuesta);

        List idsTareas = new jade.util.leap.ArrayList();
        idsTareas.add(tarea.getIdTarea());
        ConsultarEstado consulta = new ConsultarEstado(UUID.randomUUID().toString(),tarea.getIdProyecto(),idsTareas);

        Action wrap = new Action(agente.getAID(), consulta);

        try {
            contentManager.fillContent(req, wrap);
            agente.addBehaviour(new Consulta_Estado(agente, req));
            System.out.println("▶ Enviada CONSULTAR_ESTADO de '" + tarea.getIdTarea() +
                    "' a " + agenteTarea.getLocalName());
        } catch (Exception e) {
            System.err.println("¡ERROR creando petición CONSULTAR_ESTADO!");
            e.printStackTrace();
        }
    }
}
