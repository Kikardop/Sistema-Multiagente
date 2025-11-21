package es.ujaen.ssmmaa.onto.gui;

import es.ujaen.ssmmaa.onto.Agentes.AgenteInterfaz;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.soporte.MensajeProyecto;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Interfaz principal del sistema multiagente de gestión de proyectos
 */
public class Interfaz extends JFrame {
    private AgenteInterfaz agente;
    private JTabbedPane tabbedPane;
    private ConsolaGeneralPanel consolaGeneral;
    private ProyectosPanel proyectosPanel;
    private Map<String, AgentePanel> agentePanels;
    private StatusBarComponent statusBar;

    // Tipos de agentes conocidos
    private static final String[] TIPOS_AGENTES = {
            "AgenteCoordinador", "AgenteDecision", "AgenteRecursos", "AgenteTarea"
    };

    public Interfaz(AgenteInterfaz agente) {
        this.agente = agente;
        this.agentePanels = new HashMap<>();
        initializeComponents();
        setupLayout();
        setupEventHandlers();
    }

    private void initializeComponents() {
        setTitle("Sistema Multiagente - Gestión de Proyectos Software");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);

        // Crear componentes principales
        tabbedPane = new JTabbedPane();
        consolaGeneral = new ConsolaGeneralPanel();
        proyectosPanel = new ProyectosPanel();
        statusBar = new StatusBarComponent();

