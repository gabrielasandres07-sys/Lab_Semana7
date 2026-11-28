/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

/**
 *
 * @author USER
 */

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Celda {

    public static final int FONDO_BLANCO = 0xFFFFFF;

    private int fondo;        
    private int alineacion;  
    private String texto;
    private List<Run> runs;

    public Celda(int fondoR, int fondoG, int fondoB, int alineacion, String texto, List<Run> runs) {
        this(((fondoR & 0xFF) << 16) | ((fondoG & 0xFF) << 8) | (fondoB & 0xFF),
                alineacion, texto, runs);
    }

    public Celda(int fondo, int alineacion, String texto, List<Run> runs) {
        this.fondo = fondo & 0xFFFFFF;
        this.alineacion = alineacion;
        this.texto = texto == null ? "" : texto;
        this.runs = runs == null ? new ArrayList<>() : runs;
    }

    public Celda() {
        this(FONDO_BLANCO, Parrafo.IZQUIERDA, "", new ArrayList<>());
    }

    public int getFondo() { return fondo; }
    public int getFondoR() { return (fondo >> 16) & 0xFF; }
    public int getFondoG() { return (fondo >> 8) & 0xFF; }
    public int getFondoB() { return fondo & 0xFF; }
    public void setFondo(int fondo) { this.fondo = fondo & 0xFFFFFF; }

    public int getAlineacion() { return alineacion; }
    public void setAlineacion(int alineacion) { this.alineacion = alineacion; }

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto == null ? "" : texto; }

    public List<Run> getRuns() { return runs; }
    public void setRuns(List<Run> runs) { this.runs = runs == null ? new ArrayList<>() : runs; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Celda)) return false;
        Celda c = (Celda) o;
        return fondo == c.fondo && alineacion == c.alineacion && texto.equals(c.texto) && runs.equals(c.runs);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fondo, alineacion, texto, runs);
    }

    @Override
    public String toString() {
        return String.format("Celda[\"%s\", fondo=#%06X, al=%d, %d runs]",texto, fondo, alineacion, runs.size());
    }
}