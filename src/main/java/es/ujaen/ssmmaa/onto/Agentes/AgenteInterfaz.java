package es.ujaen.ssmmaa.onto.Agentes;

import es.ujaen.ssmmaa.onto.OntoGestionProyectos;
import es.ujaen.ssmmaa.onto.Vocabulario;
import es.ujaen.ssmmaa.onto.elementos.Tareas.Mensajes_UI.TareaRecibirMensajeInterfaz;
import es.ujaen.ssmmaa.onto.elementos.predicados.*;
import es.ujaen.ssmmaa.onto.elementos.acciones.*;
import es.ujaen.ssmmaa.onto.elementos.conceptos.*;
import es.ujaen.ssmmaa.onto.gui.Interfaz;
import es.ujaen.ssmmaa.onto.soporte.MensajeProyecto;
import jade.content.ContentManager;
import jade.content.lang.Codec;
import jade.content.lang.sl.SLCodec;
import jade.content.onto.Ontology;
import jade.core.Agent;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.util.leap.Iterator;

import java.util.*;

public class AgenteInterfaz extends Agent {
    private Interfaz gui;
    private ContentManager contentManager = getContentManager();
    private final Codec codec = new SLCodec();
    private Ontology ontologia;

    // Mapas para mantener el estado del sistema
    private Map<String, ProponerProyecto> proyectosActivos;
    private Map<String, String> estadosAgentes;
    private Set<String> tiposAgentesConocidos;

    // Mapas para mantener información detallada de proyectos
    private Map<String, Set<Vocabulario.LineasDesarrollo>> lineasDesarrolloProyectos;
    private Map<String, Map<Vocabulario.LineasDesarrollo, Double>> progresoLineasDesarrollo;
    private Map<String, Map<Vocabulario.LineasDesarrollo, List<RecursoEntregado>>> recursosLineasDesarrollo;
    private Map<String, List<RecursoProyecto>> recursosEstimadosProyectos;

    // NUEVAS ESTRUCTURAS DE DATOS MÁS PRECISAS
    private Map<String, Vocabulario.LineasDesarrollo> tareaALineaEspecifica; // Cada tarea -> UNA línea específica
    private Map<String, String> tareaADesarrollador; // Cada tarea -> Desarrollador asignado
    private Map<String, Set<Vocabulario.LineasDesarrollo>> tareaALineasDisponibles; // Cada tarea -> Líneas que puede usar
    private Map<String, String> desarrolladorATareaActual; // Desarrollador -> Tarea actual

    // NUEVA ESTRUCTURA: Mapeo directo de desarrolladores por proyecto y línea
    private Map<String, Map<Vocabulario.LineasDesarrollo, String>> desarrolladoresPorLineaProyecto; // Proyecto -> (Línea -> Desarrollador)

    @Override
    protected void setup() {
        // Inicializar estructuras de datos
        proyectosActivos = new HashMap<>();
        estadosAgentes = new HashMap<>();
        tiposAgentesConocidos = new HashSet<>();
        lineasDesarrolloProyectos = new HashMap<>();
        progresoLineasDesarrollo = new HashMap<>();
        recursosLineasDesarrollo = new HashMap<>();
        recursosEstimadosProyectos = new HashMap<>();

        // Inicializar nuevas estructuras
        tareaALineaEspecifica = new HashMap<>();
        tareaADesarrollador = new HashMap<>();
        tareaALineasDisponibles = new HashMap<>();
        desarrolladorATareaActual = new HashMap<>();

        desarrolladoresPorLineaProyecto = new HashMap<>();

        // Inicializar GUI
        gui = new Interfaz(this);
        gui.activarGui();

        // Registro en el DF
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType(Vocabulario.NombreServicio.INTERFAZ.name());
        sd.setName(Vocabulario.Gestores.INTERFAZ_USUARIO.name());
        dfd.addServices(sd);

        ontologia = OntoGestionProyectos.getInstance();

        contentManager.registerLanguage(codec);
        contentManager.registerOntology(ontologia);

        try {
            DFService.register(this, dfd);
            mostrarEnConsola("AgenteInterfaz: Registro en DF completado exitosamente");
        } catch (FIPAException e) {
            e.printStackTrace();
            mostrarEnConsola("Error en registro DF: " + e.getMessage());
        }

        // Comportamiento para recibir mensajes
        addBehaviour(new TareaRecibirMensajeInterfaz(this));

        mostrarEnConsola("Sistema multiagente iniciado - AgenteInterfaz activo");
    }

    @Override
    protected void takeDown() {
        try {
            DFService.deregister(this);
        } catch (FIPAException e) {
            e.printStackTrace();
        }
        mostrarEnConsola("Finalizando AgenteInterfaz: " + getAID().getName());
        if (gui != null) {
            gui.dispose();
        }
    }

    // ==================== MÉTODOS PARA PROYECTOS ====================

    public void procesarProponerProyecto(ProponerProyecto propuesta) {
        if (propuesta != null && propuesta.getIdProyecto() != null) {
            // Guardar la propuesta directamente
            proyectosActivos.put(propuesta.getIdProyecto(), propuesta);

            // Extraer líneas de desarrollo de habilidadesRequeridas
            Set<Vocabulario.LineasDesarrollo> lineas = new HashSet<>();
            if (propuesta.getHabilidadesRequeridas() != null) {
                Iterator it = propuesta.getHabilidadesRequeridas().iterator();
                while (it.hasNext()) {
                    Object obj = it.next();
                    if (obj instanceof Vocabulario.LineasDesarrollo) {
                        lineas.add((Vocabulario.LineasDesarrollo) obj);
                    }
                }
            }
            lineasDesarrolloProyectos.put(propuesta.getIdProyecto(), lineas);

            // Inicializar progreso de líneas
            Map<Vocabulario.LineasDesarrollo, Double> progresoLineas = new HashMap<>();
            Map<Vocabulario.LineasDesarrollo, List<RecursoEntregado>> recursosLineas = new HashMap<>();
            for (Vocabulario.LineasDesarrollo linea : lineas) {
                progresoLineas.put(linea, 0.0);
                recursosLineas.put(linea, new ArrayList<>());
            }
            progresoLineasDesarrollo.put(propuesta.getIdProyecto(), progresoLineas);
            recursosLineasDesarrollo.put(propuesta.getIdProyecto(), recursosLineas);

            // Guardar recursos estimados
            List<RecursoProyecto> recursos = new ArrayList<>();
            if (propuesta.getRecursosEstimados() != null) {
                Iterator it = propuesta.getRecursosEstimados().iterator();
                while (it.hasNext()) {
                    Object obj = it.next();
                    if (obj instanceof RecursoProyecto) {
                        recursos.add((RecursoProyecto) obj);
                    }
                }
            }
            recursosEstimadosProyectos.put(propuesta.getIdProyecto(), recursos);

            // Crear MensajeProyecto para la interfaz
            Queue<String> listaMensajes = new LinkedList<>();
            MensajeProyecto mensajeProyecto = new MensajeProyecto(propuesta, listaMensajes);
            gui.agregarProyecto(mensajeProyecto, lineas);

            // Mostrar información del proyecto
            StringBuilder info = new StringBuilder();
            info.append("📋 Nuevo proyecto propuesto: ").append(propuesta.getIdProyecto());
            if (propuesta.getNombreProyecto() != null) {
                info.append(" - ").append(propuesta.getNombreProyecto());
            }
            info.append("\n🎯 Prioridad: ").append(propuesta.getPrioridad());
            info.append("\n💰 Presupuesto: ").append(propuesta.getPresupuesto());
            info.append("\n🔧 Líneas de desarrollo: ").append(lineas.size());
            info.append("\n📦 Recursos estimados: ").append(recursos.size());

            mostrarEnConsola(info.toString());
            mostrarMensaje(propuesta.getIdProyecto(), "Proyecto propuesto con " + lineas.size() + " líneas de desarrollo");

            // Mostrar recursos estimados
            actualizarRecursosProyecto(propuesta.getIdProyecto(), formatearRecursosEstimados(recursos));
        }
    }

