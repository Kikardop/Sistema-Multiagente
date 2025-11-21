package es.ujaen.ssmmaa.onto.soporte;

public class ContenedorAgentes {

    //Nombre del agente
    String nombreAgente;
    //Tipo del agente
    String tipoAgente;
    //Argumentos del agente
    Object[] argumentos;

    //Constructor
    public ContenedorAgentes(String nombre, String tipoAgente, Object[] argumentos){
        this.nombreAgente = nombre;
        this.tipoAgente = tipoAgente;
        this.argumentos = argumentos;
    }

    public String getNombreAgente() {
        return nombreAgente;
    }

    public String getTipoAgente() {
        return tipoAgente;
    }

    public Object[] getArgumentos() {
        return argumentos;
    }
}
