package es.ujaen.ssmmaa.onto.gui;

import es.ujaen.ssmmaa.onto.gui.AgenteInfoComponent;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Panel específico para cada tipo de agente
 */
public class AgentePanel extends JPanel {
    private String tipoAgente;
    private JPanel agentesContainer;
    private JScrollPane scrollPane;
    private Map<String, AgenteInfoComponent> agentesInfo;
    private ConsolaGeneralPanel consolaAgente;
    private JLabel countLabel;

    public AgentePanel(String tipoAgente) {
        this.tipoAgente = tipoAgente;
        this.agentesInfo = new HashMap<>();
        initializeComponents();
        setupLayout();
    }

    private void initializeComponents() {
        agentesContainer = new JPanel();
        agentesContainer.setLayout(new BoxLayout(agentesContainer, BoxLayout.Y_AXIS));
        agentesContainer.setBackground(Color.WHITE);

        scrollPane = new JScrollPane(agentesContainer);
        scrollPane.setPreferredSize(new Dimension(400, 300));

        consolaAgente = new ConsolaGeneralPanel();

        countLabel = new JLabel("0");
        countLabel.setFont(countLabel.getFont().deriveFont(Font.BOLD));
        countLabel.setForeground(new Color(0, 100, 0));
    }

    private void setupLayout() {
        setLayout(new BorderLayout());

        // Panel superior con información del tipo de agente
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(new Color(230, 230, 250));
        headerPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel titleLabel = new JLabel("Agentes de tipo: " + tipoAgente);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 16f));
        headerPanel.add(titleLabel, BorderLayout.WEST);

        JPanel countPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        countPanel.setOpaque(false);
        countPanel.add(new JLabel("Activos: "));
        countPanel.add(countLabel);
        headerPanel.add(countPanel, BorderLayout.EAST);

        add(headerPanel, BorderLayout.NORTH);

        // Panel central dividido
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setLeftComponent(createAgentesInfoPanel());
        splitPane.setRightComponent(createConsolaPanel());
        splitPane.setDividerLocation(400);
        splitPane.setResizeWeight(0.5);

        add(splitPane, BorderLayout.CENTER);
    }

    private JPanel createAgentesInfoPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Información de Agentes"));
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createConsolaPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Consola Específica"));
        panel.add(consolaAgente, BorderLayout.CENTER);
        return panel;
    }

    public void registrarAgente(String nombreAgente) {
        SwingUtilities.invokeLater(() -> {
            if (!agentesInfo.containsKey(nombreAgente)) {
                AgenteInfoComponent info = new AgenteInfoComponent(nombreAgente, tipoAgente);
                agentesInfo.put(nombreAgente, info);
                agentesContainer.add(info);
                agentesContainer.add(Box.createVerticalStrut(5));
                actualizarContador();
                revalidate();
                repaint();
            }
        });
    }

    public void actualizarEstado(String nombreAgente, String estado) {
        SwingUtilities.invokeLater(() -> {
            AgenteInfoComponent info = agentesInfo.get(nombreAgente);
            if (info == null) {
                // Si no existe, lo creamos
                registrarAgente(nombreAgente);
                info = agentesInfo.get(nombreAgente);
            }
            if (info != null) {
                info.actualizarEstado(estado);
            }
        });
    }

    public void notificarActividad(String nombreAgente, String actividad) {
        SwingUtilities.invokeLater(() -> {
            AgenteInfoComponent info = agentesInfo.get(nombreAgente);
            if (info != null) {
                info.notificarActividad(actividad);
            }
            addMensaje("[" + nombreAgente + "] " + actividad);
        });
    }

    public void addMensaje(String mensaje) {
        consolaAgente.addMensaje(mensaje);
    }

    public int getNumeroAgentes() {
        return agentesInfo.size();
    }

    private void actualizarContador() {
        if (countLabel != null) {
            countLabel.setText(String.valueOf(agentesInfo.size()));
        }
    }
}