    public void procesarAsignarTarea(AsignarTarea asignacion) {
        if (asignacion != null && asignacion.getIdTarea() != null && asignacion.getIdProyecto() != null) {
            String idTarea = asignacion.getIdTarea();
            String idProyecto = asignacion.getIdProyecto();

            mostrarEnConsola(String.format("📋 === PROCESANDO AsignarTarea - Tarea: %s, Proyecto: %s ===", idTarea, idProyecto));

            // Extraer líneas de desarrollo de habilidadesRequeridas
            Set<Vocabulario.LineasDesarrollo> lineasAsignadas = new HashSet<>();
            if (asignacion.getHabilidadesRequeridas() != null) {
                Iterator it = asignacion.getHabilidadesRequeridas().iterator();
                while (it.hasNext()) {
                    Object obj = it.next();
                    if (obj instanceof Vocabulario.LineasDesarrollo) {
                        lineasAsignadas.add((Vocabulario.LineasDesarrollo) obj);
                        mostrarEnConsola(String.format("  🔧 Línea asignada: %s", ((Vocabulario.LineasDesarrollo) obj).name()));
                    }
                }
            }

            // Guardar las líneas asignadas para esta tarea específica
            tareaALineasDisponibles.put(idTarea, lineasAsignadas);

            // Crear mapeo directo: tarea -> líneas asignadas (no elegir, usar todas las asignadas)
            mostrarEnConsola(String.format("✅ Tarea %s mapeada con %d líneas específicas", idTarea, lineasAsignadas.size()));
            for (Vocabulario.LineasDesarrollo linea : lineasAsignadas) {
                mostrarEnConsola(String.format("  📌 %s -> %s", idTarea, linea.name()));
            }

            // Mostrar información de la asignación
            StringBuilder mensaje = new StringBuilder();
            mensaje.append("📋 Tarea asignada: ").append(idTarea);
            mensaje.append("\n🎯 Prioridad: ").append(asignacion.getPrioridad());
            mensaje.append("\n📅 Inicio: ").append(asignacion.getFechaInicio());
            mensaje.append("\n📅 Fin: ").append(asignacion.getFechaFin());
            mensaje.append("\n🔧 Líneas asignadas: ").append(lineasAsignadas.size());

            for (Vocabulario.LineasDesarrollo linea : lineasAsignadas) {
                mensaje.append("\n  • ").append(linea.name());
            }

            mostrarMensaje(idProyecto, mensaje.toString());
            mostrarEnConsola("📋 Tarea " + idTarea + " configurada para proyecto " + idProyecto);

            // Mostrar mapeo actual
            mostrarMapeoActual();
        }
    }

    public void procesarAsignarRecursos(AsignarRecursos asignacion) {
        if (asignacion != null && asignacion.getIdProyecto() != null) {
            String idProyecto = asignacion.getIdProyecto();

            StringBuilder recursos = new StringBuilder();
            recursos.append("Recursos asignados al proyecto:\n");

            if (asignacion.getRecursosAsignar() != null) {
                int count = 0;
                for(int i = 0; i < asignacion.getRecursosAsignar().size(); i++) {
                    AsignacionRecurso as= (AsignacionRecurso) asignacion.getRecursosAsignar().get(i);
                    recursos.append("• ").append(as.getTipoRecurso().name()).append(": Cantidad: ").append(as.getCantidad()).append("\n");
                    count+=as.getCantidad();
                }
                recursos.append("Total: ").append(count).append(" recursos asignados");
            }

            actualizarRecursosProyecto(idProyecto, recursos.toString());
            mostrarMensaje(idProyecto, "✅ Recursos asignados al proyecto");
            mostrarEnConsola("📦 Recursos asignados al proyecto " + idProyecto);
        }

    }

    public void procesarSolicitarRecursos(SolicitarRecursos solicitud) {
        if (solicitud != null && solicitud.getIdProyecto() != null && solicitud.getIdTarea() != null) {
            String idProyecto = solicitud.getIdProyecto();
            String idTarea = solicitud.getIdTarea();

            // Usar el mapeo específico
            Vocabulario.LineasDesarrollo lineaEspecifica = tareaALineaEspecifica.get(idTarea);

            StringBuilder mensaje = new StringBuilder();
            mensaje.append("🔧 Recursos solicitados para tarea ").append(idTarea);
            if (lineaEspecifica != null) {
                mensaje.append(" (Línea específica: ").append(lineaEspecifica.name()).append(")");
            }

            if (solicitud.getRecursosSolicitados() != null) {
                Iterator it = solicitud.getRecursosSolicitados().iterator();
                int count = 0;
                while (it.hasNext()) {
                    it.next();
                    count++;
                }
                mensaje.append(" - ").append(count).append(" recursos");
            }

            mostrarMensaje(idProyecto, mensaje.toString());
            mostrarEnConsola("🔧 Solicitud de recursos para tarea " + idTarea + " en proyecto " + idProyecto);
        }
    }

