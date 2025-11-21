package es.ujaen.ssmmaa.onto.elementos.Tareas;

import es.ujaen.ssmmaa.onto.Agentes.AgenteTarea;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Monitoreo_Proyectos.Monitoreo_Proyecto;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Solicitud_Recursos.EnvioSolicitudRecursos;
import es.ujaen.ssmmaa.onto.elementos.acciones.AsignarTarea;
import es.ujaen.ssmmaa.onto.elementos.conceptos.EstadoTareaInfo;
import es.ujaen.ssmmaa.onto.elementos.conceptos.RecursoEntregado;
import es.ujaen.ssmmaa.onto.elementos.predicados.InfoEstadoTarea;
import es.ujaen.ssmmaa.onto.elementos.predicados.RecursoAsignado;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.TickerBehaviour;
import jade.lang.acl.ACLMessage;

import java.util.*;

import static es.ujaen.ssmmaa.onto.Vocabulario.calcularHorasSimulacion;

public class Trabajar_Tarea extends TickerBehaviour {

    private AgenteTarea agente;
    private long period; //tiempo de trabajo de la tarea
    private ContentManager contentManager;
    private Codec codec;
    private Ontology ontology;

    public Trabajar_Tarea(Agent a, long period) {
        super(a, period);
        this.period = period;
        this.agente = (AgenteTarea) a;
        this.contentManager = myAgent.getContentManager();
        codec = new SLCodec();
        ontology = agente.getOntology();

    }


    @Override
    public void onTick() {
        int n = agente.getTareasAgentes().size();
        if (n == 0) {
            return;
        }
        Random r = new Random();
        int index = r.nextInt(n);
        AsignarTarea tarea = agente.getTareasAgentes().get(index);
        if (tarea == null) {
            return;
        }
        if (agente.getRecursosAsignados().isEmpty()) {
            agente.addBehaviour(new EnvioSolicitudRecursos(agente,tarea));
            return;
        }
        if(agente.getCoalicion().containsKey(tarea.getIdTarea())) {
            period=period*agente.getCoalicion().size();
        }

        //obtenemos los recursos entregados las líneas con las que puede trabajar el agente
        // y borramos los recursos que esten caducados

        Set<RecursoEntregado> borrar = new HashSet<>();
        jade.util.leap.List recursosAsignados = new jade.util.leap.ArrayList();
        RecursoAsignado ra=agente.getRecursosAsignados().get(tarea.getIdTarea());
        int totalHoras=0;
        if(ra==null || !ra.getIdProyecto().equals(tarea.getIdProyecto())){
            return;
        }

        RecursoEntregado encontrado=null;
        for (int i=0; i < ra.getRecursosAsignados().size(); i++) {
            RecursoEntregado re = (RecursoEntregado) ra.getRecursosAsignados().get(i);
            if (re.getCantidadAsignada() == 0) {
                borrar.add(re);
                continue;
            }
            if (calcularHorasSimulacion(re.getFechaFin(), re.getFechaInicio()) <= 0) {
                borrar.add(re);
                continue;
            }
            recursosAsignados.add(re);
            for(int j=0;j<tarea.getHabilidadesRequeridas().size();j++){
                if(encontrado==null && re.getTipoRecurso().esAsociadoConEspecialidad((Vocabulario.LineasDesarrollo) tarea.getHabilidadesRequeridas().get(j))){
                    //puedo usar este recurso para trabajar en esta tarea
                    totalHoras+=re.getTipoRecurso().getTiempoUsoHoras();
                    encontrado=re;
                }
            }
        }
        if (!borrar.isEmpty()) {
            for(int i=0;i<ra.getRecursosAsignados().size();i++){
                if(borrar.contains(ra.getRecursosAsignados().get(i))){
                    ra.getRecursosAsignados().remove(i);
                    i--;
                }
            }
        }
        if(ra.getRecursosAsignados().isEmpty()){
            agente.getRecursosAsignados().remove(tarea.getIdTarea());
        }
        int progreso = (int) (Math.toIntExact((int) period / 2_000L)* agente.getExperienciaAgente().getFactorTiempo());
        double progresoPorcentaje = (double) progreso / totalHoras * 100;
        EstadoTareaInfo eti = new EstadoTareaInfo();
        Vocabulario.EstadoTarea estadoActual = Vocabulario.EstadoTarea.EN_PROGRESO;
        if(progresoPorcentaje>=100){
            progresoPorcentaje=100;
            estadoActual=Vocabulario.EstadoTarea.COMPLETADA;
        }
        if (!agente.getTareasActivas().containsKey(tarea.getIdTarea())) {
            eti = new EstadoTareaInfo(tarea.getIdTarea(), estadoActual,
                    progresoPorcentaje, new Date(), progreso,
                    (int) (totalHoras * agente.getExperienciaAgente().getFactorTiempo())-progreso);
            agente.getTareasActivas().put(tarea.getIdTarea(), eti);
        } else {
            eti = agente.getTareasActivas().get(tarea.getIdTarea());
            eti.setProgresoPorcentaje(progresoPorcentaje+eti.getProgresoPorcentaje());
            eti.setUltimaActualizacion(new Date());
            eti.setHorasInvertidas(progreso+eti.getHorasInvertidas());
            eti.setHorasRestimadas(eti.getHorasRestimadas() - progreso);
            if (eti.getProgresoPorcentaje() >= 100) {
                eti.setEstadoActual(Vocabulario.EstadoTarea.COMPLETADA);
                agente.getTareasCompletadas().put(tarea.getIdTarea(), eti);
                agente.getTareasActivas().remove(tarea.getIdTarea());
                agente.getTareasAgentes().remove(tarea);
            }
        }
        InfoEstadoTarea info = new InfoEstadoTarea();
        info.setIdProyecto(tarea.getIdProyecto());
        info.setIdConsulta(UUID.randomUUID().toString());
        jade.util.leap.List estados = new jade.util.leap.ArrayList();
        estados.add(eti);
        info.setEstadosTareas(estados);
        info.setRecursosAsignados(recursosAsignados);
        info.setFechaActualizacion(new Date());
        int sum=0;
        for(int i=0;i<info.getEstadosTareas().size();i++){
            EstadoTareaInfo et = (EstadoTareaInfo) info.getEstadosTareas().get(i);
            sum+= (int) et.getProgresoPorcentaje();
        }
        info.setProgresoGlobalPorcentaje((double) sum /info.getEstadosTareas().size());

        agente.actualizarInfo().put(tarea.getIdTarea(), info);

        if(agente.getCoalicion().containsKey(tarea.getIdTarea())) {
            if(info.getProgresoGlobalPorcentaje()>=100){
                agente.getCoalicion().remove(tarea.getIdTarea());
            }
        }else if(agente.isSuscripcionActiva() && agente.getIdTareaSuscrita().equals(tarea.getIdProyecto())) {
            agente.addBehaviour(new Monitoreo_Proyecto(agente, tarea.getIdTarea()));
        }


    }
}

