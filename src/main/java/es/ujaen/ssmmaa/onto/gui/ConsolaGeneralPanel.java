package es.ujaen.ssmmaa.onto.gui;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Panel de consola general que muestra todos los mensajes del sistema
 */
public class ConsolaGeneralPanel extends JPanel {
    private JTextPane textPane;
    private StyledDocument document;
    private JScrollPane scrollPane;
    private SimpleDateFormat timeFormat;

    // Estilos para diferentes tipos de mensajes
    private Style defaultStyle;
    private Style errorStyle;
    private Style infoStyle;
    private Style successStyle;

    public ConsolaGeneralPanel() {
        this.timeFormat = new SimpleDateFormat("HH:mm:ss");
        initializeComponents();
        setupStyles();
        setupLayout();
    }

    private void initializeComponents() {
        textPane = new JTextPane();
        textPane.setEditable(false);
        textPane.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        textPane.setBackground(new Color(248, 248, 248));

        document = textPane.getStyledDocument();

        scrollPane = new JScrollPane(textPane);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
    }

    private void setupStyles() {
        defaultStyle = textPane.addStyle("default", null);
        StyleConstants.setForeground(defaultStyle, Color.BLACK);

        errorStyle = textPane.addStyle("error", null);
        StyleConstants.setForeground(errorStyle, Color.RED);
        StyleConstants.setBold(errorStyle, true);

        infoStyle = textPane.addStyle("info", null);
        StyleConstants.setForeground(infoStyle, Color.BLUE);

        successStyle = textPane.addStyle("success", null);
        StyleConstants.setForeground(successStyle, new Color(0, 128, 0));
    }

    private void setupLayout() {
        setLayout(new BorderLayout());

        // Panel superior con controles
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        controlPanel.setBackground(new Color(240, 240, 240));

        JButton clearButton = new JButton("Limpiar");
        clearButton.addActionListener(e -> limpiarConsola());
        controlPanel.add(clearButton);

        add(controlPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
    }

    public void addMensaje(String mensaje) {
        try {
            String timestamp = timeFormat.format(new Date());
            String mensajeCompleto = "[" + timestamp + "] " + mensaje + "\n";

            Style style = determinarEstilo(mensaje);
            document.insertString(document.getLength(), mensajeCompleto, style);

            // Auto-scroll al final
            textPane.setCaretPosition(document.getLength());

        } catch (BadLocationException e) {
            e.printStackTrace();
        }
    }

    private Style determinarEstilo(String mensaje) {
        String mensajeLower = mensaje.toLowerCase();

        if (mensajeLower.contains("error") || mensajeLower.contains("excepción") || mensajeLower.contains("❌")) {
            return errorStyle;
        } else if (mensajeLower.contains("info") || mensajeLower.contains("iniciado") || mensajeLower.contains("📊") || mensajeLower.contains("📋")) {
            return infoStyle;
        } else if (mensajeLower.contains("éxito") || mensajeLower.contains("completado") || mensajeLower.contains("✅") || mensajeLower.contains("🎉")) {
            return successStyle;
        }

        return defaultStyle;
    }

    private void limpiarConsola() {
        try {
            document.remove(0, document.getLength());
            addMensaje("Consola limpiada");
        } catch (BadLocationException e) {
            e.printStackTrace();
        }
    }
}
