package es.ujaen.ssmmaa.onto.Agentes;

import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.Vocabulario;


import es.ujaen.ssmmaa.onto.soporte.ContenedorAgentes;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.Agent;
import jade.core.MicroRuntime;
import jade.core.behaviours.OneShotBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import jade.core.AID;
import jade.wrapper.AgentController;
import jade.wrapper.ContainerController;
import jade.wrapper.StaleProxyException;

public class AgenteMonitor extends Agent{

    private final ContentManager contentManager = getContentManager();
    private final Codec codec = new SLCodec();

    private Ontology ontologia;
    private static final Logger LOGGER = Logger.getLogger(AgenteMonitor.class.getName());
    private ArrayList<ContenedorAgentes> agentes;
    private File archivoConfig;


    @Override
    protected void setup(){

        agentes = new ArrayList<>();
        archivoConfig = new File("archivoConfig.txt");
        leerArchivoConfiguracionAgentes();

        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType(Vocabulario.TIPO_SERVICIO);
        sd.setName(Vocabulario.NombreServicio.MONITOR.name());
        dfd.addServices(sd);

        try{
            DFService.register(this,dfd);
        }
        catch (FIPAException fipaException){
            fipaException.printStackTrace();
        }

        ontologia = OntoGestionProyectos.getInstance();

        contentManager.registerLanguage(codec);
        contentManager.registerOntology(ontologia);

        System.out.println("Se inicia la ejecución del agente: " + this.getName());

        addBehaviour(new TareaCrearAgentes());

    }

    private class TareaCrearAgentes extends OneShotBehaviour {

        @Override public void action() {
            ContainerController cc = getContainerController();
            System.out.println("→ Van a crearse " + agentes.size() + " agentes.");
            for (ContenedorAgentes ac : agentes) {
                try {
                    MicroRuntime.startAgent( ac.getNombreAgente(), ac.getTipoAgente(), ac.getArgumentos() );
                    System.out.printf("  • Agente %s arrancado.%n", ac.getNombreAgente());

                } catch (StaleProxyException ex) {
                    LOGGER.log(Level.SEVERE,
                            "Error arrancando agente " + ac.getNombreAgente(),
                            ex);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        }

        }
        private void leerArchivoConfiguracionAgentes() {
            try (BufferedReader br = new BufferedReader(new FileReader(archivoConfig))) {
                String linea;
                while ((linea = br.readLine()) != null) {
                    if (linea.isEmpty()) {
                        continue;
                    }
                    linea = linea.trim();
                    String[] parts = linea.split(":");
                    String nombre = parts[1];
                    String clase = parts[2];
                    Object[] args = new Object[0];
                    if (parts.length > 3) {
                        args = new Object[]{parts[3]};
                    }
                    agentes.add(new ContenedorAgentes(nombre, clase, args));
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

}