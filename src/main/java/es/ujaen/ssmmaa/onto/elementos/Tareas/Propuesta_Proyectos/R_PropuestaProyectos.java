package es.ujaen.ssmmaa.onto.elementos.Tareas.Propuesta_Proyectos;

import es.ujaen.ssmmaa.onto.Agentes.AgenteCoordinador;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Coalicion.EnvioCoalicion;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Mensajes_UI.TareaEnviarMensajeInterfaz;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerProyecto;
import es.ujaen.ssmmaa.onto.elementos.conceptos.RecursoProyecto;
import es.ujaen.ssmmaa.onto.elementos.predicados.AceptacionProyecto;
import es.ujaen.ssmmaa.onto.elementos.predicados.RechazoProyecto;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.ProposeResponder;
import jade.util.leap.List;

import java.util.Date;
import java.util.EnumSet;
import java.util.Set;

import static es.ujaen.ssmmaa.onto.Vocabulario.MAX_HABILIDADES;
import static es.ujaen.ssmmaa.onto.Vocabulario.MAX_PROYECTOS;

public class R_PropuestaProyectos extends ProposeResponder {

    private AgenteCoordinador agente;
    private ContentManager  contentManager;
    private final Ontology ontology;
    private Codec codec;

    public R_PropuestaProyectos(Agent a, MessageTemplate mt) {
        super(a, mt);
        this.agente = (AgenteCoordinador) a;
        this.contentManager = agente.getContentManager();
        this.ontology = agente.getOntology();
        this.codec = new SLCodec();
        contentManager.registerLanguage(codec);
        contentManager.registerOntology(ontology);
    }

    @Override
    public ACLMessage prepareResponse(ACLMessage request) {

        ACLMessage reply = request.createReply();
        System.out.println("Se ha recibido la propuesta del proyecto");
        try{

            Object action = contentManager.extractContent(request);
            if ( !(action instanceof Action ac )) {
                throw new OntologyException("Lo que ha recibido el agenteCoordinador como propuesta de proyecto" +
                        " no es un Action");
            }
            Object posiblep = ac.getAction();
            if ( !(posiblep instanceof ProponerProyecto pp)) {
                throw new OntologyException("El agentAction que ha recibido el agenteCoordinador no es " +
                        "ProponerProyecto");
            }

            RechazoProyecto rp = comprobarPropuesta(pp);

            if (!request.getOntology().equals(ontology.getName())) {

                reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                RechazoProyecto rechazo = new RechazoProyecto(pp.getIdProyecto(), new Date(), Vocabulario.RazonRechazo.INVIABILIDAD_TECNICA);
                contentManager.fillContent(reply, rechazo);

            } else if (rp != null) {

                System.out.println("El agente Coordinador ha rechazado la propuesta.");
                agente.addBehaviour(new TareaEnviarMensajeInterfaz(
                        "[Coordinador->Decision] Propuesta de Proyecto rechazado: " + rp.getRazonPrincipal() +rp));
                reply.setPerformative(ACLMessage.REJECT_PROPOSAL);
                contentManager.fillContent(reply, rp);

            } else {
                System.out.println("El agente Coordinador ha aceptado la propuesta.");
                agente.addBehaviour(new TareaEnviarMensajeInterfaz(pp));
                agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Coordinador->Decision] Propuesta de Proyecto aceptada: "+pp));
                reply.setPerformative(ACLMessage.ACCEPT_PROPOSAL);
                AceptacionProyecto ap = new AceptacionProyecto(pp.getIdProyecto(), new Date());
                agente.addPropuesta(pp);
                contentManager.fillContent(reply, ap);

                comprueba(pp);
            }
        } catch (Codec.CodecException | OntologyException e) {

            reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);
            System.out.println("Las ontologías no se corresponden en el [R-PropuestaProyectos]. ");
            e.printStackTrace();

        } catch (Exception e){
            e.printStackTrace();
        }
        return reply;
    }

    public RechazoProyecto comprobarPropuesta(ProponerProyecto pp) {
        List habilidades = pp.getHabilidadesRequeridas();
        List recursos = pp.getRecursosEstimados();

        if (pp.getIdProyecto() == null || pp.getIdProyecto().isEmpty()) {
            return crearRechazo(pp, Vocabulario.RazonRechazo.INVIABILIDAD_TECNICA);
        }
        if(habilidades.size()>MAX_HABILIDADES){
            return crearRechazo(pp, Vocabulario.RazonRechazo.INVIABILIDAD_TECNICA);
        }

        if (pp.getPresupuesto() <= 0 || pp.getPresupuesto() > 10000) {
            return crearRechazo(pp, Vocabulario.RazonRechazo.RESTRICCIONES_PRESUPUESTARIAS);
        }

        if (pp.getFechaInicio().after(pp.getFechaFin())) {
            return crearRechazo(pp, Vocabulario.RazonRechazo.CONFLICTO_CALENDARIO);
        }

        Set<Vocabulario.LineasDesarrollo> lineasValidas = EnumSet.allOf(Vocabulario.LineasDesarrollo.class);
        for (int i = 0; i < habilidades.size(); i++) {

            Object o = habilidades.get(i);
            if (!(o instanceof Vocabulario.LineasDesarrollo) || !lineasValidas.contains(o)) {
                return crearRechazo(pp, Vocabulario.RazonRechazo.DEPENDENCIAS_NO_CUMPLIDAS);
            }
        }

        Set<Vocabulario.RecursoDesarrollo> recursosValidos = EnumSet.allOf(Vocabulario.RecursoDesarrollo.class);
        for (int i = 0; i < recursos.size(); i++) {
            Object o = recursos.get(i);
            if (!(o instanceof RecursoProyecto rp)) {
                return crearRechazo(pp, Vocabulario.RazonRechazo.RECURSOS_NO_DISPONIBLES);
            }

            if (!recursosValidos.contains(rp.getTipoRecurso()) || rp.getCantidad() <= 0) {
                return crearRechazo(pp, Vocabulario.RazonRechazo.RECURSOS_NO_DISPONIBLES);
            }

            if (rp.getHorasEstimadas() <= 0) {
                return crearRechazo(pp, Vocabulario.RazonRechazo.CONFLICTO_CALENDARIO);
            }
        }

        return null;
    }

    private RechazoProyecto crearRechazo(ProponerProyecto pp, Vocabulario.RazonRechazo razon) {
        return new RechazoProyecto(pp.getIdProyecto(), new Date(), razon);
    }

    public void comprueba(ProponerProyecto pp) {

        if ( agente.getContador() < 2) {
            agente.crearAsignaTarea(pp);
            agente.sumaContador();
        }
        else{
            agente.resetContador();
            agente.addBehaviour(new EnvioCoalicion(agente,pp));
        }
    }
}
