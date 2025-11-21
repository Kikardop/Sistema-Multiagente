package es.ujaen.ssmmaa.onto.gui;

import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.gui.ProyectoComponent;
import es.ujaen.ssmmaa.onto.soporte.MensajeProyecto;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Panel que muestra la vista de proyectos similar a la imagen de referencia
 */
public class ProyectosPanel extends JPanel {
    private JScrollPane scrollPane;
    private JPanel proyectosContainer;
    private Map<String, ProyectoComponent> proyectos;
    private JLabel countLabel;

    public ProyectosPanel() {
        this.proyectos = new HashMap<>();
        initializeComponents();
        setupLayout();
    }

    private void initializeComponents() {
        proyectosContainer = new JPanel();
        proyectosContainer.setLayout(new BoxLayout(proyectosContainer, BoxLayout.Y_AXIS));
        proyectosContainer.setBackground(Color.WHITE);

        scrollPane = new JScrollPane(proyectosContainer);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    }

    private void setupLayout() {
        setLayout(new BorderLayout());
        add(scrollPane, BorderLayout.CENTER);

        // Panel de información superior
        JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        infoPanel.setBackground(new Color(240, 240, 240));
        infoPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        JLabel titleLabel = new JLabel("Proyectos Activos: ");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 12f));
        infoPanel.add(titleLabel);

        countLabel = new JLabel("0");
        countLabel.setFont(countLabel.getFont().deriveFont(Font.BOLD, 12f));
        countLabel.setForeground(new Color(0, 100, 0));
        infoPanel.add(countLabel);

        // Agregar separador visual
        infoPanel.add(Box.createHorizontalStrut(20));

        JLabel statusLabel = new JLabel("Estado: Activo");
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.ITALIC, 11f));
        statusLabel.setForeground(Color.GRAY);
        infoPanel.add(statusLabel);

        add(infoPanel, BorderLayout.NORTH);
    }

    // Método sobrecargado para agregar proyecto con líneas de desarrollo específicas
    public void agregarProyecto(MensajeProyecto mensajeProyecto, Set<Vocabulario.LineasDesarrollo> lineasDesarrollo) {
        String idProyecto = mensajeProyecto.getPropuesta().getIdProyecto();

        if (!proyectos.containsKey(idProyecto)) {
            ProyectoComponent proyectoComp = new ProyectoComponent(mensajeProyecto, lineasDesarrollo);
            proyectos.put(idProyecto, proyectoComp);

            proyectosContainer.add(proyectoComp);
            proyectosContainer.add(Box.createVerticalStrut(10));

            actualizarContador();
            revalidate();
            repaint();
        }
    }

    public void agregarProyecto(MensajeProyecto mensajeProyecto) {
        String idProyecto = mensajeProyecto.getPropuesta().getIdProyecto();

        if (!proyectos.containsKey(idProyecto)) {
            ProyectoComponent proyectoComp = new ProyectoComponent(mensajeProyecto);
            proyectos.put(idProyecto, proyectoComp);

            proyectosContainer.add(proyectoComp);
            proyectosContainer.add(Box.createVerticalStrut(10));

            actualizarContador();
            revalidate();
            repaint();
        }
    }

    public void addMensajeProyecto(String idProyecto, String mensaje) {
        ProyectoComponent proyecto = proyectos.get(idProyecto);
        if (proyecto != null) {
            proyecto.addMensaje(mensaje);
        }
    }

    public void actualizarProgreso(String idProyecto, int progreso) {
        ProyectoComponent proyecto = proyectos.get(idProyecto);
        if (proyecto != null) {
            proyecto.actualizarProgreso(progreso);
        }
    }

    public void actualizarEstado(String idProyecto, String estado) {
        ProyectoComponent proyecto = proyectos.get(idProyecto);
        if (proyecto != null) {
            proyecto.actualizarEstado(estado);
        }
    }

    public void actualizarRecursos(String idProyecto, String recursos) {
        ProyectoComponent proyecto = proyectos.get(idProyecto);
        if (proyecto != null) {
            proyecto.actualizarRecursos(recursos);
        }
    }

    // Método para actualizar líneas de desarrollo específicas
    public void actualizarLineaDesarrollo(String idProyecto, String idLinea, String desarrollador, int progreso, String recursos) {
        ProyectoComponent proyecto = proyectos.get(idProyecto);
        if (proyecto != null) {
            proyecto.actualizarLineaDesarrollo(idLinea, desarrollador, progreso, recursos);
        }
    }

    private void actualizarContador() {
        if (countLabel != null) {
            countLabel.setText(String.valueOf(proyectos.size()));
        }
    }

    // Método para obtener el número de proyectos (útil para estadísticas)
    public int getNumeroProyectos() {
        return proyectos.size();
    }

    // Método para limpiar todos los proyectos
    public void limpiarProyectos() {
        proyectos.clear();
        proyectosContainer.removeAll();
        actualizarContador();
        revalidate();
        repaint();
    }

    // Método para obtener un proyecto específico
    public ProyectoComponent getProyecto(String idProyecto) {
        return proyectos.get(idProyecto);
    }
}
