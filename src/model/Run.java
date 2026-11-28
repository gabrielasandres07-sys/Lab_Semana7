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

public class Run {

    public static final int NEGRITA   = 1;       
    public static final int CURSIVA   = 1 << 1;  
    public static final int SUBRAYADO = 1 << 2; 
    public static final int TACHADO   = 1 << 3; 
    public static final int SIN_RESALTADO = 0xFFFFFF;

    private int inicio;
    private int longitud;
    private String fuente;
    private int tamano;
    private int banderas;
    private int color;      
    private int resaltado;  

    public Run(int inicio, int longitud, String fuente, int tamano,int banderas, int color, int resaltado) {
        this.inicio = inicio;
        this.longitud = longitud;
        this.fuente = fuente;
        this.tamano = tamano;
        this.banderas = banderas & 0x0F;
        this.color = color & 0xFFFFFF;
        this.resaltado = resaltado & 0xFFFFFF;
    }

    public Run(int inicio, int longitud, String fuente, int tamano, int banderas, int color) {
        this(inicio, longitud, fuente, tamano, banderas, color, SIN_RESALTADO);
    }

    public Run(int inicio, int longitud, String fuente, int tamano, int banderas, int r, int g, int b, int resR, int resG, int resB) {
        this(inicio, longitud, fuente, tamano, banderas, ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF), ((resR & 0xFF) << 16) | ((resG & 0xFF) << 8) | (resB & 0xFF));
    }

    public int getInicio()    { return inicio; }
    public int getLongitud()  { return longitud; }
    public int getFin()       { return inicio + longitud; }
    public String getFuente() { return fuente; }
    public int getTamano()    { return tamano; }
    public int getBanderas()  { return banderas; }
    public int getColor()     { return color; }
    public int getResaltado() { return resaltado; }

    public void setLongitud(int longitud) { this.longitud = longitud; }

    public boolean isNegrita()   { return (banderas & NEGRITA) != 0; }
    public boolean isCursiva()   { return (banderas & CURSIVA) != 0; }
    public boolean isSubrayado() { return (banderas & SUBRAYADO) != 0; }
    public boolean isTachado()   { return (banderas & TACHADO) != 0; }
    public boolean tieneResaltado() { return resaltado != SIN_RESALTADO; }

    public int getRojo()  { return (color >> 16) & 0xFF; }
    public int getVerde() { return (color >> 8) & 0xFF; }
    public int getAzul()  { return color & 0xFF; }

    public int getColorR() { return getRojo(); }
    public int getColorG() { return getVerde(); }
    public int getColorB() { return getAzul(); }

    public int getResaltadoR() { return (resaltado >> 16) & 0xFF; }
    public int getResaltadoG() { return (resaltado >> 8) & 0xFF; }
    public int getResaltadoB() { return resaltado & 0xFF; }

   
    public boolean mismoFormato(Run o) {
        return tamano == o.tamano && banderas == o.banderas && color == o.color && resaltado == o.resaltado && Objects.equals(fuente, o.fuente);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Run)) return false;
        Run r = (Run) o;
        return inicio == r.inicio && longitud == r.longitud && mismoFormato(r);
    }

    @Override
    public int hashCode() {
        return Objects.hash(inicio, longitud, fuente, tamano, banderas, color, resaltado);
    }

    @Override
    public String toString() {
        return String.format("Run[%d+%d, %s %dpt, banderas=%s, color=#%06X, resaltado=#%06X]",
                inicio, longitud, fuente, tamano, Integer.toBinaryString(banderas), color, resaltado);
    }
}