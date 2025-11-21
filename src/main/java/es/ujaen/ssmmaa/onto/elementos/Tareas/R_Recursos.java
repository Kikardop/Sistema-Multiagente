package es.ujaen.ssmmaa.onto.elementos.Tareas;

import es.ujaen.ssmmaa.onto.Agentes.AgenteRecursos;
import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Mensajes_UI.TareaEnviarMensajeInterfaz;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarRecursos;
import es.ujaen.ssmmaa.onto.elementos.acciones.SolicitarRecursos;
import es.ujaen.ssmmaa.onto.elementos.conceptos.AsignacionRecurso;
import es.ujaen.ssmmaa.onto.elementos.conceptos.Recurso;
import es.ujaen.ssmmaa.onto.elementos.conceptos.RecursoEntregado;
import es.ujaen.ssmmaa.onto.elementos.conceptos.SolicitudRecurso;
import es.ujaen.ssmmaa.onto.elementos.predicados.*;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.BeanOntologyException;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.proto.AchieveREResponder;
import jade.util.leap.List;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

import static es.ujaen.ssmmaa.onto.Vocabulario.ErrorAsignacionRecurso.ERROR_COMUNICACION;
import static es.ujaen.ssmmaa.onto.Vocabulario.RazonRechazo.RECURSOS_NO_DISPONIBLES;

import java.util.UUID;


public class R_Recursos extends AchieveREResponder {

    private final ContentManager contentManager;
    private final Codec codec;
    private final Ontology ontology;
    private final AgenteRecursos agente;
    private List recursosAceptados;

    public R_Recursos(Agent a, MessageTemplate mt) throws BeanOntologyException {
        super(a, mt);
        this.agente = (AgenteRecursos) a;
        this.contentManager = a.getContentManager();
        this.codec = new SLCodec();
        this.ontology = OntoGestionProyectos.getInstance();
        contentManager.registerLanguage(codec);
        contentManager.registerOntology(ontology);
    }

