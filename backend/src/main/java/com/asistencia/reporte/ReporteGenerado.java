package com.asistencia.reporte;

import com.asistencia.auth.Usuario;
import com.asistencia.departamento.Departamento;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;

@Entity
@Table(name = "reportes_generados")
public class ReporteGenerado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "solicitado_por", nullable = false)
    private Usuario solicitadoPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "departamento_id")
    private Departamento departamento;

    @Column(name = "tipo_reporte", nullable = false, length = 50)
    private String tipoReporte;

    @Column(nullable = false, length = 15)
    private String formato;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "parametros_filtro", columnDefinition = "jsonb")
    private String parametrosFiltro;

    @Column(name = "generado_con_ia", nullable = false)
    private boolean generadoConIa = false;

    @Column(name = "prompt_usuario", columnDefinition = "TEXT")
    private String promptUsuario;

    @Column(name = "resumen_ia", columnDefinition = "TEXT")
    private String resumenIa;

    @Column(name = "modelo_ia", length = 80)
    private String modeloIa;

    @Column(nullable = false, length = 25)
    private String estado = "COMPLETADO";

    @Column(name = "creado_en", nullable = false, updatable = false)
    private OffsetDateTime creadoEn;

    @PrePersist
    void onCreate() {
        if (creadoEn == null) {
            creadoEn = OffsetDateTime.now();
        }
    }

    public Long getId() { return id; }
    public Usuario getSolicitadoPor() { return solicitadoPor; }
    public void setSolicitadoPor(Usuario solicitadoPor) { this.solicitadoPor = solicitadoPor; }
    public Departamento getDepartamento() { return departamento; }
    public void setDepartamento(Departamento departamento) { this.departamento = departamento; }
    public String getTipoReporte() { return tipoReporte; }
    public void setTipoReporte(String tipoReporte) { this.tipoReporte = tipoReporte; }
    public String getFormato() { return formato; }
    public void setFormato(String formato) { this.formato = formato; }
    public String getParametrosFiltro() { return parametrosFiltro; }
    public void setParametrosFiltro(String parametrosFiltro) { this.parametrosFiltro = parametrosFiltro; }
    public boolean isGeneradoConIa() { return generadoConIa; }
    public void setGeneradoConIa(boolean generadoConIa) { this.generadoConIa = generadoConIa; }
    public String getPromptUsuario() { return promptUsuario; }
    public void setPromptUsuario(String promptUsuario) { this.promptUsuario = promptUsuario; }
    public String getResumenIa() { return resumenIa; }
    public void setResumenIa(String resumenIa) { this.resumenIa = resumenIa; }
    public String getModeloIa() { return modeloIa; }
    public void setModeloIa(String modeloIa) { this.modeloIa = modeloIa; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public OffsetDateTime getCreadoEn() { return creadoEn; }
}
