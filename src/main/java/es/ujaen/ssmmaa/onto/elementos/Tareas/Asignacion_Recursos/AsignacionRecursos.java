package es.ujaen.ssmmaa.onto.elementos.Tareas.Asignacion_Recursos;

import es.ujaen.ssmmaa.onto.Agentes.AgenteDecision;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarRecursos;
import es.ujaen.ssmmaa.onto.elementos.predicados.AceptacionAsignacionRecursos;
import es.ujaen.ssmmaa.onto.elementos.predicados.AceptacionPreliminar;
import es.ujaen.ssmmaa.onto.elementos.predicados.RechazoAsignacionRecursos;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.core.AID;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.proto.AchieveREInitiator;

import java.util.Iterator;
import java.util.Vector;

public class AsignacionRecursos extends AchieveREInitiator {

    AgenteDecision agente;
    ContentManager contentManager;
    Ontology ontology;
    AsignarRecursos recurso;

    AsignacionRecursos(Agent a, ACLMessage msg, AsignarRecursos asignacionRecurso) {

        super(a,msg);
        this.agente = (AgenteDecision) a;
        this.contentManager = myAgent.getContentManager();
        this.ontology = agente.getOntology();
        this.recurso = asignacionRecurso;
    }

    @Override
    protected void handleAgree(ACLMessage msg) {
        AID emisor = msg.getSender();
        try {
            Object contenido = contentManager.extractContent(msg);

            if (!(contenido instanceof AceptacionPreliminar ap) || ap == null) {
                System.out.println("Respuesta AGREE sin contenido válido de " + emisor.getLocalName());
                agente.addRecursosRechazados(recurso);
                return;
            }

            System.out.println(emisor.getLocalName() +
                    " ha aceptado preliminarmente la asignación de recursos. ID solicitud: " + ap.getIdSolicitud());

            agente.deleteRecursosActivos(ap.getIdSolicitud());

        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("Error de ontología o codec al procesar AGREE de " + emisor.getLocalName());
            e.printStackTrace();
            agente.addRecursosRechazados(recurso);

        } catch (Exception e) {
            System.out.println("Error inesperado al procesar AGREE de " + emisor.getLocalName());
            e.printStackTrace();
            agente.addRecursosRechazados(recurso);
        }
    }

    @Override
    protected void handleAllResultNotifications(Vector resultNotifications){

        Iterator it = resultNotifications.iterator();
        AID recursos;
        try {
            while (it.hasNext()) {
                ACLMessage msg = (ACLMessage) it.next();
                recursos = msg.getSender();
                if (msg.getOntology().equals(ontology.getName())) {
                    switch (msg.getPerformative()) {
                        case ACLMessage.INFORM:
                            AceptacionAsignacionRecursos aar = (AceptacionAsignacionRecursos) contentManager.extractContent(msg);
                            System.out.println("Los recursos han sido asignados correctamente al: " + recursos.getName() +
                                    " con id: " + aar.getIdAsignacion());
                            break;

                        case ACLMessage.REFUSE:
                            RechazoAsignacionRecursos raz = (RechazoAsignacionRecursos) contentManager.extractContent(msg);
                            System.out.println("Los recursos para el: " + recursos.getName() +
                                    " han sido rechazados por: " + raz.getRazonPrincipal());
                            break;
                    }
                }
            }

        }catch (Codec.CodecException | OntologyException e) {
            System.out.println("Las ontologías no se corresponden en el [AsignacionRecursos]. ");

        } catch (Exception e){
            e.printStackTrace();
        }
    }
}
