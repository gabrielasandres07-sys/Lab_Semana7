/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

/**
 *
 * @author USER
 */

import java.util.Objects;

public class Parrafo {

 
    public static final int IZQUIERDA = 0;
    public static final int CENTRO = 1;
    public static final int DERECHA = 2;
    public static final int JUSTIFICADO = 3;

    public static final int SIN_LISTA = 0;
    public static final int VINETA = 1;
    public static final int NUMERADA = 2;

    private int inicio;
    private int alineacion;
    private float interlineado;
    private int tipoLista;

    public Parrafo(int inicio, int alineacion, float interlineado, int tipoLista) {
        this.inicio = inicio;
        this.alineacion = alineacion;
        this.interlineado = interlineado;
        this.tipoLista = tipoLista;
    }

    public Parrafo(int inicio) {
        this(inicio, IZQUIERDA, 1.0f, SIN_LISTA);
    }

    public int getInicio()         { return inicio; }
    public int getAlineacion()     { return alineacion; }
    public float getInterlineado() { return interlineado; }
    public int getTipoLista()      { return tipoLista; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Parrafo)) return false;
        Parrafo p = (Parrafo) o;
        return inicio == p.inicio
                && alineacion == p.alineacion
                && Float.compare(interlineado, p.interlineado) == 0
                && tipoLista == p.tipoLista;
    }

    @Override
    public int hashCode() {
        return Objects.hash(inicio, alineacion, interlineado, tipoLista);
    }

    @Override
    public String toString() {
        return "Parrafo[inicio=" + inicio + ", alineacion=" + alineacion  + ", interlineado=" + interlineado + ", lista=" + tipoLista + "]";
    }
}
