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

public class DocumentoEdt {

    private String autor = "";
    private String titulo = "";
    private String texto = "";
    private List<Run> runs = new ArrayList<>();
    private List<Parrafo> parrafos = new ArrayList<>();
    private List<TablaEdt> tablas = new ArrayList<>();
    private long fechaCreacion;       
    private long fechaModificacion;   
    private boolean comprimido;       

    public DocumentoEdt() {
        long ahora = System.currentTimeMillis();
        fechaCreacion = ahora;
        fechaModificacion = ahora;
    }

    public String getAutor() { return autor; }
    public void setAutor(String autor) { this.autor = autor == null ? "" : autor; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo == null ? "" : titulo; }

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto == null ? "" : texto; }


    public List<Run> getRuns() { return runs; }
    public void setRuns(List<Run> runs) { this.runs = runs == null ? new ArrayList<>() : runs; }
    public void agregarRun(Run r) { runs.add(r); }


    public List<Parrafo> getParrafos() { return parrafos; }
    public void setParrafos(List<Parrafo> parrafos) {
        this.parrafos = parrafos == null ? new ArrayList<>() : parrafos;
    }
    public void agregarParrafo(Parrafo p) { parrafos.add(p); }


    public List<TablaEdt> getTablas() { return tablas; }
    public void setTablas(List<TablaEdt> tablas) {
        this.tablas = tablas == null ? new ArrayList<>() : tablas;
    }
    public void agregarTabla(TablaEdt t) { tablas.add(t); }


    public long getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(long f) { this.fechaCreacion = f; }

    public long getFechaModificacion() { return fechaModificacion; }
    public void setFechaModificacion(long f) { this.fechaModificacion = f; }


    public boolean isComprimido() { return comprimido; }
    public void setComprimido(boolean comprimido) { this.comprimido = comprimido; }

    public boolean mismoContenido(DocumentoEdt o) {
        if (o == null) return false;
        return fechaCreacion == o.fechaCreacion && comprimido == o.comprimido && autor.equals(o.autor) && titulo.equals(o.titulo)
                && texto.equals(o.texto)
                && runs.equals(o.runs)
                && parrafos.equals(o.parrafos)
                && tablas.equals(o.tablas);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DocumentoEdt)) return false;
        DocumentoEdt d = (DocumentoEdt) o;
        return mismoContenido(d) && fechaModificacion == d.fechaModificacion;
    }

    @Override
    public int hashCode() {
        return Objects.hash(autor, titulo, texto, runs, parrafos, tablas, fechaCreacion, comprimido);
    }

    @Override
    public String toString() {
        return "DocumentoEdt[titulo=" + titulo + ", autor=" + autor + ", " + texto.length() + " caracteres, " + runs.size() + " runs, "
                + parrafos.size() + " párrafos, " + tablas.size() + " tablas, comprimido=" + comprimido + "]";
    }
}