    public void procesarInfoEstadoTarea(InfoEstadoTarea info) {
        if (info != null && info.getIdProyecto() != null) {
            String idProyecto = info.getIdProyecto();

            mostrarEnConsola(String.format("📊 === PROCESANDO InfoEstadoTarea - Proyecto: %s ===", idProyecto));

            // Obtener las líneas de desarrollo del proyecto
            Set<Vocabulario.LineasDesarrollo> lineasProyecto = lineasDesarrolloProyectos.get(idProyecto);
            Map<Vocabulario.LineasDesarrollo, Double> progresoLineas = progresoLineasDesarrollo.get(idProyecto);

            if (lineasProyecto == null || progresoLineas == null) {
                mostrarEnConsola("⚠️ No se encontraron líneas de desarrollo para el proyecto " + idProyecto);
                return;
            }

            // Mostrar estado actual antes de procesar
            mostrarEnConsola("🔍 Estado actual de líneas del proyecto:");
            for (Vocabulario.LineasDesarrollo linea : lineasProyecto) {
                Double progreso = progresoLineas.get(linea);
                mostrarEnConsola(String.format("  - %s: %.1f%%", linea.name(), progreso != null ? progreso : 0.0));
            }

            // Mostrar mapeo específico de tareas
            mostrarMapeoActual();

            // Procesar solo las tareas que vienen en este InfoEstadoTarea
            if (info.getEstadosTareas() != null) {
                mostrarEnConsola("📋 Procesando " + info.getEstadosTareas().size() + " tareas:");

                Iterator it = info.getEstadosTareas().iterator();
                while (it.hasNext()) {
                    Object obj = it.next();
                    if (obj instanceof EstadoTareaInfo) {
                        EstadoTareaInfo tareaInfo = (EstadoTareaInfo) obj;
                        procesarTareaIndividual(tareaInfo, idProyecto, progresoLineas, lineasProyecto);
                    }
                }
            } else {
                mostrarEnConsola("⚠️ No hay tareas en InfoEstadoTarea");
            }

            // Mostrar estado después de procesar
            mostrarEnConsola("🔍 Estado después de procesar:");
            for (Vocabulario.LineasDesarrollo linea : lineasProyecto) {
                Double progreso = progresoLineas.get(linea);
                mostrarEnConsola(String.format("  - %s: %.1f%%", linea.name(), progreso != null ? progreso : 0.0));
            }

            // Recalcular progreso general como media de TODAS las líneas
            calcularYActualizarProgresoGeneral(idProyecto);

            // Procesar recursos entregados
            procesarRecursosEntregados(info, idProyecto);

            // Mostrar resumen
            mostrarMensaje(idProyecto, String.format("📊 Estado actualizado - %d tareas, %d recursos",
                    info.getEstadosTareas() != null ? info.getEstadosTareas().size() : 0,
                    info.getRecursosAsignados() != null ? info.getRecursosAsignados().size() : 0));

            mostrarEnConsola("📊 === FIN PROCESAMIENTO InfoEstadoTarea ===");
        }
    }

    private void procesarTareaIndividual(EstadoTareaInfo tareaInfo, String idProyecto,
                                         Map<Vocabulario.LineasDesarrollo, Double> progresoLineas,
                                         Set<Vocabulario.LineasDesarrollo> lineasProyecto) {
        String idTarea = tareaInfo.getIdTarea();
        double progresoTarea = tareaInfo.getProgresoPorcentaje();

        // VALIDAR PROGRESO MÁXIMO AL 100%
        if (progresoTarea > 100.0) {
            mostrarEnConsola(String.format("⚠️ Progreso de tarea %s excede 100%% (%.1f%%) - Limitando a 100%%",
                    idTarea, progresoTarea));
            progresoTarea = 100.0;
        }

        mostrarEnConsola(String.format("  📝 Procesando tarea: %s (%.1f%%)", idTarea, progresoTarea));

        // NUEVA LÓGICA: Buscar las líneas asignadas específicamente a esta tarea
        Set<Vocabulario.LineasDesarrollo> lineasAsignadasTarea = tareaALineasDisponibles.get(idTarea);

        if (lineasAsignadasTarea != null && !lineasAsignadasTarea.isEmpty()) {
            mostrarEnConsola(String.format("    🔍 Encontradas %d líneas asignadas para tarea %s:",
                    lineasAsignadasTarea.size(), idTarea));

            // Actualizar TODAS las líneas asignadas a esta tarea
            for (Vocabulario.LineasDesarrollo lineaAsignada : lineasAsignadasTarea) {
                // Verificar que la línea pertenece al proyecto
                if (lineasProyecto.contains(lineaAsignada)) {
                    Double progresoAnterior = progresoLineas.get(lineaAsignada);

                    mostrarEnConsola(String.format("    📊 Actualizando línea %s: %.1f%% -> %.1f%%",
                            lineaAsignada.name(),
                            progresoAnterior != null ? progresoAnterior : 0.0,
                            progresoTarea));

                    // Actualizar el progreso de la línea específica
                    progresoLineas.put(lineaAsignada, progresoTarea);

                    // Obtener el desarrollador asignado usando el nuevo mapeo
                    String desarrollador = null;
                    Map<Vocabulario.LineasDesarrollo, String> desarrolladoresProyecto = desarrolladoresPorLineaProyecto.get(idProyecto);
                    if (desarrolladoresProyecto != null) {
                        desarrollador = desarrolladoresProyecto.get(lineaAsignada);
                    }

                    // Actualizar inmediatamente la línea en la interfaz
                    int progresoEntero = (int) Math.round(progresoTarea);
                    gui.actualizarLineaDesarrollo(idProyecto, lineaAsignada.name(), desarrollador, progresoEntero, null);

                    mostrarEnConsola(String.format("    🖥️ Interfaz actualizada - Línea %s: %d%% (Desarrollador: %s)",
                            lineaAsignada.name(), progresoEntero,
                            desarrollador != null ? desarrollador : "No asignado"));
                } else {
                    mostrarEnConsola(String.format("    ⚠️ Línea %s asignada a tarea %s no pertenece al proyecto %s",
                            lineaAsignada.name(), idTarea, idProyecto));
                }
            }
        } else {
            mostrarEnConsola(String.format("    ❌ No se encontraron líneas asignadas para tarea %s", idTarea));
            mostrarEnConsola(String.format("    🔍 Tareas mapeadas disponibles: %s", tareaALineasDisponibles.keySet()));

            // FALLBACK: Si no hay mapeo, mostrar información para debug
            mostrarEnConsola("    🔍 Intentando mapeo por patrón de ID (fallback):");
            if (idTarea.contains(idProyecto)) {
                mostrarEnConsola("    ✅ La tarea pertenece al proyecto por ID");
            } else {
                mostrarEnConsola("    ⚠️ La tarea no parece pertenecer al proyecto por ID");
            }
        }
    }

    private void mostrarMapeoActual() {
        mostrarEnConsola("🗺️ === MAPEO ACTUAL DE TAREAS ===");
        mostrarEnConsola("📋 Tareas -> Líneas asignadas:");
        for (Map.Entry<String, Set<Vocabulario.LineasDesarrollo>> entry : tareaALineasDisponibles.entrySet()) {
            String tarea = entry.getKey();
            Set<Vocabulario.LineasDesarrollo> lineas = entry.getValue();
            mostrarEnConsola(String.format("  - %s -> %s", tarea, lineas));
        }
        mostrarEnConsola("👥 Desarrolladores por proyecto y línea:");
        for (Map.Entry<String, Map<Vocabulario.LineasDesarrollo, String>> entryProyecto : desarrolladoresPorLineaProyecto.entrySet()) {
            String proyecto = entryProyecto.getKey();
            mostrarEnConsola(String.format("  📋 %s:", proyecto));
            for (Map.Entry<Vocabulario.LineasDesarrollo, String> entryLinea : entryProyecto.getValue().entrySet()) {
                mostrarEnConsola(String.format("    - %s: %s", entryLinea.getKey().name(), entryLinea.getValue()));
            }
        }
        mostrarEnConsola("🗺️ === FIN MAPEO ===");
    }

