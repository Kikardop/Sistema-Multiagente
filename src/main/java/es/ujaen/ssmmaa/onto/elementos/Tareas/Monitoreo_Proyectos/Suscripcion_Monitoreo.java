package es.ujaen.ssmmaa.onto.elementos.Tareas.Monitoreo_Proyectos;

import es.ujaen.ssmmaa.onto.Agentes.AgenteCoordinador;
import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Consulta_Estados.Envio_Consulta_Estado;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Mensajes_UI.TareaEnviarMensajeInterfaz;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import es.ujaen.ssmmaa.onto.elementos.acciones.CancelacionSuscripcion;
import es.ujaen.ssmmaa.onto.elementos.conceptos.EstadoTareaInfo;
import es.ujaen.ssmmaa.onto.elementos.predicados.AceptacionSuscripcion;
import es.ujaen.ssmmaa.onto.elementos.predicados.ConfirmacionCancelacion;
import es.ujaen.ssmmaa.onto.elementos.predicados.InfoEstadoTarea;
import es.ujaen.ssmmaa.onto.elementos.predicados.RechazoSuscripcion;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.proto.SubscriptionInitiator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Suscripcion_Monitoreo extends SubscriptionInitiator {
    private ContentManager contentManager;
    private Codec codec;
    private Ontology ontology;
    private AgenteCoordinador agente;
    private AsignarTarea at;

    public Suscripcion_Monitoreo(Agent a, ACLMessage msg, AsignarTarea at) {
        super(a, msg);
        this.agente = (AgenteCoordinador) a;
        contentManager = a.getContentManager();
        codec = new SLCodec();
        ontology = agente.getOntology();
        contentManager.registerLanguage(codec);
        contentManager.registerOntology(ontology);
        this.at = at;
    }

    @Override
    protected void handleAgree(ACLMessage agree) {
        System.out.println("Se ha recibido la confirmacion de la suscripcion a la tarea.");
        try {
            Object pred = contentManager.extractContent(agree);
            if(!(pred instanceof AceptacionSuscripcion rs)){
                throw new OntologyException("El predicado que ha recibido el agenteCoordinador no es un AceptacionSuscripcion");
            }
            System.out.println("Subscripción aceptada: "+rs);
            agente.getTareasSuscritas().put(agree.getSender(),at);
        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("Las ontologías no se corresponden en el [R-Suscripcion]. ");
            e.printStackTrace();
        } catch (Exception e){
            e.printStackTrace();
        }
    }

    @Override
    protected void handleRefuse(ACLMessage refuse) {
        System.out.println("Se ha recibido la confirmacion de la suscripcion a la tarea.");
        try {
            Object pred = contentManager.extractContent(refuse);
            if(!(pred instanceof RechazoSuscripcion rs)){
                throw new OntologyException("El predicado que ha recibido el agenteCoordinador no es un RechazoSuscripcion");
            }

            System.out.println("Subscripción rechazada: "+rs);
            agente.addBehaviour(new Envio_Consulta_Estado(agente, 5000,refuse.getSender(),at));
        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("Las ontologías no se corresponden en el [R-Suscripcion]. ");
            e.printStackTrace();

        } catch (Exception e){
            e.printStackTrace();
        }
    }

    @Override
    protected void handleInform(ACLMessage inform) {
        System.out.println("Se ha recibido la confirmacion de la suscripcion a la tarea.");
        try {
            Object pred = contentManager.extractContent(inform);

            if(pred instanceof InfoEstadoTarea it) {
                //Actualizar estado de las tareas
                /*System.out.println("El agenteCoordinador ha recibido la informacion de la tarea: " + it.getIdProyecto()+": Tarea "+it.getIdConsulta());
                boolean exist = false;
                for(int i=0;i<it.getEstadosTareas().size();i++) {
                    EstadoTareaInfo eti = (EstadoTareaInfo) it.getEstadosTareas().get(i);
                    if (agente.getTareasSuscritas().containsKey(inform.getSender()) &&
                            eti.getIdTarea().equals(agente.getTareasSuscritas().get(inform.getSender()).getIdTarea())) {
                        exist = true;
                        break;
                    }
                }*/
                java.util.List<AsignarTarea> l=agente.getTareasActivas().get(inform.getSender());
                if(l==null){
                    System.out.println("El agenteCoordinador no tiene tareas activas para el agente: " + inform.getSender());
                }
                boolean exist = false;
                for(int i=0;i<it.getEstadosTareas().size();i++) {
                    EstadoTareaInfo eti = (EstadoTareaInfo) it.getEstadosTareas().get(i);
                    for (AsignarTarea at : l) {
                        if (at.getIdTarea().equals(eti.getIdTarea())) {
                            exist = true;
                            break;
                        }
                    }
                }
                if(!exist){
                    System.out.println("El agenteCoordinador no tiene suscripcion para esa tarea: " + inform.getSender());
                }else{
                    System.out.println("Se ha recibido la informacion de la tarea: " + it);
                    System.out.println("Proyecto "+it.getIdProyecto()+": Tarea "+it.getIdConsulta()+": Progreso: "+it.getProgresoGlobalPorcentaje()+"%");
                    //Actualizar gui
                    agente.addBehaviour(new TareaEnviarMensajeInterfaz(it));
                    agente.comprobarProyecto(it,inform);
                }

                return;
            } else if (pred instanceof ConfirmacionCancelacion cc) {
                //Eliminar Agente de la suscripcion
                System.out.println("El agenteCoordinador ha recibido la confirmacion de la cancelacion de la tarea: " + cc);
                boolean exist = agente.getTareasActivas().containsKey(inform.getSender());
                if(!exist){
                    System.out.println("El agenteCoordinador no tiene esa suscripcion: " + inform.getSender());
                }else {
                    agente.getTareasActivas().remove(inform.getSender());
                }
                return;
            }else
                throw new OntologyException("El predicado que ha recibido el agenteCoordinador no es de ningun tipo de inform procesable");

        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("Las ontologías no se corresponden en el [R-Suscripcion]. ");
            e.printStackTrace();

        } catch (Exception e){
            e.printStackTrace();
        }
    }

    @Override
    protected void handleOutOfSequence(ACLMessage msg) {
        System.err.println("Mensaje fuera de secuencia en monitoreo: " + msg);
    }
}