        // Crear paneles para cada tipo de agente
        for (String tipoAgente : TIPOS_AGENTES) {
            agentePanels.put(tipoAgente, new AgentePanel(tipoAgente));
        }
    }

    private void setupLayout() {
        setLayout(new BorderLayout());

        // Agregar pestañas
        tabbedPane.addTab("Proyectos", new ImageIcon(), proyectosPanel, "Vista de proyectos activos");
        tabbedPane.addTab("Consola General", new ImageIcon(), consolaGeneral, "Mensajes del sistema");

        // Agregar pestañas de agentes
        for (Map.Entry<String, AgentePanel> entry : agentePanels.entrySet()) {
            tabbedPane.addTab(entry.getKey(), entry.getValue());
        }

        add(tabbedPane, BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);
    }

    private void setupEventHandlers() {
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                int option = JOptionPane.showConfirmDialog(
                        Interfaz.this,
                        "¿Está seguro de que desea cerrar el sistema?",
                        "Confirmar cierre",
                        JOptionPane.YES_NO_OPTION
                );
                if (option == JOptionPane.YES_OPTION) {
                    agente.doDelete();
                    System.exit(0);
                }
            }
        });
    }

    public void activarGui() {
        SwingUtilities.invokeLater(() -> {
            setVisible(true);
            logConsola("Sistema multiagente iniciado correctamente");
            statusBar.updateStatus("Sistema activo", StatusBarComponent.StatusType.SUCCESS);
        });
    }

    // Método sobrecargado para agregar proyecto con líneas de desarrollo
    public void agregarProyecto(MensajeProyecto mensajeProyecto, Set<Vocabulario.LineasDesarrollo> lineasDesarrollo) {
        SwingUtilities.invokeLater(() -> {
            proyectosPanel.agregarProyecto(mensajeProyecto, lineasDesarrollo);
            logConsola("Nuevo proyecto agregado: " + mensajeProyecto.getPropuesta().getIdProyecto());
            statusBar.updateStatus("Proyecto agregado", StatusBarComponent.StatusType.INFO);
        });
    }

    public void agregarProyecto(MensajeProyecto mensajeProyecto) {
        SwingUtilities.invokeLater(() -> {
            proyectosPanel.agregarProyecto(mensajeProyecto);
            logConsola("Nuevo proyecto agregado: " + mensajeProyecto.getPropuesta().getIdProyecto());
            statusBar.updateStatus("Proyecto agregado", StatusBarComponent.StatusType.INFO);
        });
    }

    public void addMensaje(String idProyecto, String mensaje) {
        SwingUtilities.invokeLater(() -> {
            proyectosPanel.addMensajeProyecto(idProyecto, mensaje);
            logConsola("[Proyecto " + idProyecto + "] " + mensaje);
        });
    }

    public void logConsola(String mensaje) {
        SwingUtilities.invokeLater(() -> {
            consolaGeneral.addMensaje(mensaje);

            // También agregar a la consola del agente específico si es posible
            String tipoAgente = extraerTipoAgente(mensaje);
            if (tipoAgente != null && agentePanels.containsKey(tipoAgente)) {
                agentePanels.get(tipoAgente).addMensaje(mensaje);
            }
        });
    }

    // ==================== MÉTODOS DE ACTUALIZACIÓN ====================

    public void actualizarProgresoProyecto(String idProyecto, int progreso) {
        SwingUtilities.invokeLater(() -> {
            proyectosPanel.actualizarProgreso(idProyecto, progreso);
            logConsola("📈 Progreso del proyecto " + idProyecto + " actualizado: " + progreso + "%");
        });
    }

    public void actualizarEstadoProyecto(String idProyecto, String estado) {
        SwingUtilities.invokeLater(() -> {
            proyectosPanel.actualizarEstado(idProyecto, estado);
            logConsola("Estado del proyecto " + idProyecto + " actualizado: " + estado);
        });
    }

    public void actualizarRecursosProyecto(String idProyecto, String recursos) {
        SwingUtilities.invokeLater(() -> {
            proyectosPanel.actualizarRecursos(idProyecto, recursos);
        });
    }

    // Método para actualizar líneas de desarrollo específicas
    public void actualizarLineaDesarrollo(String idProyecto, String idLinea, String desarrollador, int progreso, String recursos) {
        SwingUtilities.invokeLater(() -> {
            proyectosPanel.actualizarLineaDesarrollo(idProyecto, idLinea, desarrollador, progreso, recursos);
        });
    }

    public void registrarNuevoAgente(String nombreAgente, String tipoAgente) {
        SwingUtilities.invokeLater(() -> {
            // Crear panel para el tipo de agente si no existe
            if (!agentePanels.containsKey(tipoAgente)) {
                AgentePanel nuevoPanel = new AgentePanel(tipoAgente);
                agentePanels.put(tipoAgente, nuevoPanel);
                tabbedPane.addTab(tipoAgente, nuevoPanel);
            }

            // Registrar el agente específico
            agentePanels.get(tipoAgente).registrarAgente(nombreAgente);
            statusBar.updateAgentCount(contarTotalAgentes());
        });
    }

    public void actualizarEstadoAgente(String nombreAgente, String estado) {
        SwingUtilities.invokeLater(() -> {
            String tipoAgente = extraerTipoAgente(nombreAgente);
            if (tipoAgente != null && agentePanels.containsKey(tipoAgente)) {
                agentePanels.get(tipoAgente).actualizarEstado(nombreAgente, estado);
            }
        });
    }

    public void notificarActividadAgente(String nombreAgente, String actividad) {
        SwingUtilities.invokeLater(() -> {
            String tipoAgente = extraerTipoAgente(nombreAgente);
            if (tipoAgente != null && agentePanels.containsKey(tipoAgente)) {
                agentePanels.get(tipoAgente).notificarActividad(nombreAgente, actividad);
            }
        });
    }

    public void actualizarTarea(String idTarea, String estado, java.util.Date fechaInicio) {
        SwingUtilities.invokeLater(() -> {
            logConsola("Tarea " + idTarea + " - Estado: " + estado +
                    (fechaInicio != null ? " - Inicio: " + fechaInicio : ""));
        });
    }

    public void actualizarContadorAgentes(int total) {
        SwingUtilities.invokeLater(() -> {
            statusBar.updateAgentCount(total);
        });
    }

    // ==================== MÉTODOS DE UTILIDAD ====================

    private String extraerTipoAgente(String mensaje) {
        for (String tipo : TIPOS_AGENTES) {
            if (mensaje.contains(tipo)) {
                return tipo;
            }
        }
        return null;
    }

    private int contarTotalAgentes() {
        int total = 0;
        for (AgentePanel panel : agentePanels.values()) {
            total += panel.getNumeroAgentes();
        }
        return total;
    }
}
