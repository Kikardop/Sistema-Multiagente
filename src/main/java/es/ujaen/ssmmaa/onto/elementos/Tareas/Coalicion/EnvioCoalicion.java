package es.ujaen.ssmmaa.onto.elementos.Tareas.Coalicion;

import es.ujaen.ssmmaa.onto.Agentes.AgenteCoordinador;
import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerCoalicion;
import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerProyecto;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.onto.basic.Action;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.domain.FIPANames;
import jade.lang.acl.ACLMessage;

import java.util.Date;
import java.util.Random;
import java.util.UUID;

public class EnvioCoalicion extends OneShotBehaviour {

    private AgenteCoordinador agente;
    private Ontology ontology;
    private Codec codec;
    private ContentManager contentManager;
    private ProponerProyecto proyecto;
    private static final int TIME_OUT = 3000;

    public EnvioCoalicion(Agent a, ProponerProyecto pp) {
        super(a);
        agente = (AgenteCoordinador) a;
        codec = new SLCodec();
        ontology = OntoGestionProyectos.getInstance();
        contentManager = agente.getContentManager();
        contentManager.registerLanguage(codec);
        contentManager.registerOntology(ontology);
        proyecto = pp;
    }

    @Override
    public void action() {

        ACLMessage msg = new ACLMessage(ACLMessage.CFP);
        Random rand = new Random();

        Vocabulario.Prioridad [] valores = Vocabulario.Prioridad.values();

        msg.setOntology(ontology.getName());
        msg.setLanguage(codec.getName());
        msg.setProtocol(FIPANames.InteractionProtocol.FIPA_CONTRACT_NET);
        Date respuesta = new Date(System.currentTimeMillis() + TIME_OUT);
        msg.setReplyByDate(respuesta);

        try{
            msg.setPerformative(ACLMessage.CFP);

            msg.addReceiver(buscaAgentePorNombreServicio(Vocabulario.NombreServicio.DESARROLLO.name()));
            msg.addReceiver(buscaAgentePorNombreServicio(Vocabulario.NombreServicio.DESARROLLO.name()));
            msg.addReceiver(buscaAgentePorNombreServicio(Vocabulario.NombreServicio.RECURSOS.name()));
            msg.addReceiver(buscaAgentePorNombreServicio(Vocabulario.NombreServicio.DECISION.name()));

            ProponerCoalicion proponerCoalicion = new ProponerCoalicion(
                    UUID.randomUUID().toString(),
                    proyecto.getIdProyecto(),
                    valores[rand.nextInt(valores.length)],
                    proyecto.getHabilidadesRequeridas(),
                    new Date(),
                    new Date(new Date().getTime() + 10000) );
            agente.getCoalicionMap().put(proponerCoalicion.getIdProyecto(), proponerCoalicion);
            contentManager.fillContent(msg, new Action(agente.getAID(),proponerCoalicion) );

            agente.addBehaviour(new Coalicion(agente,msg, proyecto));
        }
        catch (OntologyException | Codec.CodecException e) {
            System.err.println("Error de ontología: recursosAsignar no cumple alguna de las condiciones.");
            e.printStackTrace();
        } catch (Exception e){
            System.out.println("Excepción captada en el método [EnvioCoalicion] \n" + e.getMessage());
        }
    }

    public AID buscaAgentePorNombreServicio(String nombreServicio) {

        Random r = new Random();
        int index;
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType(Vocabulario.TIPO_SERVICIO);
        sd.setName(nombreServicio);
        template.addServices(sd);

        try {
            DFAgentDescription[] result = DFService.search(agente, template);
            if (result.length > 0) {
                index = r.nextInt(result.length);
                return result[index].getName(); // El primer agente que coincide
            }
        } catch (FIPAException e) {
            System.out.println("Agente No encontrado");
            e.printStackTrace();
        }

        return null; // No encontrado
    }
}
