package es.ujaen.ssmmaa.onto.gui;

import javax.swing.*;
import java.awt.*;

/**
 * Componente que representa una línea de desarrollo dentro de un proyecto
 */
public class LineaDesarrolloComponent extends JPanel {
    private String idLinea;
    private JLabel desarrolladorLabel;
    private JProgressBar progressBar;
    private JLabel recursosLabel;

    public LineaDesarrolloComponent(String idLinea) {
        this.idLinea = idLinea;
        initializeComponents();
        setupLayout();
    }

    private void initializeComponents() {
        setBorder(BorderFactory.createEtchedBorder());
        setBackground(new Color(250, 250, 250));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        setPreferredSize(new Dimension(0, 80));

        desarrolladorLabel = new JLabel("Sin asignar");
        desarrolladorLabel.setFont(desarrolladorLabel.getFont().deriveFont(Font.PLAIN, 11f));

        progressBar = new JProgressBar(0, 100);
        progressBar.setStringPainted(true);
        progressBar.setString("0 %");
        progressBar.setPreferredSize(new Dimension(150, 20));

        recursosLabel = new JLabel("Sin recursos asignados");
        recursosLabel.setFont(recursosLabel.getFont().deriveFont(Font.ITALIC, 10f));
        recursosLabel.setForeground(Color.GRAY);
    }

    private void setupLayout() {
        setLayout(new BorderLayout(5, 2));

        // Panel superior con ID y desarrollador
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);

        JLabel idLabel = new JLabel("ID: " + idLinea);
        idLabel.setFont(idLabel.getFont().deriveFont(Font.BOLD, 12f));
        topPanel.add(idLabel, BorderLayout.WEST);

        JPanel devPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        devPanel.setOpaque(false);
        devPanel.add(new JLabel("Desarrollador: "));
        devPanel.add(desarrolladorLabel);
        topPanel.add(devPanel, BorderLayout.EAST);

        add(topPanel, BorderLayout.NORTH);

        // Panel central con progreso
        JPanel centerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        centerPanel.setOpaque(false);
        centerPanel.add(progressBar);
        add(centerPanel, BorderLayout.CENTER);

        // Panel inferior con recursos
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setOpaque(false);
        bottomPanel.add(new JLabel("Recursos Asignados"), BorderLayout.WEST);
        bottomPanel.add(recursosLabel, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    public void setDesarrollador(String desarrollador) {
        SwingUtilities.invokeLater(() -> {
            desarrolladorLabel.setText(desarrollador != null ? desarrollador : "Sin asignar");
        });
    }

    public void actualizarProgreso(int progreso) {
        SwingUtilities.invokeLater(() -> {
            // VALIDAR PROGRESO MÁXIMO AL 100%
            int progresoValidado = Math.min(progreso, 100);

            if (progreso > 100) {
                System.out.println(String.format("⚠️ Progreso de línea %s excede 100%% (%d%%) - Limitando a 100%%",
                        idLinea, progreso));
            }

            progressBar.setValue(progresoValidado);
            progressBar.setString(progresoValidado + " %");

            // Cambiar color según progreso
            if (progresoValidado >= 100) {
                progressBar.setForeground(new Color(0, 150, 0));
            } else if (progresoValidado >= 50) {
                progressBar.setForeground(new Color(0, 100, 200));
            } else {
                progressBar.setForeground(new Color(255, 100, 0));
            }
        });
    }

    public void setRecursos(String recursos) {
        SwingUtilities.invokeLater(() -> {
            recursosLabel.setText(recursos != null ? recursos : "Sin recursos asignados");
            recursosLabel.setForeground(
                    (recursos == null || recursos.equals("Sin recursos asignados")) ?
                            Color.GRAY : Color.BLACK
            );
        });
    }

    public String getIdLinea() {
        return idLinea;
    }

    public int getProgreso() {
        return progressBar.getValue();
    }
}
