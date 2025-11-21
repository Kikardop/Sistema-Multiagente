package es.ujaen.ssmmaa.onto.elementos.Tareas;

import es.ujaen.ssmmaa.onto.Vocabulario;
import jade.core.AID;
import jade.core.Agent;
import jade.domain.DFSubscriber;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;

import java.util.Iterator;

public class TareaSubscripcionDF extends DFSubscriber {

    private SubscripcionDF agente;
    private final String tipoServicio;
    public TareaSubscripcionDF(Agent agente, DFAgentDescription template) {
        super(agente,template);
        this.agente = (SubscripcionDF) agente;
        tipoServicio = ((ServiceDescription)template.getAllServices().next()).getType();
    }

    /**
     * Cuando un agente se subscribe al servicio de páginas amarillas se activa
     * este metodo y se obtendrá el AID y su NombreServicio asociado que
     * corresponda al TipoServicio del template de la tarea.
     * Al agente se le comunica el AID y NombreServicio encontrado.
     * @param dfad
     *          DFAgentDescription del agente que se ha subscrito al servicio
     *              de páginas amarillas.
     */
    @Override
    public void onRegister(DFAgentDescription dfad) {
        Iterator it = dfad.getAllServices();
        while (it.hasNext()) {
            ServiceDescription sd = (ServiceDescription) it.next();

            if ( sd.getType().equals(tipoServicio)) {

                agente.addAgent(dfad.getName(), Vocabulario.NombreServicio.valueOf(sd.getType()));
                System.out.println("El agente: " + myAgent.getName() +
                        "ha encontrado a:\n\t" + dfad.getName());
            }

        }
    }

    @Override
    public void onDeregister(DFAgentDescription dfad) {
        AID agente = dfad.getName();
        if (this.agente.removeAgent(agente, null)) { // No filtras por servicio
            System.out.println("El agente: " + agente.getName() +
                    " ha sido eliminado de la lista de " +
                    myAgent.getName());
        }
    }

}
