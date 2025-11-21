package es.ujaen.ssmmaa.onto.elementos.Tareas.Consulta_Estados;

import es.ujaen.ssmmaa.onto.Agentes.AgenteCoordinador;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Mensajes_UI.TareaEnviarMensajeInterfaz;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import es.ujaen.ssmmaa.onto.elementos.conceptos.EstadoTareaInfo;
import es.ujaen.ssmmaa.onto.elementos.predicados.*;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.core.AID;
import jade.core.Agent;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.proto.AchieveREInitiator;

import java.util.Iterator;
import java.util.Vector;

public class Consulta_Estado extends AchieveREInitiator {

    private AgenteCoordinador agente;
    private ContentManager contentManager;
    private Ontology ontology;


    public Consulta_Estado(Agent a, ACLMessage msg) {
        super(a, msg);
        this.agente = (AgenteCoordinador) a;
        // registro duplicado de codec/ontología opcional si ya está en setup()
        this.contentManager = myAgent.getContentManager();
        this.ontology = agente.getOntology();
    }

    @Override
    protected void handleAllResponses(Vector responses){

        Iterator it = responses.iterator();
        AID tarea;
        try {
            while (it.hasNext()) {
                ACLMessage msg = (ACLMessage) it.next();
                tarea = msg.getSender();

                switch (msg.getPerformative()) {
                    case ACLMessage.INFORM:
                        InfoEstadoTarea info = (InfoEstadoTarea)
                                getAgent().getContentManager().extractContent(msg);
                        System.out.println("✅ INFORM: " + info);
                        break;
                    case ACLMessage.REFUSE:
                        RechazoConsulta rej = (RechazoConsulta)
                                getAgent().getContentManager().extractContent(msg);
                        System.out.println("❌ REFUSE: " + rej);
                        break;
                    case ACLMessage.NOT_UNDERSTOOD:
                        System.out.println("El: "+ agente.getName() + " no comprende el request para la consulta de estados");
                        agente.getTareasActivas().remove(tarea);
                        break;
                }
            }
        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("Las ontologías no se corresponden en el [Consulta_Estado]. ");

        } catch (Exception e){
            e.printStackTrace();
        }
    }

    protected void handleInform(ACLMessage inform) {

        InfoEstadoTarea info = null;
        try {
            info = (InfoEstadoTarea) getAgent().getContentManager().extractContent(inform);
        } catch (Codec.CodecException e) {
            throw new RuntimeException(e);
        } catch (OntologyException e) {
            throw new RuntimeException(e);
        }
        java.util.List<AsignarTarea> l=agente.getTareasActivas().get(inform.getSender());
        if(l==null){
            System.out.println("El agenteCoordinador no tiene tareas activas para el agente: " + inform.getSender());
        }
        boolean exist = false;
        for(int i=0;i<info.getEstadosTareas().size();i++) {
            EstadoTareaInfo eti = (EstadoTareaInfo) info.getEstadosTareas().get(i);
            for(AsignarTarea at : l){
                if(at.getIdTarea().equals(eti.getIdTarea())) {
                    exist = true;
                    break;
                }
            }
        }if(!exist){
            System.out.println("[CONSULTA_ESTADOS]El agenteCoordinador no tiene esa tarea activa: " + inform.getSender());
        }else{
            System.out.println("Se ha recibido la informacion de la tarea: " + info);
            System.out.println("✅ INFORM: Estado de Proyecto "+info.getIdProyecto()+": Tarea "+info.getIdConsulta()+": Progreso: "+info.getProgresoGlobalPorcentaje()+"%");
            //Actualizar gui
            agente.addBehaviour(new TareaEnviarMensajeInterfaz(info));
            agente.comprobarProyecto(info, inform);
        }

    }

    @Override
    protected void handleAllResultNotifications(Vector resultNotifications){

        Iterator it = resultNotifications.iterator();
        AID tarea;
        try {
            while (it.hasNext()) {
                ACLMessage msg = (ACLMessage) it.next();

                tarea = msg.getSender();
                if (msg.getOntology().equals(ontology.getName())) {
                    switch (msg.getPerformative()) {
                        case ACLMessage.INFORM:
                            InfoEstadoTarea info = (InfoEstadoTarea)
                                    getAgent().getContentManager().extractContent(msg);
                            java.util.List<AsignarTarea> l=agente.getTareasActivas().get(msg.getSender());
                            if(l==null){
                                System.out.println("El agenteCoordinador no tiene tareas activas para el agente: " + msg.getSender());
                                break;
                            }
                            boolean exist = false;
                            for(int i=0;i<info.getEstadosTareas().size();i++) {
                                EstadoTareaInfo eti = (EstadoTareaInfo) info.getEstadosTareas().get(i);
                                for(AsignarTarea at : l){
                                    if(at.getIdTarea().equals(eti.getIdTarea())) {
                                        exist = true;
                                        break;
                                    }
                                }
                            }if(!exist){
                                System.out.println("[CONSULTA_ESTADOS]El agenteCoordinador no tiene esa tarea activa: " + msg.getSender());
                            }else{
                                System.out.println("Se ha recibido la informacion de la tarea: " + it);
                                System.out.println("✅ INFORM: Estado de Proyecto "+info.getIdProyecto()+": Tarea "+info.getIdConsulta()+": Progreso: "+info.getProgresoGlobalPorcentaje()+"%");
                                //Actualizar gui
                                agente.addBehaviour(new TareaEnviarMensajeInterfaz(info));
                                agente.comprobarProyecto(info, msg);
                            }
                            break;

                        case ACLMessage.REFUSE:
                            RechazoConsulta rej = (RechazoConsulta)
                                    getAgent().getContentManager().extractContent(msg);
                            System.out.println("❌ REFUSE: " + rej);
                            break;
                    }
                }
            }

        }catch (Codec.CodecException | OntologyException e) {
            System.out.println("Las ontologías no se corresponden en la [Consulta_Estado]. ");

        } catch (Exception e){
            e.printStackTrace();
        }
    }
}
