package es.ujaen.ssmmaa.onto.gui;

import javax.swing.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Componente que muestra información de un agente específico
 */
public class AgenteInfoComponent extends JPanel {
    private String nombreAgente;
    private String tipoAgente;
    private JLabel estadoLabel;
    private JLabel ultimaActividadLabel;
    private JLabel tiempoActivoLabel;
    private Date fechaInicio;
    private SimpleDateFormat timeFormat;

    public AgenteInfoComponent(String nombreAgente, String tipoAgente) {
        this.nombreAgente = nombreAgente;
        this.tipoAgente = tipoAgente;
        this.fechaInicio = new Date();
        this.timeFormat = new SimpleDateFormat("HH:mm:ss");
        initializeComponents();
        setupLayout();
    }

    private void initializeComponents() {
        setBorder(BorderFactory.createTitledBorder(nombreAgente));
        setBackground(Color.WHITE);
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        setPreferredSize(new Dimension(0, 100));

        estadoLabel = new JLabel("Activo");
        estadoLabel.setForeground(new Color(0, 128, 0));
        estadoLabel.setFont(estadoLabel.getFont().deriveFont(Font.BOLD));

        ultimaActividadLabel = new JLabel("Iniciado");
        ultimaActividadLabel.setFont(ultimaActividadLabel.getFont().deriveFont(Font.ITALIC, 11f));

        tiempoActivoLabel = new JLabel("0 min");
        tiempoActivoLabel.setFont(tiempoActivoLabel.getFont().deriveFont(10f));
        tiempoActivoLabel.setForeground(Color.GRAY);
    }

    private void setupLayout() {
        setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(2, 5, 2, 5);

        // Fila 1: Tipo y Estado
        gbc.gridx = 0; gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.WEST;
        add(new JLabel("Tipo: " + tipoAgente), gbc);

        gbc.gridx = 1;
        gbc.anchor = GridBagConstraints.EAST;
        add(estadoLabel, gbc);

        // Fila 2: Última actividad
        gbc.gridx = 0; gbc.gridy = 1;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.WEST;
        add(ultimaActividadLabel, gbc);

        // Fila 3: Tiempo activo
        gbc.gridy = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        add(tiempoActivoLabel, gbc);
    }

    public void actualizarEstado(String nuevoEstado) {
        SwingUtilities.invokeLater(() -> {
            estadoLabel.setText(nuevoEstado);

            // Actualizar color según el estado
            if (nuevoEstado.toLowerCase().contains("error")) {
                estadoLabel.setForeground(Color.RED);
            } else if (nuevoEstado.toLowerCase().contains("ocupado") || nuevoEstado.toLowerCase().contains("trabajando")) {
                estadoLabel.setForeground(Color.ORANGE);
            } else if (nuevoEstado.toLowerCase().contains("completado") || nuevoEstado.toLowerCase().contains("terminado")) {
                estadoLabel.setForeground(new Color(0, 150, 0));
            } else {
                estadoLabel.setForeground(new Color(0, 128, 0));
            }

            actualizarTiempoActivo();
        });
    }

    public void notificarActividad(String actividad) {
        SwingUtilities.invokeLater(() -> {
            ultimaActividadLabel.setText("Última: " + actividad);
            actualizarTiempoActivo();
        });
    }

    private void actualizarTiempoActivo() {
        long tiempoMs = new Date().getTime() - fechaInicio.getTime();
        long minutos = tiempoMs / (1000 * 60);
        tiempoActivoLabel.setText(minutos + " min activo");
    }

    public String getNombreAgente() {
        return nombreAgente;
    }

    public String getTipoAgente() {
        return tipoAgente;
    }
}