    public void procesarAsignacionDesarrollador(String nombreDesarrollador, String idTarea) {
        mostrarEnConsola(String.format("👤 === ASIGNANDO DESARROLLADOR %s A TAREA %s ===", nombreDesarrollador, idTarea));

        // Limpiar asignación anterior del desarrollador
        String tareaAnterior = desarrolladorATareaActual.get(nombreDesarrollador);
        if (tareaAnterior != null && !tareaAnterior.equals(idTarea)) {
            tareaADesarrollador.remove(tareaAnterior);
            mostrarEnConsola(String.format("  🔄 Desarrollador %s liberado de tarea anterior: %s", nombreDesarrollador, tareaAnterior));
        }

        // Asignar nueva tarea
        tareaADesarrollador.put(idTarea, nombreDesarrollador);
        desarrolladorATareaActual.put(nombreDesarrollador, idTarea);

        // Actualizar interfaz si conocemos la línea
        Vocabulario.LineasDesarrollo lineaEspecifica = tareaALineaEspecifica.get(idTarea);
        if (lineaEspecifica != null) {
            // Buscar el proyecto de esta tarea
            String idProyecto = extraerIdProyectoDeTarea(idTarea);
            if (idProyecto != null) {
                gui.actualizarLineaDesarrollo(idProyecto, lineaEspecifica.name(), nombreDesarrollador, -1, null);
                mostrarEnConsola(String.format("  🖥️ Interfaz actualizada - Línea %s asignada a %s",
                        lineaEspecifica.name(), nombreDesarrollador));
            }
        }

        mostrarEnConsola(String.format("✅ Desarrollador %s asignado a tarea %s", nombreDesarrollador, idTarea));
        mostrarMapeoActual();
    }

    private void calcularYActualizarProgresoGeneral(String idProyecto) {
        Map<Vocabulario.LineasDesarrollo, Double> progresoLineas = progresoLineasDesarrollo.get(idProyecto);
        if (progresoLineas == null || progresoLineas.isEmpty()) {
            mostrarEnConsola("⚠️ No hay líneas de progreso para calcular media del proyecto " + idProyecto);
            return;
        }

        mostrarEnConsola("🧮 Calculando progreso general del proyecto " + idProyecto + ":");

        double sumaProgreso = 0.0;
        int totalLineas = 0;

        // Calcular la media de TODAS las líneas del proyecto
        for (Map.Entry<Vocabulario.LineasDesarrollo, Double> entry : progresoLineas.entrySet()) {
            Vocabulario.LineasDesarrollo linea = entry.getKey();
            Double progreso = entry.getValue();

            if (progreso != null) {
                // VALIDAR PROGRESO MÁXIMO AL 100% PARA CADA LÍNEA
                double progresoValidado = progreso;
                if (progresoValidado > 100.0) {
                    mostrarEnConsola(String.format("⚠️ Progreso de línea %s excede 100%% (%.1f%%) - Limitando a 100%%",
                            linea.name(), progresoValidado));
                    progresoValidado = 100.0;
                    // Actualizar el valor en el mapa
                    progresoLineas.put(linea, progresoValidado);
                }

                sumaProgreso += progresoValidado;
                totalLineas++;
                mostrarEnConsola(String.format("  + %s: %.1f%%", linea.name(), progresoValidado));
            } else {
                mostrarEnConsola(String.format("  - %s: null (ignorado)", linea.name()));
            }
        }

        mostrarEnConsola(String.format("🧮 Suma: %.1f%%, Total líneas: %d", sumaProgreso, totalLineas));

        if (totalLineas > 0) {
            double progresoMedio = sumaProgreso / totalLineas;

            // VALIDAR PROGRESO MEDIO MÁXIMO AL 100%
            if (progresoMedio > 100.0) {
                mostrarEnConsola(String.format("⚠️ Progreso medio excede 100%% (%.2f%%) - Limitando a 100%%", progresoMedio));
                progresoMedio = 100.0;
            }

            int progresoEntero = (int) Math.round(progresoMedio);

            mostrarEnConsola(String.format("🧮 Media calculada: %.2f%% -> %d%%", progresoMedio, progresoEntero));

            // Actualizar SOLO el progreso general del proyecto
            gui.actualizarProgresoProyecto(idProyecto, progresoEntero);

            mostrarEnConsola(String.format("📊 Progreso general del proyecto %s actualizado: %d%% (Media de %d líneas)",
                    idProyecto, progresoEntero, totalLineas));

            // Mostrar desglose detallado
            StringBuilder desglose = new StringBuilder();
            desglose.append("Progreso por líneas: ");
            for (Map.Entry<Vocabulario.LineasDesarrollo, Double> entry : progresoLineas.entrySet()) {
                desglose.append(String.format("%s: %.1f%% ", entry.getKey().name(), entry.getValue()));
            }
            desglose.append(String.format("| Media: %.1f%%", progresoMedio));
            mostrarMensaje(idProyecto, desglose.toString());

            // Verificar si está completado (ahora con validación)
            // Verificar si está completado - NUEVA LÓGICA: todas las líneas al 100%
            boolean todasLineasCompletas = verificarTodasLineasCompletas(idProyecto, progresoLineas);

            if (todasLineasCompletas) {
                actualizarEstadoProyecto(idProyecto, "Completado");
                mostrarMensaje(idProyecto, "🎉 ¡Proyecto completado!");

                // GENERAR INFORME COMPLETO DE FINALIZACIÓN
                generarInformeFinalizacionProyecto(idProyecto);
            } else if (progresoMedio >= 100.0) {
                // Caso donde la media es 100% pero no todas las líneas están completas
                mostrarEnConsola(String.format("📊 Progreso medio del proyecto %s es 100%% pero no todas las líneas están completas", idProyecto));
                mostrarMensaje(idProyecto, "📊 Progreso medio: 100% - Algunas líneas pendientes de completar");
            }
        } else {
            mostrarEnConsola("⚠️ No hay líneas válidas para calcular progreso medio");
        }
    }

