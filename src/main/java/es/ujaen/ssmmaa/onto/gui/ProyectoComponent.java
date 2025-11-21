package es.ujaen.ssmmaa.onto.gui;

import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.soporte.MensajeProyecto;
import es.ujaen.ssmmaa.onto.soporte.Proyecto;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Componente que representa un proyecto individual en la interfaz
 */
public class ProyectoComponent extends JPanel {
    private MensajeProyecto mensajeProyecto;
    private JProgressBar progressBar;
    private JPanel lineasDesarrolloPanel;
    private JTextArea recursosArea;
    private JTextArea mensajesArea;
    private List<LineaDesarrolloComponent> lineasDesarrollo;
    private TitledBorder border;

    // Constructor original para compatibilidad
    public ProyectoComponent(MensajeProyecto mensajeProyecto) {
        this.mensajeProyecto = mensajeProyecto;
        this.lineasDesarrollo = new ArrayList<>();
        initializeComponents();
        setupLayout();
        cargarDatosProyectoDefault();
    }

    // Constructor nuevo que acepta líneas de desarrollo específicas
    public ProyectoComponent(MensajeProyecto mensajeProyecto, Set<Vocabulario.LineasDesarrollo> lineasDesarrolloSet) {
        this.mensajeProyecto = mensajeProyecto;
        this.lineasDesarrollo = new ArrayList<>();
        initializeComponents();
        setupLayout();
        cargarDatosProyecto(lineasDesarrolloSet);
    }

    private void initializeComponents() {
        border = BorderFactory.createTitledBorder(
                BorderFactory.createEtchedBorder(),
                "Proyecto " + mensajeProyecto.getPropuesta().getIdProyecto(),
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font(Font.SANS_SERIF, Font.BOLD, 14)
        );
        setBorder(border);
        setBackground(Color.WHITE);

        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setString("0 %");
        progressBar.setPreferredSize(new Dimension(0, 25));

        lineasDesarrolloPanel = new JPanel();
        lineasDesarrolloPanel.setLayout(new BoxLayout(lineasDesarrolloPanel, BoxLayout.Y_AXIS));
        lineasDesarrolloPanel.setBackground(Color.WHITE);

        recursosArea = new JTextArea("Sin recursos asignados");
        recursosArea.setEditable(false);
        recursosArea.setBackground(new Color(248, 248, 248));
        recursosArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        recursosArea.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        mensajesArea = new JTextArea(5, 30);
        mensajesArea.setEditable(false);
        mensajesArea.setBackground(new Color(248, 248, 248));
        mensajesArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        mensajesArea.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
    }

