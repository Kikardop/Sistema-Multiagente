/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */

package es.ujaen.ssmmaa.onto.elementos.Tareas;
import es.ujaen.ssmmaa.onto.Vocabulario;
import jade.core.AID;

/**
 * Comportamiento necesario para que un agente pueda añadir y eliminar agentes
 * que coincidan con la suscripción establecida en el servicio de páginas
 * amarillas.
 * @author pedroj
 */
public interface SubscripcionDF {
    public void addAgent(AID agente, Vocabulario.NombreServicio servicio);
    public boolean removeAgent(AID agente, Vocabulario.NombreServicio servicio);
}