    @Override
    protected ACLMessage handleRequest(ACLMessage request) {
        ACLMessage reply = request.createReply();
        try {
            Object action = contentManager.extractContent(request);
            if ( !(action instanceof Action ac )) {
                System.out.println("Lo que ha recibido el agenteTarea como propuesta de suscripción" +
                        " no es un Action");
                reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                return reply;
            }
            Object posiblep = ac.getAction();
            if ((posiblep instanceof SolicitarRecursos sr)) {
                return handleRequestSolicitudRecursos(sr,reply);
            }
            if(posiblep instanceof AsignarRecursos ar) {
                return handleRequestAsignacionRecursos(ar,reply);
            }
            else {
                reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                return reply;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return reply;
    }

    @Override
    protected ACLMessage prepareResultNotification(ACLMessage request, ACLMessage response) {
        ACLMessage result = response.createReply();
        try {
            Object action = contentManager.extractContent(request);
            if ( !(action instanceof Action ac )) {
                throw new OntologyException("Lo que ha recibido el agenteTarea como propuesta de suscripción" +
                        " no es un Action");
            }
            Object posiblep = ac.getAction();
            if ((posiblep instanceof SolicitarRecursos sr)) {
                return prepareResultNotificationSolicitudRecursos(sr,request,response);
            }
            if(posiblep instanceof AsignarRecursos ar) {
                return prepareResultNotificationAsignacionRecursos(ar,request,response);
            }
            else {
                result.setPerformative(ACLMessage.NOT_UNDERSTOOD);
                return result;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    private ACLMessage handleRequestSolicitudRecursos(SolicitarRecursos sr,ACLMessage reply) {

        try {
            if (hayRecursosSuficientes(sr)) {
                // Aceptación preliminar
                reply.setPerformative(ACLMessage.AGREE);
                AceptacionPreliminar ap = new AceptacionPreliminar(sr.getIdSolicitud(), new Date());
                agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Recursos->Tarea] Aceptacion Preliminar de la Solicitud de Recursos: "+ ap));
                contentManager.fillContent(reply, ap);
            } else {
                // Rechazo
                reply.setPerformative(ACLMessage.REFUSE);
                RechazoAsignacionRecursos rej = new RechazoAsignacionRecursos(sr.getIdSolicitud(), new Date(),RECURSOS_NO_DISPONIBLES);
                agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Recursos->Tarea] Rechazo de la Solicitud de Recursos: "+ rej));
                contentManager.fillContent(reply, rej);
            }
        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("[ERROR] Fallo al manejar las ontologías: " + e.getMessage());
            e.printStackTrace();
            reply.setPerformative(ACLMessage.NOT_UNDERSTOOD);

        } catch (Exception e) {
            System.out.println("[ERROR] Excepción inesperada: " + e.getMessage());
            e.printStackTrace();
            reply.setPerformative(ACLMessage.FAILURE);
        }
        return reply;
    }
    private ACLMessage handleRequestAsignacionRecursos(AsignarRecursos ar,ACLMessage msg) {

        ACLMessage response = msg.createReply();
        try {
            if (agente.comprueba(ar)){

                System.out.println("El agente Recursos ha recibido la peticion de asignar los recursos");
                response.setPerformative(ACLMessage.AGREE);
                AceptacionPreliminar ap = new AceptacionPreliminar(ar.getIdProyecto(), new Date());
                agente.addBehaviour(new TareaEnviarMensajeInterfaz(ar));
                agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Recursos->Decision] Aceptacion Preliminar de la Asignacion de Recursos: "+ ap));
                contentManager.fillContent(response,ap);
            }
            else {
                System.out.println("El agente Recursos ha rechazado la peticion de asignar los recursos");
                response.setPerformative(ACLMessage.REFUSE);
                RechazoAsignacionRecursos rar = agente.buscaRechazo(ar.getIdProyecto());
                agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Recursos->Decision] Rechazo de la Asignacion de Recursos: "+ rar));
                contentManager.fillContent(response,rar);
            }

        } catch (Codec.CodecException | OntologyException e) {
            System.out.println("[ERROR] Fallo al manejar las ontologías: " + e.getMessage());
            e.printStackTrace();
            response.setPerformative(ACLMessage.NOT_UNDERSTOOD);

        } catch (Exception e) {
            System.out.println("[ERROR] Excepción inesperada: " + e.getMessage());
            e.printStackTrace();
            response.setPerformative(ACLMessage.FAILURE);
        }
        return response;
    }

    private ACLMessage prepareResultNotificationSolicitudRecursos(SolicitarRecursos sr,ACLMessage request, ACLMessage response){
        ACLMessage result = request.createReply();
        result.setLanguage(codec.getName());
        result.setOntology(ontology.getName());
        try {
            if (response.getPerformative() == ACLMessage.AGREE) {
                RecursoAsignado ra = new RecursoAsignado(sr.getIdSolicitud(), sr.getIdProyecto(), sr.getIdTarea(), new Date(), recursosAceptados);
                result.setPerformative(ACLMessage.INFORM);
                contentManager.fillContent(result, ra);
                System.out.println("Solicitud de recursos aceptada y asignada con exito "+ recursosAceptados);
                agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Recursos->Tarea] Aceptacion de la Solicitud de Recursos: "+ ra));
                System.out.println("Solicitud de recursos aceptada y asignada con exito "+recursosAceptados);
            }else{
                result.setPerformative(ACLMessage.FAILURE);
                ErrorAsignacion err = new ErrorAsignacion("ERROR", new Date(),  ERROR_COMUNICACION);
                agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Recursos->Tarea] Error en la Solicitud de Recursos: "+ err));
                contentManager.fillContent(result, err);
            }
        } catch (Exception e) {
            // En caso de fallo interno
            result.setPerformative(ACLMessage.FAILURE);
            ErrorAsignacion err = new ErrorAsignacion("ERROR", new Date(),  ERROR_COMUNICACION);
            agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Recursos->Tarea](Fallo interno) Error en la Solicitud de Recursos: "+ err));
            try {
                contentManager.fillContent(result, err);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
        return result;
    }