    private void setupLayout() {
        setLayout(new BorderLayout());

        // Panel superior con progreso
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(Color.WHITE);
        topPanel.add(progressBar, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        // Panel central dividido
        JSplitPane centerSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);

        // Panel izquierdo con líneas de desarrollo
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBorder(BorderFactory.createTitledBorder("Líneas de Desarrollo"));
        leftPanel.setBackground(Color.WHITE);

        JScrollPane lineasScroll = new JScrollPane(lineasDesarrolloPanel);
        lineasScroll.setPreferredSize(new Dimension(400, 150));
        leftPanel.add(lineasScroll, BorderLayout.CENTER);

        // Panel derecho con recursos
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBorder(BorderFactory.createTitledBorder("Recursos"));
        rightPanel.setBackground(Color.WHITE);

        JScrollPane recursosScroll = new JScrollPane(recursosArea);
        recursosScroll.setPreferredSize(new Dimension(300, 150));
        rightPanel.add(recursosScroll, BorderLayout.CENTER);

        centerSplit.setLeftComponent(leftPanel);
        centerSplit.setRightComponent(rightPanel);
        centerSplit.setDividerLocation(400);
        centerSplit.setResizeWeight(0.6);

        add(centerSplit, BorderLayout.CENTER);

        // Panel inferior con mensajes
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBorder(BorderFactory.createTitledBorder("Mensajes:"));
        bottomPanel.setBackground(Color.WHITE);

        JScrollPane mensajesScroll = new JScrollPane(mensajesArea);
        mensajesScroll.setPreferredSize(new Dimension(0, 120));
        bottomPanel.add(mensajesScroll, BorderLayout.CENTER);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    // Método para cargar datos con líneas específicas
    private void cargarDatosProyecto(Set<Vocabulario.LineasDesarrollo> lineasDesarrolloSet) {
        // Crear líneas de desarrollo basadas en las líneas reales del proyecto
        for (Vocabulario.LineasDesarrollo linea : lineasDesarrolloSet) {
            LineaDesarrolloComponent lineaComp = new LineaDesarrolloComponent(linea.name());
            lineasDesarrollo.add(lineaComp);
            lineasDesarrolloPanel.add(lineaComp);
            lineasDesarrolloPanel.add(Box.createVerticalStrut(5));
        }

        // Cargar mensajes existentes
        cargarMensajesExistentes();
    }

    // Método para cargar datos por defecto (compatibilidad)
    private void cargarDatosProyectoDefault() {
        // Crear líneas de desarrollo de ejemplo (para compatibilidad)
        String[] lineas = {"IA_ML", "QA", "CLOUD"};
        for (String linea : lineas) {
            LineaDesarrolloComponent lineaComp = new LineaDesarrolloComponent(linea);
            lineasDesarrollo.add(lineaComp);
            lineasDesarrolloPanel.add(lineaComp);
            lineasDesarrolloPanel.add(Box.createVerticalStrut(5));
        }

        // Cargar mensajes existentes
        cargarMensajesExistentes();
    }

    private void cargarMensajesExistentes() {
        if (mensajeProyecto.getListaMensajes() != null) {
            for (String mensaje : mensajeProyecto.getListaMensajes()) {
                addMensaje(mensaje);
            }
        }
    }

    public void addMensaje(String mensaje) {
        SwingUtilities.invokeLater(() -> {
            mensajesArea.append(mensaje + "\n");
            mensajesArea.setCaretPosition(mensajesArea.getDocument().getLength());
        });
    }

    public void actualizarProgreso(int progreso) {
        SwingUtilities.invokeLater(() -> {
            // VALIDAR PROGRESO MÁXIMO AL 100%
            int progresoValidado = Math.min(progreso, 100);

            if (progreso > 100) {
                System.out.println(String.format("⚠️ Progreso de proyecto %s excede 100%% (%d%%) - Limitando a 100%%",
                        getIdProyecto(), progreso));
            }

            progressBar.setValue(progresoValidado);
            progressBar.setString(progresoValidado + " %");

            // Cambiar color según el progreso
            if (progresoValidado >= 100) {
                progressBar.setForeground(new Color(0, 150, 0));
            } else if (progresoValidado >= 75) {
                progressBar.setForeground(new Color(0, 100, 200));
            } else if (progresoValidado >= 50) {
                progressBar.setForeground(new Color(255, 165, 0));
            } else {
                progressBar.setForeground(new Color(200, 50, 50));
            }
        });
    }

    public void actualizarEstado(String nuevoEstado) {
        SwingUtilities.invokeLater(() -> {
            border.setTitle("Proyecto " + mensajeProyecto.getPropuesta().getIdProyecto() + " - " + nuevoEstado);
            repaint();
            addMensaje("Estado actualizado: " + nuevoEstado);
        });
    }

    public void actualizarRecursos(String recursos) {
        SwingUtilities.invokeLater(() -> {
            recursosArea.setText(recursos);
        });
    }

    public void actualizarLineaDesarrollo(String idLinea, String desarrollador, int progreso, String recursos) {
        SwingUtilities.invokeLater(() -> {
            for (LineaDesarrolloComponent linea : lineasDesarrollo) {
                if (linea.getIdLinea().equals(idLinea)) {
                    if (desarrollador != null) {
                        linea.setDesarrollador(desarrollador);
                    }
                    if (progreso >= 0) {
                        linea.actualizarProgreso(progreso);
                    }
                    if (recursos != null) {
                        linea.setRecursos(recursos);
                    }
                    break;
                }
            }
        });
    }

    public String getIdProyecto() {
        return mensajeProyecto.getPropuesta().getIdProyecto();
    }
}
