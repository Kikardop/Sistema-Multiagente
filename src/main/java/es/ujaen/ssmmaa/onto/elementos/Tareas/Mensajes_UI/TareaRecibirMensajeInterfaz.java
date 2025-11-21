package es.ujaen.ssmmaa.onto.elementos.Tareas.Mensajes_UI;

import es.ujaen.ssmmaa.onto.Agentes.AgenteInterfaz;
import es.ujaen.ssmmaa.onto.elementos.predicados.*;
import es.ujaen.ssmmaa.onto.elementos.acciones.*;
import es.ujaen.ssmmaa.onto.soporte.Proyecto;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

/**
 * Tarea cíclica que recibe mensajes dirigidos al AgenteInterfaz
 * Maneja tanto objetos de la ontología como mensajes de texto
 */
public class TareaRecibirMensajeInterfaz extends CyclicBehaviour {
    // Solo aceptamos performative INFORM
    private final MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.INFORM);
    private AgenteInterfaz agenteInterfaz;

    public TareaRecibirMensajeInterfaz(Agent a) {
        super(a);
        this.agenteInterfaz = (AgenteInterfaz) a;
    }
    @Override
    public void action() {
        ACLMessage msg = myAgent.receive(mt);

        if (msg != null) {
            procesarMensaje(msg);
        } else {
            block();
        }
    }

    /**
     * Procesa el mensaje recibido, determinando si es un objeto serializado o texto
     */
    private void procesarMensaje(ACLMessage msg) {
        Object content = null;
        String txt = null;
        String sender = msg.getSender().getLocalName();

        // Intentamos leer el contenido como objeto primero
        try {
            content = msg.getContentObject();
        } catch (Exception e) {
            // No es objeto serializado, intentamos texto plano
            txt = msg.getContent();
        }

        // Procesar según el tipo de contenido
        if (content != null) {
            procesarObjetoSerializado(content, sender);
        } else if (txt != null && !txt.trim().isEmpty()) {
            procesarMensajeTexto(txt, sender,agenteInterfaz);
        } else {
            System.err.println("Mensaje sin contenido válido recibido de: " + sender);
            ((AgenteInterfaz) myAgent).mostrarEnConsola(
                    "⚠️ Mensaje vacío recibido de " + sender);
        }
    }

    /**
     * Procesa objetos serializados de la ontología
     */
    private void procesarObjetoSerializado(Object content, String sender) {
        AgenteInterfaz agente = (AgenteInterfaz) myAgent;

        try {
            if (content instanceof ProponerProyecto) {
                procesarProponerProyecto((ProponerProyecto) content, sender, agente);

            } else if (content instanceof AsignarTarea) {
                procesarAsignarTarea((AsignarTarea) content, sender, agente);

            } else if (content instanceof AsignarRecursos) {
                procesarAsignarRecursos((AsignarRecursos) content, sender, agente);

            } else if (content instanceof SolicitarRecursos) {
                procesarSolicitarRecursos((SolicitarRecursos) content, sender, agente);

            } else if (content instanceof InfoEstadoTarea) {
                procesarInfoEstadoTarea((InfoEstadoTarea) content, sender, agente);

            } else if (content instanceof AceptacionAsignacionRecursos) {
                procesarAceptacionAsignacionRecursos((AceptacionAsignacionRecursos) content, sender, agente);

            } else if (content instanceof RecursoAsignado) {
                procesarRecursoAsignado((RecursoAsignado) content, sender, agente);

            } else if (content instanceof AceptacionTarea) {
                procesarAceptacionTarea((AceptacionTarea) content, sender, agente);

            } else {
                // Objeto desconocido
                agente.mostrarEnConsola("📦 Objeto desconocido recibido de " + sender +
                        ": " + content.getClass().getSimpleName());
                agente.procesarObjetoOntologia(content);
            }
        } catch (Exception e) {
            System.err.println("Error procesando objeto de " + sender + ": " + e.getMessage());
            agente.mostrarEnConsola("❌ Error procesando mensaje de " + sender + ": " + e.getMessage());
        }
    }

    // ==================== PROCESADORES DE OBJETOS ====================

    private void procesarProponerProyecto(ProponerProyecto propuesta, String sender, AgenteInterfaz agente) {
        agente.procesarProponerProyecto(propuesta);
        agente.notificarActividadAgente(sender,
                "Propuso proyecto " + propuesta.getIdProyecto() + " (" + propuesta.getNombreProyecto() + ")");
    }

    private void procesarAsignarTarea(AsignarTarea asignacion, String sender, AgenteInterfaz agente) {
        agente.procesarAsignarTarea(asignacion);
        agente.notificarActividadAgente(sender,
                "Asignó tarea " + asignacion.getIdTarea() + " al proyecto " + asignacion.getIdProyecto());
    }

    private void procesarAsignarRecursos(AsignarRecursos asignacion, String sender, AgenteInterfaz agente) {
        agente.procesarAsignarRecursos(asignacion);
        agente.notificarActividadAgente(sender,
                "Asignó recursos al proyecto " + asignacion.getIdProyecto());
    }

    private void procesarSolicitarRecursos(SolicitarRecursos solicitud, String sender, AgenteInterfaz agente) {
        agente.procesarSolicitarRecursos(solicitud);
        agente.notificarActividadAgente(sender,
                "Solicitó recursos para tarea " + solicitud.getIdTarea() + " en proyecto " + solicitud.getIdProyecto());
    }

    private void procesarInfoEstadoTarea(InfoEstadoTarea info, String sender, AgenteInterfaz agente) {
        agente.procesarInfoEstadoTarea(info);
        agente.notificarActividadAgente(sender,
                String.format("Reportó estado del proyecto %s (%.2f%%)",
                        info.getIdProyecto(), info.getProgresoGlobalPorcentaje()));
    }

    private void procesarAceptacionAsignacionRecursos(AceptacionAsignacionRecursos aceptacion,
                                                      String sender, AgenteInterfaz agente) {
        agente.procesarAceptacionAsignacionRecursos(aceptacion);
        agente.notificarActividadAgente(sender,
                "Confirmó asignación de recursos para proyecto " + aceptacion.getIdProyecto());
    }

    private void procesarRecursoAsignado(RecursoAsignado recurso, String sender, AgenteInterfaz agente) {
        agente.procesarRecursoAsignado(recurso);
        agente.notificarActividadAgente(sender,
                "Asignó recursos para tarea " + recurso.getIdTarea());
    }

    private void procesarAceptacionTarea(AceptacionTarea aceptacion, String sender, AgenteInterfaz agente) {
        agente.procesarAceptacionTarea(aceptacion);
        agente.notificarActividadAgente(sender,
                "Aceptó tarea " + aceptacion.getIdTarea());
    }

    // ==================== PROCESADORES DE MENSAJES DE TEXTO ====================

    private void procesarMensajeTexto(String txt, String sender, AgenteInterfaz agente) {
        try {
            if (txt.contains("[TareaTerminada]")) {
                procesarMensajeTareaTerminada(txt, sender, agente);

            } else if (txt.contains("[Decision->Interfaz]")) {
                procesarMensajeDecision(txt, sender, agente);

            } else if (txt.contains("[EstadoAgente]")) {
                procesarMensajeEstadoAgente(txt, sender, agente);

            } else if (txt.contains("[NuevoAgente]")) {
                procesarMensajeNuevoAgente(txt, sender, agente);

            } else if (txt.contains("[ProgresoProyecto]")) {
                procesarMensajeProgresoProyecto(txt, sender, agente);

            } else if (txt.contains("[ErrorSistema]")) {
                procesarMensajeError(txt, sender, agente);

            } else if (txt.contains("[ID-AgenteTarea]")) {
                procesarMensajeAsignacionDesarrollador(txt, sender, agente);

            } else {
                // Mensaje general
                agente.procesarMensajeTexto(sender, txt);
            }
        } catch (Exception e) {
            System.err.println("Error procesando mensaje de texto de " + sender + ": " + e.getMessage());
            agente.mostrarEnConsola("❌ Error procesando mensaje de " + sender + ": " + e.getMessage());
        }
    }

    private void procesarMensajeAsignacionDesarrollador(String txt, String sender, AgenteInterfaz agente) {
        try {
            agente.mostrarEnConsola(String.format("👤 Mensaje de asignación recibido de %s: %s", sender, txt));

            // Verificar que el mensaje tiene el formato correcto
            if (txt.contains("[ID-AgenteTarea]:") && txt.contains("[ID-Proyecto]:") &&
                    txt.contains("[") && txt.endsWith("]")) {
                agente.procesarMensajeTexto(sender, txt);
            } else {
                agente.mostrarEnConsola(String.format("⚠️ Formato de mensaje incorrecto. Esperado: '[ID-AgenteTarea]: nombre [ID-Proyecto]: idProyecto [LINEA_DESARROLLO]'"));
                agente.mostrarEnConsola(String.format("   Recibido: %s", txt));
            }
        } catch (Exception e) {
            System.err.println("Error procesando asignación de desarrollador: " + e.getMessage());
            agente.mostrarEnConsola("❌ Error procesando asignación de desarrollador de " + sender + ": " + e.getMessage());
        }
    }

    private void procesarMensajeTareaTerminada(String txt, String sender, AgenteInterfaz agente) {
        try {
            String sinPrefijo = txt.substring("[TareaTerminada]".length()).trim();
            String[] partes = sinPrefijo.split(":", 3);

            if (partes.length >= 3) {
                String idProyecto = partes[0].trim();
                String agenteEjecutor = partes[1].trim();
                String mensajeTarea = partes[2].trim();

                agente.mostrarMensaje(idProyecto, "✅ Tarea completada por " + agenteEjecutor + ": " + mensajeTarea);
                agente.notificarActividadAgente(agenteEjecutor, "Completó tarea en proyecto " + idProyecto);
                agente.mostrarEnConsola("✅ Tarea terminada en proyecto " + idProyecto + " por " + agenteEjecutor);
            } else {
                System.err.println("Mensaje [TareaTerminada] mal formado: " + txt);
                agente.mostrarEnConsola("⚠️ Mensaje de tarea terminada mal formado de " + sender);
            }
        } catch (Exception e) {
            System.err.println("Error procesando [TareaTerminada]: " + e.getMessage());
        }
    }

    private void procesarMensajeDecision(String txt, String sender, AgenteInterfaz agente) {
        String decision = txt.replace("[Decision->Interfaz]", "").trim();
        agente.mostrarEnConsola("🤔 DECISIÓN (" + sender + "): " + decision);
    }

    private void procesarMensajeEstadoAgente(String txt, String sender, AgenteInterfaz agente) {
        String estado = txt.replace("[EstadoAgente]", "").trim();
        agente.actualizarEstadoAgente(sender, estado);
    }

    private void procesarMensajeNuevoAgente(String txt, String sender, AgenteInterfaz agente) {
        try {
            String info = txt.replace("[NuevoAgente]", "").trim();
            String[] partes = info.split(":", 2);
            if (partes.length >= 2) {
                String nombreAgente = partes[0].trim();
                String tipoAgente = partes[1].trim();
                agente.registrarAgente(nombreAgente, tipoAgente);
            }
        } catch (Exception e) {
            System.err.println("Error procesando [NuevoAgente]: " + e.getMessage());
        }
    }

    private void procesarMensajeProgresoProyecto(String txt, String sender, AgenteInterfaz agente) {
        try {
            String info = txt.replace("[ProgresoProyecto]", "").trim();
            String[] partes = info.split(":", 2);
            if (partes.length >= 2) {
                String idProyecto = partes[0].trim();
                double progreso = Double.parseDouble(partes[1].trim());
                agente.mostrarEnConsola("📈 Progreso recibido - Proyecto " + idProyecto + ": " + progreso + "%");
            }
        } catch (Exception e) {
            System.err.println("Error procesando [ProgresoProyecto]: " + e.getMessage());
        }
    }

    private void procesarMensajeError(String txt, String sender, AgenteInterfaz agente) {
        String error = txt.replace("[ErrorSistema]", "").trim();
        agente.mostrarEnConsola("❌ ERROR (" + sender + "): " + error);
        agente.actualizarEstadoAgente(sender, "Error: " + error);
    }
}
