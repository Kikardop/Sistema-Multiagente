package es.ujaen.ssmmaa.onto.soporte;

import es.ujaen.ssmmaa.onto.elementos.acciones.ProponerProyecto;
import jade.util.leap.Serializable;

import java.util.Queue;

/**
 * Clase que encapsula un proyecto con sus mensajes asociados
 */
public class MensajeProyecto implements Serializable {
    private ProponerProyecto propuesta;
    private Queue<String> listaMensajes;

    public MensajeProyecto() {}

    public MensajeProyecto(ProponerProyecto propuesta, Queue<String> listaMensajes) {
        this.propuesta = propuesta;
        this.listaMensajes = listaMensajes;
    }

    public ProponerProyecto getPropuesta() {
        return propuesta;
    }

    public void setPropuesta(ProponerProyecto propuesta) {
        this.propuesta = propuesta;
    }

    public Queue<String> getListaMensajes() {
        return listaMensajes;
    }

    public void setListaMensajes(Queue<String> listaMensajes) {
        this.listaMensajes = listaMensajes;
    }

    // Método de compatibilidad para obtener ID del proyecto
    public String getIdProyecto() {
        return propuesta != null ? propuesta.getIdProyecto() : null;
    }
}
