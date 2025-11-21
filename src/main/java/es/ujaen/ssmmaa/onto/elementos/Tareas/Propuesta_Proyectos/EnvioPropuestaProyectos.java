package es.ujaen.ssmmaa.onto.elementos.Tareas.Propuesta_Proyectos;

import es.ujaen.ssmmaa.onto.Agentes.AgenteDecision;
import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Mensajes_UI.TareaEnviarMensajeInterfaz;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerProyecto;
import es.ujaen.ssmmaa.onto.elementos.conceptos.RecursoProyecto;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.TickerBehaviour;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;
import jade.content.onto.basic.Action;

import java.util.*;

/**
 * Clase que envia el propose de los proyectos al AgenteCoordinador
 */
public class EnvioPropuestaProyectos extends TickerBehaviour {

    private AgenteDecision agente;
    private ContentManager contentManager = myAgent.getContentManager();
    private Codec codec;
    private Ontology ontology;
    private static final Random random = new Random();
    private static final int TIME_OUT = 3000;

    public EnvioPropuestaProyectos(Agent a, long period) {
        super(a, period);
        this.agente = (AgenteDecision) a;
        codec = new SLCodec();
        ontology = OntoGestionProyectos.getInstance();
    }

    @Override
    protected void onTick() {

        ProponerProyecto p = getProyecto();

        Action ac =  new Action(agente.getAID(),p);
        AID receiver = agente.buscaAgentePorNombreServicio(Vocabulario.NombreServicio.COORDINADOR.name());
        if ( receiver == null ){
            System.out.println("No se puede enviar el proyecto porque no hay agentes coordinadores -- Reintentando...");
            return;
        }

        agente.addPropuestasActivas(p);

        // Se añaden los intentos de la prouesta en concreto
        agente.addIntentosProyecto(p.getIdProyecto());

        ACLMessage msg = new ACLMessage(ACLMessage.PROPOSE);
        msg.addReceiver(receiver);
        msg.setProtocol(FIPANames.InteractionProtocol.FIPA_PROPOSE);

        msg.setLanguage(codec.getName());
        msg.setOntology(ontology.getName());

        // Es el TIME_OUT que hace saltar al handleAllResponses()
        Date respuesta = new Date(System.currentTimeMillis() + TIME_OUT);
        msg.setReplyByDate(respuesta);

        try {
            contentManager.fillContent(msg,ac);

            System.out.println("Enviando la propuesta de proyecto: " + p.getIdProyecto() + " al agente: "
                    + receiver.getName());
            agente.addBehaviour(new TareaEnviarMensajeInterfaz("[Decision->Coordinador] Envio de Propuesta de Proyecto "+p));

            agente.addBehaviour(new PropuestaProyectos(agente,msg,p));

        }catch (Codec.CodecException | OntologyException e) {

            System.out.println("Las ontologías no se corresponden en el [EnvioPropuestaProyectos]. ");
            e.printStackTrace();

        } catch (Exception e){
            e.printStackTrace();
        }
    }

    /**
     * Metodo qeu genera un proyecto aleatorio
     * @return
     */
    public static ProponerProyecto generarProyectoAleatorio() {
        ProponerProyecto proyecto = new ProponerProyecto();

        proyecto.setIdProyecto("PROY-" + UUID.randomUUID().toString().substring(0, 8));
        proyecto.setNombreProyecto("Proyecto " + (random.nextInt(900) + 100));

        Date inicio = new Date();
        Date fin = new Date(inicio.getTime() + (60 + random.nextInt(600)) * 1000L); // entre 1 y 10 minutos después

        proyecto.setFechaInicio(inicio);
        proyecto.setFechaFin(fin);

        // Prioridad aleatoria
        Vocabulario.Prioridad[] prioridades = Vocabulario.Prioridad.values();
        proyecto.setPrioridad(prioridades[random.nextInt(prioridades.length)]);

        // 🔹 1. Seleccionamos al menos 3 líneas de desarrollo distintas
        Vocabulario.LineasDesarrollo[] todasLineas = Vocabulario.LineasDesarrollo.values();
        Set<Vocabulario.LineasDesarrollo> habilidadesSet = new HashSet<>();
        while (habilidadesSet.size() < 3) {
            habilidadesSet.add(todasLineas[random.nextInt(todasLineas.length)]);
        }

        jade.util.leap.List habilidades = new jade.util.leap.ArrayList();
        for (Vocabulario.LineasDesarrollo linea : habilidadesSet) {
            habilidades.add(linea);
        }
        proyecto.setHabilidadesRequeridas(habilidades);

        // 🔹 2. Obtener recursos estimados basados en esas líneas de desarrollo
        Set<Vocabulario.RecursoDesarrollo> recursosSet = new HashSet<>();
        for (int i = 0; i < habilidades.size(); i++) {
            Vocabulario.LineasDesarrollo habilidad = (Vocabulario.LineasDesarrollo) habilidades.get(i);
            recursosSet.addAll(Vocabulario.RecursoDesarrollo.getRecursosParaEspecialidad(habilidad));
        }

        // 🔹 3. Crear RecursoProyecto para cada recurso asociado
        jade.util.leap.List recursos = new jade.util.leap.ArrayList();
        for (Vocabulario.RecursoDesarrollo tipo : recursosSet) {
            int cantidad = 1 + random.nextInt(3); // Entre 1 y 3 unidades
            int horasEstimadas = tipo.getTiempoUsoHoras(); // Usamos el dato del enum

            RecursoProyecto recurso = new RecursoProyecto(tipo, cantidad, horasEstimadas);
            recursos.add(recurso);
        }

        proyecto.setRecursosEstimados(recursos);

        // Presupuesto aleatorio
        proyecto.setPresupuesto(1000 + random.nextDouble() * 4000); // entre 1000 y 5000

        return proyecto;
    }

    /**
     * Metodo que crea un proyecto en caso de que no haya ninguno rechazado anteriormente hasta un
     * máximo de 3 veces
     * @return
     */
    public ProponerProyecto getProyecto() {

        ProponerProyecto p;

        if ( !agente.getPropuestasRechazadas().isEmpty() ) {
            p = agente.getPropuestasRechazadas().peek();

            if ( agente.getIntentosProyecto(p.getIdProyecto()) >= 3){
                agente.getPropuestasRechazadas().poll();
                p = generarProyectoAleatorio();
            }
            else{
                p = agente.getPropuestasRechazadas().poll();
            }
        }
        else{
            p = generarProyectoAleatorio();
        }
        return p;
    }

}