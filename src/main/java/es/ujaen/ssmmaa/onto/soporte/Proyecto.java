package es.ujaen.ssmmaa.onto.soporte;

import es.ujaen.ssmmaa.onto.Vocabulario;
import jade.util.leap.Serializable;

import java.util.Date;


/**
 * Clase que representa un proyecto en el sistema
 */
public class Proyecto implements Serializable {
    private String id;
    private String nombre;
    private Date fechaInicio;
    private Date fechaFinEstimada;
    private Vocabulario.Prioridad prioridad;
    private String estado;
    private int progreso;

    public Proyecto() {}

    public Proyecto(String id, String nombre, Date fechaInicio, Date fechaFin, Vocabulario.Prioridad prioridad) {
        this.id = id;
        this.nombre = nombre;
        this.fechaInicio = fechaInicio;
        this.fechaFinEstimada = fechaFin;
        this.estado = "Iniciado";
        this.prioridad = prioridad;
        this.progreso = 0;
    }

    // Getters y Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public Date getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(Date fechaInicio) { this.fechaInicio = fechaInicio; }

    public Date getFechaFinEstimada() { return fechaFinEstimada; }
    public void setFechaFinEstimada(Date fechaFinEstimada) { this.fechaFinEstimada = fechaFinEstimada; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public int getProgreso() { return progreso; }
    public void setProgreso(int progreso) { this.progreso = progreso; }

    public Vocabulario.Prioridad getPrioridad() { return prioridad; }
    public void setPrioridad(Vocabulario.Prioridad prioridad) { this.prioridad = prioridad; }

}
