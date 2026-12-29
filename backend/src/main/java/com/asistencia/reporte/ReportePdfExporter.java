package com.asistencia.reporte;

import com.asistencia.reporte.dto.ReporteAnalisisResponse;
import com.asistencia.reporte.dto.ReporteDetalleItem;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Component
public class ReportePdfExporter {

    private static final Color NAVY = new Color(30, 58, 138);
    private static final Color SLATE_BG = new Color(241, 245, 249);
    private static final Color BORDER = new Color(203, 213, 225);
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DateTimeFormatter D_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] exportar(ReporteAnalisisResponse analisis, List<ReporteDetalleItem> todosLosRegistros, ZoneId zone) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4.rotate(), 28, 28, 30, 28);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, NAVY);
            Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, new Color(71, 85, 105));
            Font kpiLabelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, new Color(71, 85, 105));
            Font kpiValFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, NAVY);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.WHITE);
            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 8f, new Color(15, 23, 42));

            Paragraph title = new Paragraph("AsistIA — Reporte de Control de Asistencia", titleFont);
            title.setSpacingAfter(4);
            doc.add(title);

            Paragraph meta = new Paragraph(
                    String.format(Locale.US,
                            "Periodo: %s al %s  |  Tipo: %s  |  Festivos excluidos: %d  |  Registros: %d",
                            analisis.desde().format(D_FMT),
                            analisis.hasta().format(D_FMT),
                            analisis.tipoReporte().name(),
                            analisis.diasFestivosExcluidos(),
                            todosLosRegistros.size()),
                    subFont
            );
            meta.setSpacingAfter(12);
            doc.add(meta);

            // Resumen KPI (4 tarjetas)
            var kpis = analisis.kpis();
            PdfPTable kpiTable = new PdfPTable(4);
            kpiTable.setWidthPercentage(100);
            kpiTable.setSpacingAfter(14);
            agregarKpi(kpiTable, "Puntualidad", String.format(Locale.US, "%.1f%%", kpis.porcentajePuntualidad()), kpiLabelFont, kpiValFont);
            agregarKpi(kpiTable, "Tasa de Ausentismo", String.format(Locale.US, "%.1f%% (%d)", kpis.tasaAusentismo(), kpis.totalAusencias()), kpiLabelFont, kpiValFont);
            agregarKpi(kpiTable, "Total Retardos", String.valueOf(kpis.totalRetardos()), kpiLabelFont, kpiValFont);
            agregarKpi(kpiTable, "Jornadas Esperadas / Justificadas", kpis.jornadasEsperadas() + " / " + kpis.totalJustificados(), kpiLabelFont, kpiValFont);
            doc.add(kpiTable);

            // Tabla detallada
            PdfPTable table = new PdfPTable(new float[]{1.1f, 2.1f, 1.5f, 1.6f, 1.6f, 0.9f, 1.0f, 1.3f, 1.8f});
            table.setWidthPercentage(100);
            table.setHeaderRows(1);

            for (String h : new String[]{"Fecha", "Empleado", "Departamento", "Entrada exacta", "Salida exacta", "Retardo", "Trabajado", "Estado", "Novedad / Obs."}) {
                PdfPCell c = new PdfPCell(new Phrase(h, headerFont));
                c.setBackgroundColor(NAVY);
                c.setPadding(5);
                c.setBorderColor(NAVY);
                table.addCell(c);
            }

            boolean alt = false;
            for (ReporteDetalleItem item : todosLosRegistros) {
                Color bg = alt ? SLATE_BG : Color.WHITE;
                alt = !alt;
                String entrada = item.fechaHoraEntrada() != null ? item.fechaHoraEntrada().atZoneSameInstant(zone).format(DT_FMT) : "Sin registro";
                String salida = item.fechaHoraSalida() != null ? item.fechaHoraSalida().atZoneSameInstant(zone).format(DT_FMT) : "Pendiente";
                String retardo = item.minutosRetardo() > 0 ? "+" + item.minutosRetardo() + " min" : "0 min";
                String trabajado = item.minutosTrabajados() > 0 ? (item.minutosTrabajados() / 60) + "h " + (item.minutosTrabajados() % 60) + "m" : "—";
                String extra = item.tipoNovedadNombre() != null ? item.tipoNovedadNombre()
                        : (item.observaciones() != null ? item.observaciones() : "—");

                agregarCelda(table, item.fecha().format(D_FMT), cellFont, bg);
                agregarCelda(table, item.codigoEmpleado() + " · " + item.empleadoNombre(), cellFont, bg);
                agregarCelda(table, item.departamentoNombre(), cellFont, bg);
                agregarCelda(table, entrada, cellFont, bg);
                agregarCelda(table, salida, cellFont, bg);
                agregarCelda(table, retardo, cellFont, bg);
                agregarCelda(table, trabajado, cellFont, bg);
                agregarCelda(table, item.estado().name(), cellFont, bg);
                agregarCelda(table, extra, cellFont, bg);
            }

            if (todosLosRegistros.isEmpty()) {
                PdfPCell empty = new PdfPCell(new Phrase("No se encontraron registros para los filtros seleccionados.", cellFont));
                empty.setColspan(9);
                empty.setPadding(10);
                empty.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(empty);
            }

            doc.add(table);
            doc.close();
            return out.toByteArray();
        } catch (DocumentException e) {
            throw new IllegalStateException("Error generando el archivo PDF del reporte.", e);
        }
    }

    private void agregarKpi(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(SLATE_BG);
        cell.setBorderColor(BORDER);
        cell.setPadding(8);
        Paragraph p1 = new Paragraph(label, labelFont);
        p1.setSpacingAfter(2);
        Paragraph p2 = new Paragraph(value, valueFont);
        cell.addElement(p1);
        cell.addElement(p2);
        table.addCell(cell);
    }

    private void agregarCelda(PdfPTable table, String text, Font font, Color bg) {
        PdfPCell c = new PdfPCell(new Phrase(text != null ? text : "—", font));
        c.setBackgroundColor(bg);
        c.setBorderColor(BORDER);
        c.setPadding(4.5f);
        table.addCell(c);
    }
}