    private void procesarRecursosEntregados(InfoEstadoTarea info, String idProyecto) {
        Map<Vocabulario.LineasDesarrollo, List<RecursoEntregado>> recursosLineas = recursosLineasDesarrollo.get(idProyecto);
        if (recursosLineas == null) return;

        // Procesar recursos entregados
        if (info.getRecursosAsignados() != null) {
            Iterator it = info.getRecursosAsignados().iterator();
            while (it.hasNext()) {
                Object obj = it.next();
                if (obj instanceof RecursoEntregado) {
                    RecursoEntregado recurso = (RecursoEntregado) obj;

                    // Asociar recurso con líneas de desarrollo compatibles
                    Set<Vocabulario.LineasDesarrollo> lineasProyecto = lineasDesarrolloProyectos.get(idProyecto);
                    for (Vocabulario.LineasDesarrollo linea : recurso.getTipoRecurso().getLineasAsociadas()) {
                        if (lineasProyecto != null && lineasProyecto.contains(linea)) {
                            recursosLineas.get(linea).add(recurso);

                            // Actualizar recursos en la interfaz
                            String recursosTexto = formatearRecursosLinea(recursosLineas.get(linea));
                            gui.actualizarLineaDesarrollo(idProyecto, linea.name(), null, -1, recursosTexto);
                        }
                    }

                    mostrarEnConsola(String.format("  📦 %s", recurso.toString()));
                }
            }
        }
    }

    // ==================== MÉTODOS DE UTILIDAD ====================

    private String extraerIdProyectoDeTarea(String idTarea) {
        // Extraer ID de proyecto del ID de tarea (asumiendo formato PROYECTO_TAREA)
        int index = idTarea.indexOf('_');
        return index > 0 ? idTarea.substring(0, index) : idTarea;
    }