    private ACLMessage prepareResultNotificationAsignacionRecursos(AsignarRecursos ar,ACLMessage request, ACLMessage response){

        ACLMessage result = request.createReply();
        result.setLanguage(codec.getName());
        result.setOntology(ontology.getName());

        try{
            ErrorAsignacion err = agente.asignaRecurso(ar);

            if (err != null) {
                System.out.println("Recursos necesarios del proyecto: " + ar.getIdProyecto() + " rechazados");
                System.out.println("Motivo principal del rechazo: " + err.getTipoError().toString());
                agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Recursos->Decision] Error en la Asignacion de Recursos: "+ err));
                contentManager.fillContent(response, err);

            } else {

                System.out.println("Recursos pertenecientes al proyecto: " + ar.getIdProyecto() + " asignados.");
                result.setPerformative(ACLMessage.INFORM);
                String idAsignacion = "ASIG-" + UUID.randomUUID().toString().substring(0, 8);
                AceptacionAsignacionRecursos aar = new AceptacionAsignacionRecursos(idAsignacion,
                        ar.getIdProyecto(), new Date(), creaRecursoEntregado(ar.getRecursosAsignar()));
                agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Recursos->Decision] Aceptacion de la Asignacion de Recursos: "+ aar));
                contentManager.fillContent(result, aar);
            }

        }catch (Codec.CodecException | OntologyException e) {
            System.out.println("Las ontologías no se corresponden en el [R_AsignacionRecursos] prepare. ");
            agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Recursos->Decision](Fallo interno) Error en la Solicitud de Recursos: "));
        } catch (Exception e){
            agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Recursos->Decision](Fallo interno) Error en la Solicitud de Recursos: "));
            result.setPerformative(ACLMessage.FAILURE);
            e.printStackTrace();
        }

        return result;
    }

    private boolean hayRecursosSuficientes(SolicitarRecursos sr) {
        if (agente.getRecursosProyecto().get(sr.getIdProyecto()) == null) {
            return false;
        } else {
            java.util.List<Recurso> recursosProyecto = agente.getRecursosProyecto().get(sr.getIdProyecto());
            List recursosProyectoJade = new jade.util.leap.ArrayList();
            for (Recurso r : recursosProyecto) {
                recursosProyectoJade.add(r);
            }
            recursosAceptados = new jade.util.leap.ArrayList();
            java.util.List<Recurso> eliminar = new ArrayList<>();

            Set<Vocabulario.RecursoDesarrollo> repetido = new HashSet<>();

            for (int i = 0; i < sr.getRecursosSolicitados().size(); i++) {
                SolicitudRecurso sr2 = (SolicitudRecurso) sr.getRecursosSolicitados().get(i);
                Vocabulario.RecursoDesarrollo tipoBuscado = sr2.getTipoRecurso();
                int cantidadSolicitada = sr2.getCantidad();

                Recurso recursoEncontrado = null;
                for(int j = 0; j < recursosProyectoJade.size(); j++) {
                    Recurso r = (Recurso) recursosProyectoJade.get(j);
                    if (r.getTipoRecurso().equals(tipoBuscado)
                            && r.getCantidadDisponible() >= cantidadSolicitada) {
                        recursoEncontrado = r;
                        break;
                    }
                }
                if (recursoEncontrado != null && !repetido.contains(tipoBuscado)) {
                    RecursoEntregado recursoEntregado = new RecursoEntregado(sr2.getTipoRecurso(),sr2.getCantidad(), new Date(),new Date(System.currentTimeMillis()+sr2.getTipoRecurso().getTiempoUsoHoras()*60L*1000L));
                    recursosAceptados.add(recursoEntregado);
                    int c = recursoEncontrado.getCantidadDisponible();
                    recursoEncontrado.setCantidadDisponible(c - cantidadSolicitada);
                    if (recursoEncontrado.getCantidadDisponible() <= 0) {
                        eliminar.add(recursoEncontrado);
                    }
                    repetido.add(tipoBuscado);
                }
            }

            for (Recurso r : eliminar) {
                agente.getRecursosProyecto().get(sr.getIdProyecto()).remove(r);
            }
            return !recursosAceptados.isEmpty();
        }
    }

        public List creaRecursoEntregado(List recursos){

            List devolver = new jade.util.leap.ArrayList();
            for ( int i = 0; i < recursos.size(); i++){

                Object obj = recursos.get(i);

                if (obj instanceof AsignacionRecurso){

                    AsignacionRecurso recurso = (AsignacionRecurso) obj;
                    RecursoEntregado recursoEntregado = new RecursoEntregado(recurso.getTipoRecurso(),recurso.getCantidad(),
                            recurso.getFechaInicio(),recurso.getFechaFin());
                    devolver.add(recursoEntregado);
                }
            }
            return devolver;
        }

}
