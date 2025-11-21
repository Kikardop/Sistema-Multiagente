package es.ujaen.ssmmaa.onto.elementos.Tareas.Solicitud_Recursos;

import es.ujaen.ssmmaa.onto.Agentes.AgenteTarea;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import jade.core.Agent;
import jade.core.behaviours.TickerBehaviour;

public class RelanzamientoTareas extends TickerBehaviour {

    AgenteTarea agente;

    public RelanzamientoTareas(Agent a, long interval) {
        super(a, interval);
        this.agente = (AgenteTarea) a;
    }

    @Override
    protected void onTick() {
        // Si estamos esperando tareas, revisamos si ya no quedan

        if (!agente.getTareasPendientes().isEmpty()) {
            System.out.println("[INFO] Hay tareas pendientes, lanzando comportamiento de envío.");

            AsignarTarea tarea = agente.getPendiente();
            myAgent.addBehaviour(new EnvioSolicitudRecursos(myAgent,tarea));
        } else {
            System.out.println("[INFO] Aún quedan tareas pendientes, esperando...");
        }
    }
}

