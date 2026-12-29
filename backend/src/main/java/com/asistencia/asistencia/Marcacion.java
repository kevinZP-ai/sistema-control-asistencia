package com.asistencia.asistencia;

import com.asistencia.auth.Usuario;
import com.asistencia.common.enums.TipoMarcacion;
import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "marcaciones")
public class Marcacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "asistencia_diaria_id", nullable = false)
    private AsistenciaDiaria asistenciaDiaria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private TipoMarcacion tipo;

    @Column(name = "fecha_hora_registro", nullable = false)
    private OffsetDateTime fechaHoraRegistro;

    @Column(nullable = false, length = 40)
    private String origen = "WEB";

    @Column(name = "ip_origen", length = 64)
    private String ipOrigen;

    @Column(name = "es_ajuste", nullable = false)
    private boolean esAjuste = false;

    @Column(name = "marcacion_corregida_id")
    private Long marcacionCorregidaId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registrado_por", nullable = false)
    private Usuario registradoPor;

    @Column(name = "motivo_ajuste", columnDefinition = "TEXT")
    private String motivoAjuste;

    public Long getId() { return id; }
    public AsistenciaDiaria getAsistenciaDiaria() { return asistenciaDiaria; }
    public void setAsistenciaDiaria(AsistenciaDiaria asistenciaDiaria) { this.asistenciaDiaria = asistenciaDiaria; }
    public TipoMarcacion getTipo() { return tipo; }
    public void setTipo(TipoMarcacion tipo) { this.tipo = tipo; }
    public OffsetDateTime getFechaHoraRegistro() { return fechaHoraRegistro; }
    public void setFechaHoraRegistro(OffsetDateTime fechaHoraRegistro) { this.fechaHoraRegistro = fechaHoraRegistro; }
    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }
    public String getIpOrigen() { return ipOrigen; }
    public void setIpOrigen(String ipOrigen) { this.ipOrigen = ipOrigen; }
    public boolean isEsAjuste() { return esAjuste; }
    public void setEsAjuste(boolean esAjuste) { this.esAjuste = esAjuste; }
    public Long getMarcacionCorregidaId() { return marcacionCorregidaId; }
    public void setMarcacionCorregidaId(Long marcacionCorregidaId) { this.marcacionCorregidaId = marcacionCorregidaId; }
    public Usuario getRegistradoPor() { return registradoPor; }
    public void setRegistradoPor(Usuario registradoPor) { this.registradoPor = registradoPor; }
    public String getMotivoAjuste() { return motivoAjuste; }
    public void setMotivoAjuste(String motivoAjuste) { this.motivoAjuste = motivoAjuste; }
}
