package com.asistencia.asistencia;

import com.asistencia.common.enums.EstadoAsistencia;
import com.asistencia.empleado.Empleado;
import com.asistencia.turno.Turno;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "asistencia_diaria")
public class AsistenciaDiaria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empleado_id", nullable = false)
    private Empleado empleado;

    @Column(nullable = false)
    private LocalDate fecha;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "turno_id", nullable = false)
    private Turno turno;

    @Column(name = "fecha_hora_entrada")
    private OffsetDateTime fechaHoraEntrada;

    @Column(name = "fecha_hora_salida")
    private OffsetDateTime fechaHoraSalida;

    @Column(name = "minutos_retardo", nullable = false)
    private int minutosRetardo = 0;

    @Column(name = "minutos_trabajados", nullable = false)
    private int minutosTrabajados = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private EstadoAsistencia estado;

    @Column(name = "novedad_id")
    private Long novedadId;

    @Column(columnDefinition = "TEXT")
    private String observaciones;

    public Long getId() { return id; }
    public Empleado getEmpleado() { return empleado; }
    public void setEmpleado(Empleado empleado) { this.empleado = empleado; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public Turno getTurno() { return turno; }
    public void setTurno(Turno turno) { this.turno = turno; }
    public OffsetDateTime getFechaHoraEntrada() { return fechaHoraEntrada; }
    public void setFechaHoraEntrada(OffsetDateTime fechaHoraEntrada) { this.fechaHoraEntrada = fechaHoraEntrada; }
    public OffsetDateTime getFechaHoraSalida() { return fechaHoraSalida; }
    public void setFechaHoraSalida(OffsetDateTime fechaHoraSalida) { this.fechaHoraSalida = fechaHoraSalida; }
    public int getMinutosRetardo() { return minutosRetardo; }
    public void setMinutosRetardo(int minutosRetardo) { this.minutosRetardo = minutosRetardo; }
    public int getMinutosTrabajados() { return minutosTrabajados; }
    public void setMinutosTrabajados(int minutosTrabajados) { this.minutosTrabajados = minutosTrabajados; }
    public EstadoAsistencia getEstado() { return estado; }
    public void setEstado(EstadoAsistencia estado) { this.estado = estado; }
    public Long getNovedadId() { return novedadId; }
    public void setNovedadId(Long novedadId) { this.novedadId = novedadId; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
}