    private String formatearRecursosEstimados(List<RecursoProyecto> recursos) {
        if (recursos == null || recursos.isEmpty()) {
            return "Sin recursos estimados";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Recursos estimados:\n");
        for (RecursoProyecto recurso : recursos) {
            sb.append("• ").append(recurso.toString()).append("\n");
        }
        return sb.toString();
    }

    private String formatearRecursosLinea(List<RecursoEntregado> recursos) {
        if (recursos == null || recursos.isEmpty()) {
            return "Sin recursos asignados";
        }

        StringBuilder sb = new StringBuilder();
        for (RecursoEntregado recurso : recursos) {
            sb.append(recurso.getTipoRecurso()).append(" x").append(recurso.getCantidadAsignada()).append("; ");
        }
        return sb.toString();
    }

    // ==================== MÉTODOS EXISTENTES ADAPTADOS ====================

    public void actualizarEstadoProyecto(String idProyecto, String estado) {
        ProponerProyecto propuesta = proyectosActivos.get(idProyecto);
        if (propuesta != null) {
            gui.actualizarEstadoProyecto(idProyecto, estado);
            mostrarEnConsola("Estado del proyecto " + idProyecto + " actualizado: " + estado);
        }
    }

    public void actualizarRecursosProyecto(String idProyecto, String recursos) {
        gui.actualizarRecursosProyecto(idProyecto, recursos);
    }

    public void mostrarMensaje(String idProyecto, String texto) {
        gui.addMensaje(idProyecto, texto);
        mostrarEnConsola("[Proyecto " + idProyecto + "] " + texto);
    }

    public void mostrarEnConsola(String mensaje) {
        gui.logConsola(mensaje);
    }

    // ==================== MÉTODOS PARA AGENTES ====================

    public void registrarAgente(String nombreAgente, String tipoAgente) {
        tiposAgentesConocidos.add(tipoAgente);
        estadosAgentes.put(nombreAgente, "Activo");
        gui.registrarNuevoAgente(nombreAgente, tipoAgente);
        mostrarEnConsola("Agente registrado: " + nombreAgente + " (Tipo: " + tipoAgente + ")");
    }

    public void actualizarEstadoAgente(String nombreAgente, String estado) {
        estadosAgentes.put(nombreAgente, estado);
        gui.actualizarEstadoAgente(nombreAgente, estado);
        mostrarEnConsola("Estado de " + nombreAgente + " actualizado: " + estado);
    }

    public void notificarActividadAgente(String nombreAgente, String actividad) {
        gui.notificarActividadAgente(nombreAgente, actividad);
        mostrarEnConsola("[" + nombreAgente + "] " + actividad);
    }

    // ==================== PROCESADORES DE ONTOLOGÍA ====================

    public void procesarObjetoOntologia(Object objeto) {
        if (objeto instanceof ProponerProyecto) {
            procesarProponerProyecto((ProponerProyecto) objeto);
        } else if (objeto instanceof AsignarTarea) {
            procesarAsignarTarea((AsignarTarea) objeto);
        } else if (objeto instanceof AsignarRecursos) {
            procesarAsignarRecursos((AsignarRecursos) objeto);
        } else if (objeto instanceof SolicitarRecursos) {
            procesarSolicitarRecursos((SolicitarRecursos) objeto);
        } else if (objeto instanceof InfoEstadoTarea) {
            procesarInfoEstadoTarea((InfoEstadoTarea) objeto);
        } else if (objeto instanceof AceptacionTarea) {
            procesarAceptacionTarea((AceptacionTarea) objeto);
        } else if (objeto instanceof RecursoAsignado) {
            procesarRecursoAsignado((RecursoAsignado) objeto);
        } else if (objeto instanceof AceptacionAsignacionRecursos) {
            procesarAceptacionAsignacionRecursos((AceptacionAsignacionRecursos) objeto);
        } else {
            mostrarEnConsola("Objeto de ontología recibido: " + objeto.getClass().getSimpleName());
        }
    }

    public void procesarAceptacionTarea(AceptacionTarea aceptacion) {
        if (aceptacion != null) {
            String mensaje = "Tarea " + aceptacion.getIdTarea() +
                    " aceptada - Inicio: " + aceptacion.getFechaInicioReal() +
                    " - Fin estimado: " + aceptacion.getFechaFinEstimada();
            mostrarEnConsola(mensaje);
            gui.actualizarTarea(aceptacion.getIdTarea(), "Aceptada", aceptacion.getFechaInicioReal());
        }
    }

    public void procesarRecursoAsignado(RecursoAsignado recurso) {
        if (recurso != null) {
            String mensaje = "Recursos asignados al proyecto " + recurso.getIdProyecto() +
                    " para tarea " + recurso.getIdTarea() +
                    " - Solicitud: " + recurso.getIdSolicitud();
            mostrarEnConsola(mensaje);
            mostrarMensaje(recurso.getIdProyecto(), "Recursos asignados para tarea " + recurso.getIdTarea());
        }
    }

    public void procesarAceptacionAsignacionRecursos(AceptacionAsignacionRecursos aceptacion) {
        if (aceptacion != null) {
            String mensaje = "Asignación de recursos confirmada para proyecto " +
                    aceptacion.getIdProyecto() + " - ID: " + aceptacion.getIdAsignacion();
            mostrarEnConsola(mensaje);
            mostrarMensaje(aceptacion.getIdProyecto(), "Asignación de recursos confirmada");
        }
    }

    public void procesarMensajeTexto(String remitente, String contenido) {
        // Procesar diferentes tipos de mensajes de texto
        if (contenido.contains("[TareaTerminada]")) {
            procesarMensajeTareaTerminada(contenido);
        } else if (contenido.contains("[Decision->Interfaz]")) {
            procesarMensajeDecision(contenido);
        } else if (contenido.contains("[EstadoAgente]")) {
            procesarMensajeEstadoAgente(remitente, contenido);
        } else if (contenido.contains("[NuevoAgente]")) {
            procesarMensajeNuevoAgente(contenido);
        } else if (contenido.contains("[ID-AgenteTarea]")) {
            procesarMensajeAsignacionDesarrollador(contenido);
        } else {
            // Mensaje general
            mostrarEnConsola("[" + remitente + "] " + contenido);
        }
    }

    private void procesarMensajeAsignacionDesarrollador(String mensaje) {
        try {
            // Formato esperado: "[ID-AgenteTarea]: nombreAgente [ID-Proyecto]: idProyecto [LINEA_DESARROLLO]"
            mostrarEnConsola(String.format("👤 Procesando mensaje completo: %s", mensaje));

            String nombreDesarrollador = null;
            String idProyecto = null;
            String lineaDesarrollo = null;

            // Extraer nombre del desarrollador
            int inicioAgente = mensaje.indexOf("[ID-AgenteTarea]:") + "[ID-AgenteTarea]:".length();
            int finAgente = mensaje.indexOf("[ID-Proyecto]:");

            if (inicioAgente > "[ID-AgenteTarea]:".length() - 1 && finAgente > inicioAgente) {
                nombreDesarrollador = mensaje.substring(inicioAgente, finAgente).trim();
            }

            // Extraer ID del proyecto
            int inicioProyecto = mensaje.indexOf("[ID-Proyecto]:") + "[ID-Proyecto]:".length();
            int finProyecto = mensaje.indexOf("[", inicioProyecto);

            if (inicioProyecto > "[ID-Proyecto]:".length() - 1 && finProyecto > inicioProyecto) {
                idProyecto = mensaje.substring(inicioProyecto, finProyecto).trim();
            }

            // Extraer línea de desarrollo (formato [NOMBRE_LINEA])
            int inicioLinea = mensaje.lastIndexOf("[");
            int finLinea = mensaje.lastIndexOf("]");

            if (inicioLinea >= 0 && finLinea > inicioLinea) {
                lineaDesarrollo = mensaje.substring(inicioLinea + 1, finLinea).trim();
            }

            mostrarEnConsola(String.format("👤 Extraído - Desarrollador: '%s', Proyecto: '%s', Línea: '%s'",
                    nombreDesarrollador, idProyecto, lineaDesarrollo));

            if (nombreDesarrollador != null && !nombreDesarrollador.isEmpty() &&
                    idProyecto != null && !idProyecto.isEmpty() &&
                    lineaDesarrollo != null && !lineaDesarrollo.isEmpty()) {

                procesarAsignacionDesarrolladorDirecta(nombreDesarrollador, idProyecto, lineaDesarrollo);
            } else {
                mostrarEnConsola(String.format("❌ Error extrayendo datos del mensaje: '%s'", mensaje));
                mostrarEnConsola(String.format("   Desarrollador: '%s'", nombreDesarrollador));
                mostrarEnConsola(String.format("   Proyecto: '%s'", idProyecto));
                mostrarEnConsola(String.format("   Línea: '%s'", lineaDesarrollo));
            }

        } catch (Exception e) {
            mostrarEnConsola("❌ Error procesando asignación de desarrollador: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void procesarAsignacionDesarrolladorDirecta(String nombreDesarrollador, String idProyecto, String lineaDesarrolloStr) {
        mostrarEnConsola(String.format("👤 === ASIGNANDO DESARROLLADOR %s AL PROYECTO %s, LÍNEA %s ===",
                nombreDesarrollador, idProyecto, lineaDesarrolloStr));

        // Convertir string de línea a enum
        Vocabulario.LineasDesarrollo lineaDesarrollo = null;
        try {
            lineaDesarrollo = Vocabulario.LineasDesarrollo.valueOf(lineaDesarrolloStr);
        } catch (IllegalArgumentException e) {
            mostrarEnConsola(String.format("❌ Línea de desarrollo no válida: %s", lineaDesarrolloStr));
            mostrarEnConsola("   Líneas válidas: " + Arrays.toString(Vocabulario.LineasDesarrollo.values()));
            return;
        }

        // Verificar que el proyecto existe
        if (!proyectosActivos.containsKey(idProyecto)) {
            mostrarEnConsola(String.format("❌ Proyecto no encontrado: %s", idProyecto));
            mostrarEnConsola("   Proyectos activos: " + proyectosActivos.keySet());
            return;
        }

        // Verificar que la línea pertenece al proyecto
        Set<Vocabulario.LineasDesarrollo> lineasProyecto = lineasDesarrolloProyectos.get(idProyecto);
        if (lineasProyecto == null || !lineasProyecto.contains(lineaDesarrollo)) {
            mostrarEnConsola(String.format("❌ La línea %s no pertenece al proyecto %s", lineaDesarrollo.name(), idProyecto));
            if (lineasProyecto != null) {
                mostrarEnConsola("   Líneas del proyecto: " + lineasProyecto);
            }
            return;
        }

        // Limpiar asignaciones anteriores del desarrollador
        String proyectoAnterior = null;
        Vocabulario.LineasDesarrollo lineaAnterior = null;

        // Buscar asignación anterior del desarrollador
        for (Map.Entry<String, Map<Vocabulario.LineasDesarrollo, String>> entryProyecto : desarrolladoresPorLineaProyecto.entrySet()) {
            for (Map.Entry<Vocabulario.LineasDesarrollo, String> entryLinea : entryProyecto.getValue().entrySet()) {
                if (nombreDesarrollador.equals(entryLinea.getValue())) {
                    proyectoAnterior = entryProyecto.getKey();
                    lineaAnterior = entryLinea.getKey();
                    break;
                }
            }
            if (proyectoAnterior != null) break;
        }

        // Limpiar asignación anterior si existe
        if (proyectoAnterior != null && lineaAnterior != null) {
            desarrolladoresPorLineaProyecto.get(proyectoAnterior).remove(lineaAnterior);
            mostrarEnConsola(String.format("  🔄 Desarrollador %s liberado de proyecto %s, línea %s",
                    nombreDesarrollador, proyectoAnterior, lineaAnterior.name()));

            // Actualizar interfaz anterior
            gui.actualizarLineaDesarrollo(proyectoAnterior, lineaAnterior.name(), null, -1, null);
        }

        // Limpiar desarrollador anterior de esta línea si existe
        Map<Vocabulario.LineasDesarrollo, String> desarrolladoresProyecto = desarrolladoresPorLineaProyecto.get(idProyecto);
        if (desarrolladoresProyecto == null) {
            desarrolladoresProyecto = new HashMap<>();
            desarrolladoresPorLineaProyecto.put(idProyecto, desarrolladoresProyecto);
        }

        String desarrolladorAnterior = desarrolladoresProyecto.get(lineaDesarrollo);
        if (desarrolladorAnterior != null && !desarrolladorAnterior.equals(nombreDesarrollador)) {
            mostrarEnConsola(String.format("  🔄 Línea %s liberada de desarrollador anterior: %s",
                    lineaDesarrollo.name(), desarrolladorAnterior));
        }

        // Asignar nuevo desarrollador a la línea específica
        desarrolladoresProyecto.put(lineaDesarrollo, nombreDesarrollador);

        // Actualizar interfaz inmediatamente
        gui.actualizarLineaDesarrollo(idProyecto, lineaDesarrollo.name(), nombreDesarrollador, -1, null);

        // Mostrar mensaje en el proyecto
        mostrarMensaje(idProyecto, String.format("👤 %s asignado a línea %s", nombreDesarrollador, lineaDesarrollo.name()));

        mostrarEnConsola(String.format("✅ Desarrollador %s asignado a proyecto %s, línea %s",
                nombreDesarrollador, idProyecto, lineaDesarrollo.name()));

        // Mostrar mapeo actualizado
        mostrarMapeoDesarrolladores();
    }

    private void mostrarMapeoDesarrolladores() {
        mostrarEnConsola("👥 === MAPEO ACTUAL DE DESARROLLADORES ===");
        for (Map.Entry<String, Map<Vocabulario.LineasDesarrollo, String>> entryProyecto : desarrolladoresPorLineaProyecto.entrySet()) {
            String proyecto = entryProyecto.getKey();
            mostrarEnConsola(String.format("📋 Proyecto %s:", proyecto));

            Map<Vocabulario.LineasDesarrollo, String> desarrolladores = entryProyecto.getValue();
            if (desarrolladores.isEmpty()) {
                mostrarEnConsola("   (Sin desarrolladores asignados)");
            } else {
                for (Map.Entry<Vocabulario.LineasDesarrollo, String> entryLinea : desarrolladores.entrySet()) {
                    mostrarEnConsola(String.format("   - %s: %s", entryLinea.getKey().name(), entryLinea.getValue()));
                }
            }
        }
        mostrarEnConsola("👥 === FIN MAPEO ===");
    }

// Eliminar el método encontrarTareaParaDesarrollador ya que ahora recibimos la tarea específica

    private void procesarMensajeTareaTerminada(String mensaje) {
        try {
            String sinPrefijo = mensaje.substring("[TareaTerminada]".length());
            String[] partes = sinPrefijo.split(":", 3);

            if (partes.length >= 3) {
                String idProyecto = partes[0].trim();
                String agente = partes[1].trim();
                String mensajeTarea = partes[2].trim();

                mostrarMensaje(idProyecto, "Tarea completada por " + agente + ": " + mensajeTarea);
                notificarActividadAgente(agente, "Tarea completada en proyecto " + idProyecto);
            }
        } catch (Exception e) {
            mostrarEnConsola("Error procesando mensaje de tarea terminada: " + e.getMessage());
        }
    }

    private void procesarMensajeDecision(String mensaje) {
        mostrarEnConsola("DECISIÓN: " + mensaje.replace("[Decision->Interfaz]", "").trim());
    }

    private void procesarMensajeEstadoAgente(String remitente, String mensaje) {
        try {
            String estado = mensaje.replace("[EstadoAgente]", "").trim();
            actualizarEstadoAgente(remitente, estado);
        } catch (Exception e) {
            mostrarEnConsola("Error procesando estado de agente: " + e.getMessage());
        }
    }

    private void procesarMensajeNuevoAgente(String mensaje) {
        try {
            String info = mensaje.replace("[NuevoAgente]", "").trim();
            String[] partes = info.split(":");
            if (partes.length >= 2) {
                String nombreAgente = partes[0].trim();
                String tipoAgente = partes[1].trim();
                registrarAgente(nombreAgente, tipoAgente);
            }
        } catch (Exception e) {
            mostrarEnConsola("Error procesando nuevo agente: " + e.getMessage());
        }
    }

    public void actualizarContadorAgentes() {
        gui.actualizarContadorAgentes(estadosAgentes.size());
    }

    // Getters para acceso desde la interfaz

    /**
     * Verifica si todas las líneas de desarrollo están al 100%
     */
    private boolean verificarTodasLineasCompletas(String idProyecto, Map<Vocabulario.LineasDesarrollo, Double> progresoLineas) {
        if (progresoLineas == null || progresoLineas.isEmpty()) {
            return false;
        }

        boolean todasCompletas = true;
        int lineasCompletas = 0;
        int totalLineas = progresoLineas.size();

        mostrarEnConsola(String.format("🔍 Verificando completitud de líneas para proyecto %s:", idProyecto));

        for (Map.Entry<Vocabulario.LineasDesarrollo, Double> entry : progresoLineas.entrySet()) {
            Vocabulario.LineasDesarrollo linea = entry.getKey();
            Double progreso = entry.getValue();

            if (progreso != null && progreso >= 100.0) {
                lineasCompletas++;
                mostrarEnConsola(String.format("  ✅ %s: %.1f%% (COMPLETA)", linea.name(), progreso));
            } else {
                todasCompletas = false;
                mostrarEnConsola(String.format("  ⏳ %s: %.1f%% (PENDIENTE)", linea.name(), progreso != null ? progreso : 0.0));
            }
        }

        mostrarEnConsola(String.format("📊 Resumen: %d/%d líneas completas. ¿Todas completas? %s",
                lineasCompletas, totalLineas, todasCompletas ? "SÍ" : "NO"));

        return todasCompletas;
    }

    /**
     * Genera un informe completo de finalización del proyecto
     */
    private void generarInformeFinalizacionProyecto(String idProyecto) {
        mostrarEnConsola(String.format("📋 === GENERANDO INFORME DE FINALIZACIÓN - PROYECTO %s ===", idProyecto));

        ProponerProyecto propuesta = proyectosActivos.get(idProyecto);
        if (propuesta == null) {
            mostrarEnConsola("❌ No se encontró información del proyecto para generar informe");
            return;
        }

        StringBuilder informe = new StringBuilder();
        informe.append("🎉 ===============================================\n");
        informe.append("📋 INFORME DE FINALIZACIÓN DE PROYECTO\n");
        informe.append("🎉 ===============================================\n\n");

        // INFORMACIÓN BÁSICA DEL PROYECTO
        informe.append("📊 INFORMACIÓN GENERAL:\n");
        informe.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        informe.append(String.format("🆔 ID del Proyecto: %s\n", propuesta.getIdProyecto()));
        informe.append(String.format("📝 Nombre: %s\n", propuesta.getNombreProyecto() != null ? propuesta.getNombreProyecto() : "Sin nombre"));
        informe.append(String.format("🎯 Prioridad: %s\n", propuesta.getPrioridad()));
        informe.append(String.format("💰 Presupuesto: %.2f\n", propuesta.getPresupuesto()));
        informe.append(String.format("📅 Fecha Inicio Planificada: %s\n", propuesta.getFechaInicio()));
        informe.append(String.format("📅 Fecha Fin Planificada: %s\n", propuesta.getFechaFin()));
        informe.append(String.format("📅 Fecha de Finalización Real: %s\n", new java.util.Date()));
        informe.append("\n");

        // LÍNEAS DE DESARROLLO COMPLETADAS
        informe.append("🔧 LÍNEAS DE DESARROLLO COMPLETADAS:\n");
        informe.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");

        Set<Vocabulario.LineasDesarrollo> lineasProyecto = lineasDesarrolloProyectos.get(idProyecto);
        Map<Vocabulario.LineasDesarrollo, Double> progresoLineas = progresoLineasDesarrollo.get(idProyecto);
        Map<Vocabulario.LineasDesarrollo, String> desarrolladoresProyecto = desarrolladoresPorLineaProyecto.get(idProyecto);

        if (lineasProyecto != null && progresoLineas != null) {
            for (Vocabulario.LineasDesarrollo linea : lineasProyecto) {
                Double progreso = progresoLineas.get(linea);
                String desarrollador = desarrolladoresProyecto != null ? desarrolladoresProyecto.get(linea) : null;

                informe.append(String.format("✅ %s: %.1f%% - Desarrollador: %s\n",
                        linea.name(),
                        progreso != null ? progreso : 0.0,
                        desarrollador != null ? desarrollador : "No asignado"));
            }
            informe.append(String.format("📊 Total de líneas completadas: %d\n", lineasProyecto.size()));
        }
        informe.append("\n");

        // RECURSOS UTILIZADOS
        informe.append("📦 RECURSOS UTILIZADOS:\n");
        informe.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");

        // Recursos estimados vs utilizados
        List<RecursoProyecto> recursosEstimados = recursosEstimadosProyectos.get(idProyecto);
        if (recursosEstimados != null && !recursosEstimados.isEmpty()) {
            informe.append("📋 Recursos Estimados Inicialmente:\n");
            for (RecursoProyecto recurso : recursosEstimados) {
                informe.append(String.format("  • %s\n", recurso.getTipoRecurso().name().toString()));
            }
            informe.append("\n");
        }

        // Recursos realmente utilizados por línea
        Map<Vocabulario.LineasDesarrollo, List<RecursoEntregado>> recursosLineas = recursosLineasDesarrollo.get(idProyecto);
        if (recursosLineas != null) {
            informe.append("📦 Recursos Utilizados por Línea:\n");
            int totalRecursosUtilizados = 0;

            for (Map.Entry<Vocabulario.LineasDesarrollo, List<RecursoEntregado>> entry : recursosLineas.entrySet()) {
                Vocabulario.LineasDesarrollo linea = entry.getKey();
                List<RecursoEntregado> recursos = entry.getValue();

                if (recursos != null && !recursos.isEmpty()) {
                    informe.append(String.format("  🔧 %s:\n", linea.name()));
                    for (RecursoEntregado recurso : recursos) {
                        informe.append(String.format("    • %s\n", recurso.getTipoRecurso().name().toString()));
                        totalRecursosUtilizados++;
                    }
                } else {
                    informe.append(String.format("  🔧 %s: Sin recursos específicos asignados\n", linea.name()));
                }
            }
            informe.append(String.format("📊 Total de recursos utilizados: %d\n", totalRecursosUtilizados));
        }
        informe.append("\n");

        // EQUIPO DE DESARROLLO
        informe.append("👥 EQUIPO DE DESARROLLO:\n");
        informe.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");

        if (desarrolladoresProyecto != null && !desarrolladoresProyecto.isEmpty()) {
            Set<String> desarrolladoresUnicos = new HashSet<>(desarrolladoresProyecto.values());
            informe.append(String.format("👨‍💻 Total de desarrolladores: %d\n", desarrolladoresUnicos.size()));
            informe.append("📋 Asignaciones por línea:\n");

            for (Map.Entry<Vocabulario.LineasDesarrollo, String> entry : desarrolladoresProyecto.entrySet()) {
                informe.append(String.format("  • %s: %s\n", entry.getKey().name(), entry.getValue()));
            }

            informe.append("\n👥 Desarrolladores participantes:\n");
            for (String desarrollador : desarrolladoresUnicos) {
                informe.append(String.format("  • %s\n", desarrollador));
            }
        } else {
            informe.append("⚠️ No se registraron desarrolladores asignados\n");
        }
        informe.append("\n");

        // ESTADÍSTICAS FINALES
        informe.append("📈 ESTADÍSTICAS FINALES:\n");
        informe.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        informe.append("✅ Estado: COMPLETADO AL 100%\n");
        informe.append(String.format("🎯 Todas las líneas de desarrollo finalizadas: %s\n",
                lineasProyecto != null ? lineasProyecto.size() + " líneas" : "0 líneas"));

        // Calcular duración si es posible
        if (propuesta.getFechaInicio() != null) {
            long duracionMs = new java.util.Date().getTime() - propuesta.getFechaInicio().getTime();
            long duracionDias = duracionMs / (1000 * 60 * 60 * 24);
            informe.append(String.format("⏱️ Duración del proyecto: %d días\n", duracionDias));
        }

        informe.append("🏆 Proyecto finalizado exitosamente\n");
        informe.append("\n");
        informe.append("🎉 ===============================================\n");
        informe.append("📋 FIN DEL INFORME\n");
        informe.append("🎉 ===============================================\n");

        // Mostrar el informe completo en la consola del proyecto
        String informeCompleto = informe.toString();
        mostrarMensaje(idProyecto, informeCompleto);

        // También mostrarlo en la consola general
        mostrarEnConsola("📋 INFORME DE FINALIZACIÓN GENERADO PARA PROYECTO " + idProyecto);
        mostrarEnConsola(informeCompleto);

        // Actualizar estado final
        actualizarEstadoProyecto(idProyecto, "✅ COMPLETADO - Informe generado");

        mostrarEnConsola(String.format("📋 === INFORME DE FINALIZACIÓN COMPLETADO - PROYECTO %s ===", idProyecto));
    }
    public Map<String, ProponerProyecto> getProyectosActivos() {
        return new HashMap<>(proyectosActivos);
    }

    public Map<String, String> getEstadosAgentes() {
        return new HashMap<>(estadosAgentes);
    }

    public Set<String> getTiposAgentesConocidos() {
        return new HashSet<>(tiposAgentesConocidos);
    }
}
