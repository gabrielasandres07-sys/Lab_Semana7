/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

/**
 *
 * @author USER
 */
import java.util.Arrays;


public class TablaEdt {

    public static final char MARCADOR = '\uFFFC';
    public static final int MAX_FILAS = 50;
    public static final int MAX_COLUMNAS = 20;
    public static final short ANCHO_PREDETERMINADO = 100;

    private int posicion;
    private int filas;
    private int columnas;
    private short[] anchosColumnas;
    private Celda[][] celdas;

    public TablaEdt(int posicion, int filas, int columnas, short[] anchosColumnas, Celda[][] celdas) {
        this.posicion = posicion;
        this.filas = filas;
        this.columnas = columnas;
        this.anchosColumnas = anchosColumnas;
        this.celdas = celdas;
    }
    public TablaEdt(int posicion, int filas, int columnas) {
        this.posicion = posicion;
        this.filas = filas;
        this.columnas = columnas;
        this.anchosColumnas = new short[columnas];
        Arrays.fill(anchosColumnas, ANCHO_PREDETERMINADO);
        this.celdas = new Celda[filas][columnas];
        for (int f = 0; f < filas; f++) {
            for (int c = 0; c < columnas; c++) {
                celdas[f][c] = new Celda();
            }
        }
    }

    public int getPosicion() { return posicion; }
    public void setPosicion(int posicion) { this.posicion = posicion; }

    public int getFilas() { return filas; }
    public int getColumnas() { return columnas; }

    public short[] getAnchosColumnas() { return anchosColumnas; }
    public void setAnchoColumna(int columna, short ancho) { anchosColumnas[columna] = ancho; }

    public Celda getCelda(int fila, int columna) { return celdas[fila][columna]; }
    public void setCelda(int fila, int columna, Celda celda) { celdas[fila][columna] = celda; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TablaEdt)) return false;
        TablaEdt t = (TablaEdt) o;
        return posicion == t.posicion && filas == t.filas && columnas == t.columnas && Arrays.equals(anchosColumnas, t.anchosColumnas) && Arrays.deepEquals(celdas, t.celdas);
    }

    @Override
    public int hashCode() {
        int h = 31 * posicion + 17 * filas + columnas;
        h = 31 * h + Arrays.hashCode(anchosColumnas);
        return 31 * h + Arrays.deepHashCode(celdas);
    }

    @Override
    public String toString() {
        return "TablaEdt[pos=" + posicion + ", " + filas + "x" + columnas + "]";
    }
}