package es.ujaen.ssmmaa.onto.elementos.Tareas.Solicitud_Recursos;

import es.ujaen.ssmmaa.onto.Agentes.AgenteTarea;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerCoalicion;
import es.ujaen.ssmmaa.onto.elementos.acciones.SolicitarRecursos;
import es.ujaen.ssmmaa.onto.elementos.conceptos.SolicitudRecurso;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.BeanOntologyException;
import jade.content.onto.Ontology;
import jade.content.onto.basic.Action;
import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.util.leap.List;

import java.util.*;

public class EnvioSolicitudRecursos extends OneShotBehaviour {
    private final AgenteTarea agente;
    private final ContentManager contentManager;
    private final Codec codec;
    private final Ontology ontology;
    private final int TIME_OUT = 10000;
    private AsignarTarea asignarTarea;

    public EnvioSolicitudRecursos(Agent a, AsignarTarea asignarTarea) {
        super(a);
        this.agente = (AgenteTarea) a;
        this.contentManager = agente.getContentManager();
        this.codec = new SLCodec();
        this.ontology = agente.getOntology();
        contentManager.registerLanguage(codec);
        contentManager.registerOntology(ontology);
        this.asignarTarea = asignarTarea;
    }

    @Override
    public void action() {

        ACLMessage req = new ACLMessage(ACLMessage.REQUEST);
        req.addReceiver(agente.getAgenteRecursos());
        req.setProtocol(FIPANames.InteractionProtocol.FIPA_REQUEST);
        req.setLanguage(codec.getName());
        req.setOntology(ontology.getName());
        setAsignarTarea(req);
    }

    public List recursosDisponibles(List habilidades){

        // Construir el predicado de SolicitarRecursos
        Set<Vocabulario.RecursoDesarrollo> recursosSet = new HashSet<>();
        for(int i=0;i<habilidades.size();i++){
            Vocabulario.LineasDesarrollo l = (Vocabulario.LineasDesarrollo) habilidades.get(i);
            recursosSet.addAll(Vocabulario.RecursoDesarrollo.getRecursosParaEspecialidad(l));
        }
        Set<Vocabulario.RecursoDesarrollo> recursosSet2 = new HashSet<>();
        for(Vocabulario.LineasDesarrollo l: agente.getHabilidadesAgente()){
            recursosSet2.addAll(Vocabulario.RecursoDesarrollo.getRecursosParaEspecialidad(l));
        }

        recursosSet.retainAll(recursosSet2);
        List recursosPosibles= new jade.util.leap.ArrayList();
        for (Vocabulario.RecursoDesarrollo recurso : recursosSet) {
            recursosPosibles.add(new SolicitudRecurso(recurso, 1));
        }

        return recursosPosibles;
    }

    public void setAsignarTarea(ACLMessage req) {

        List recursosPosibles = recursosDisponibles(asignarTarea.getHabilidadesRequeridas());

        SolicitarRecursos solicitud = new SolicitarRecursos(
                UUID.randomUUID().toString(),         // idSolicitud
                asignarTarea.getIdProyecto(),       // idProyecto
                asignarTarea.getIdTarea(),      // idTarea
                recursosPosibles,                                    // lista de recursos
                asignarTarea.getPrioridad(),                                // prioridad por defecto
                asignarTarea.getFechaInicio(),                                      // fechaInicio
                asignarTarea.getFechaFin()
        );

        // Envolver en Action para SLCodec
        try {
            contentManager.fillContent(req, creaAction(solicitud));
            System.out.println("[AgenteTarea] Enviando SolicitudRecursos a " + agente.getAgenteRecursos().getLocalName());
            // Añadir comportamiento iniciador
            myAgent.addBehaviour(new SolicitudRecursos(myAgent, req,asignarTarea));
        } catch (BeanOntologyException boe) {
            boe.printStackTrace();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public Action creaAction(SolicitarRecursos solicitud) {
        return new Action(agente.getAID(), solicitud);
    }
}
