// SolicitudRecursos.java
package es.ujaen.ssmmaa.onto.elementos.Tareas.Solicitud_Recursos;

import es.ujaen.ssmmaa.onto.Agentes.AgenteTarea;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Trabajar_Tarea;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.content.onto.BeanOntologyException;
import jade.proto.AchieveREInitiator;
import jade.domain.FIPANames;

import java.util.Iterator;
import java.util.Vector;

import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.elementos.acciones.SolicitarRecursos;
import es.ujaen.ssmmaa.onto.elementos.predicados.AceptacionPreliminar;
import es.ujaen.ssmmaa.onto.elementos.predicados.RechazoAsignacionRecursos;
import es.ujaen.ssmmaa.onto.elementos.predicados.RecursoAsignado;
import es.ujaen.ssmmaa.onto.elementos.predicados.ErrorAsignacion;
import es.ujaen.ssmmaa.onto.Agentes.AgenteRecursos;

public class SolicitudRecursos extends AchieveREInitiator {

    private final ContentManager contentManager;
    private final Codec codec;
    private final Ontology ontology;
    private AgenteTarea agente;
    private AsignarTarea asignarTarea;

    public SolicitudRecursos(Agent a, ACLMessage msg, AsignarTarea at) throws BeanOntologyException {
        super(a, msg);
        this.agente = (AgenteTarea) a;
        this.contentManager = a.getContentManager();
        this.codec   = new SLCodec();
        this.ontology= OntoGestionProyectos.getInstance();
        contentManager.registerLanguage(codec);
        contentManager.registerOntology(ontology);
        asignarTarea = at;
    }

    @Override
    protected void handleAllResponses(Vector responses) {
        Iterator it = responses.iterator();
        while (it.hasNext()) {
            ACLMessage msg = (ACLMessage) it.next();
            try {
                switch (msg.getPerformative()) {
                    case ACLMessage.AGREE:
                        // Predicado AceptacionPreliminar
                        AceptacionPreliminar ap = (AceptacionPreliminar)
                                contentManager.extractContent(msg);
                        System.out.println("[SolicitudRecursos] AGREE: " + ap);
                        break;
                    case ACLMessage.REFUSE:
                        RechazoAsignacionRecursos rr = (RechazoAsignacionRecursos)
                                contentManager.extractContent(msg);
                        System.err.println("[SolicitudRecursos] La solicitud de recursos: " + rr.getIdSolicitud() + " ha sido rechazada por: "
                                + rr.getRazonPrincipal());
                        agente.pasaTarea(asignarTarea);
                        break;
                    case ACLMessage.NOT_UNDERSTOOD:
                        System.err.println("[SolicitudRecursos] NOT_UNDERSTOOD de " + msg.getSender());
                        break;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    protected void handleAllResultNotifications(Vector notifications) {
        Iterator it = notifications.iterator();
        while (it.hasNext()) {
            ACLMessage msg = (ACLMessage) it.next();
            try {
                switch (msg.getPerformative()) {
                    case ACLMessage.INFORM:
                        RecursoAsignado ra = (RecursoAsignado)
                                contentManager.extractContent(msg);
                        agente.getRecursosAsignados().put(ra.getIdTarea(), ra);
                        System.out.println("[SolicitudRecursos] INFORM: recurso="
                                + ra);
                        agente.addBehaviour(new Trabajar_Tarea(agente,8000));
                        break;
                    case ACLMessage.FAILURE:
                        ErrorAsignacion ea = (ErrorAsignacion)
                                contentManager.extractContent(msg);
                        System.err.println("[SolicitudRecursos] FAILURE: " + ea);
                        break;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
