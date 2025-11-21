package es.ujaen.ssmmaa.onto.elementos.Tareas.Mensajes_UI;

import es.ujaen.ssmmaa.onto.Agentes.*;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Propuesta_Proyectos.PropuestaProyectos;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarRecursos;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerProyecto;
import es.ujaen.ssmmaa.onto.elementos.predicados.AceptacionAsignacionRecursos;
import es.ujaen.ssmmaa.onto.elementos.predicados.AceptacionTarea;
import es.ujaen.ssmmaa.onto.elementos.predicados.InfoEstadoTarea;
import es.ujaen.ssmmaa.onto.elementos.predicados.RecursoAsignado;
import es.ujaen.ssmmaa.onto.soporte.Proyecto;
import jade.core.behaviours.OneShotBehaviour;
import jade.core.Agent;
import jade.core.AID;
import jade.lang.acl.ACLMessage;


public class TareaEnviarMensajeInterfaz extends OneShotBehaviour {
    private final Object contenido;

    /**
     * @param contenido Texto que se mostrará en la GUI del agente interfaz.
     */
    public TareaEnviarMensajeInterfaz(Object contenido) {
        this.contenido = contenido;
    }

    @Override
    public void action() {
        AID interfaz = buscarAgenteInterfaz(myAgent);
        if (interfaz == null) {
            System.err.println(getAgent().getLocalName()+": No encuentro AgenteInterfaz");
            return;
        }
        ACLMessage msg = new ACLMessage(ACLMessage.INFORM);
        msg.addReceiver(interfaz);
        try {
            if (contenido instanceof ProponerProyecto) {
                msg.setContentObject((ProponerProyecto) contenido);
            } else if (contenido instanceof InfoEstadoTarea) {
                msg.setContentObject((InfoEstadoTarea) contenido);
            } else if (contenido instanceof AsignarRecursos) {
                msg.setContentObject((AsignarRecursos) contenido);
            } else if(contenido instanceof RecursoAsignado) {
                msg.setContentObject((RecursoAsignado) contenido);
            } else if(contenido instanceof AsignarTarea) {
                msg.setContentObject((AsignarTarea) contenido);
            } else {
                msg.setContent(contenido.toString());
            }
            myAgent.send(msg);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private AID buscarAgenteInterfaz(Agent a) {
        if(myAgent instanceof AgenteTarea) {
            return ((AgenteTarea) a).getAgenteInterfaz();
        } else if(myAgent instanceof AgenteRecursos) {
            return ((AgenteRecursos) a).getAgenteInterfaz();
        } else if(myAgent instanceof AgenteDecision) {
            return ((AgenteDecision) a).getAgenteInterfaz();
        } else if(myAgent instanceof AgenteCoordinador) {
            return ((AgenteCoordinador) a).getAgenteInterfaz();
        }
        return null;
    }
}
