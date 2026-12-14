package com.asistencia.tiponovedad;

import jakarta.persistence.*;

@Entity
@Table(name = "tipos_novedad")
public class TipoNovedad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String codigo;

    @Column(nullable = false, unique = true, length = 120)
    private String nombre;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Column(name = "justifica_ausencia", nullable = false)
    private boolean justificaAusencia = true;

    @Column(name = "es_remunerada", nullable = false)
    private boolean esRemunerada = true;

    @Column(name = "requiere_soporte", nullable = false)
    private boolean requiereSoporte = false;

    @Column(name = "requiere_aprobacion", nullable = false)
    private boolean requiereAprobacion = true;

    @Column(nullable = false)
    private boolean activo = true;

    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public boolean isJustificaAusencia() { return justificaAusencia; }
    public void setJustificaAusencia(boolean justificaAusencia) { this.justificaAusencia = justificaAusencia; }
    public boolean isEsRemunerada() { return esRemunerada; }
    public void setEsRemunerada(boolean esRemunerada) { this.esRemunerada = esRemunerada; }
    public boolean isRequiereSoporte() { return requiereSoporte; }
    public void setRequiereSoporte(boolean requiereSoporte) { this.requiereSoporte = requiereSoporte; }
    public boolean isRequiereAprobacion() { return requiereAprobacion; }
    public void setRequiereAprobacion(boolean requiereAprobacion) { this.requiereAprobacion = requiereAprobacion; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
