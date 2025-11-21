package es.ujaen.ssmmaa.onto.gui;

import javax.swing.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Barra de estado en la parte inferior de la interfaz
 */
public class StatusBarComponent extends JPanel {
    private JLabel statusLabel;
    private JLabel timeLabel;
    private JLabel agentCountLabel;
    private Timer timer;

    public enum StatusType {
        INFO, SUCCESS, WARNING, ERROR
    }

    public StatusBarComponent() {
        initializeComponents();
        setupLayout();
        startTimer();
    }

    private void initializeComponents() {
        setBorder(BorderFactory.createEtchedBorder());
        setBackground(new Color(240, 240, 240));
        
        statusLabel = new JLabel("Sistema iniciando...");
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.PLAIN, 11f));
        
        timeLabel = new JLabel();
        timeLabel.setFont(timeLabel.getFont().deriveFont(Font.PLAIN, 11f));
        
        agentCountLabel = new JLabel("Agentes: 0");
        agentCountLabel.setFont(agentCountLabel.getFont().deriveFont(Font.PLAIN, 11f));
    }

    private void setupLayout() {
        setLayout(new BorderLayout());
        
        add(statusLabel, BorderLayout.WEST);
        add(timeLabel, BorderLayout.CENTER);
        add(agentCountLabel, BorderLayout.EAST);
    }

    private void startTimer() {
        timer = new Timer(1000, e -> {
            timeLabel.setText(new SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(new Date()));
        });
        timer.start();
    }

    public void updateStatus(String mensaje, StatusType tipo) {
        statusLabel.setText(mensaje);
        
        switch (tipo) {
            case ERROR:
                statusLabel.setForeground(Color.RED);
                break;
            case WARNING:
                statusLabel.setForeground(Color.ORANGE);
                break;
            case SUCCESS:
                statusLabel.setForeground(new Color(0, 128, 0));
                break;
            case INFO:
            default:
                statusLabel.setForeground(Color.BLACK);
                break;
        }
    }

    public void updateAgentCount(int count) {
        agentCountLabel.setText("Agentes: " + count);
    }
}