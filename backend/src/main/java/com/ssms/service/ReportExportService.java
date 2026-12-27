package com.ssms.service;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.List;

@Service
public class ReportExportService {

    public byte[] buildExcel(String sheetName, List<String> headers, List<List<String>> rows) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet(sheetName);
            CellStyle headerStyle = wb.createCellStyle();
            org.apache.poi.ss.usermodel.Font font = wb.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(font);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.size(); i++) {
                org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers.get(i));
                cell.setCellStyle(headerStyle);
            }
            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r + 1);
                List<String> values = rows.get(r);
                for (int c = 0; c < values.size(); c++) {
                    row.createCell(c).setCellValue(values.get(c) == null ? "" : values.get(c));
                }
            }
            for (int i = 0; i < headers.size(); i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate Excel export", e);
        }
    }

    public byte[] buildPdfTable(String title, String subtitle, List<String> headers, List<List<String>> rows) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4.rotate(), 32, 32, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(30, 58, 95));
            Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(100, 116, 139));
            Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, new Color(30, 41, 59));

            Paragraph pTitle = new Paragraph(title, titleFont);
            pTitle.setSpacingAfter(4);
            doc.add(pTitle);

            if (subtitle != null && !subtitle.isBlank()) {
                Paragraph pSub = new Paragraph(subtitle, subFont);
                pSub.setSpacingAfter(14);
                doc.add(pSub);
            }

            PdfPTable table = new PdfPTable(headers.size());
            table.setWidthPercentage(100);
            for (String h : headers) {
                PdfPCell c = new PdfPCell(new Phrase(h, headFont));
                c.setBackgroundColor(new Color(30, 58, 95));
                c.setPadding(6);
                c.setBorderColor(new Color(226, 232, 240));
                table.addCell(c);
            }
            boolean alt = false;
            for (List<String> row : rows) {
                Color bg = alt ? new Color(248, 250, 252) : Color.WHITE;
                alt = !alt;
                for (String val : row) {
                    PdfPCell c = new PdfPCell(new Phrase(val == null ? "" : val, cellFont));
                    c.setBackgroundColor(bg);
                    c.setPadding(5);
                    c.setBorderColor(new Color(226, 232, 240));
                    table.addCell(c);
                }
            }
            doc.add(table);
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate PDF export", e);
        }
    }

    public byte[] buildDocumentPdf(String institutionName, String heading, List<String[]> keyValues,
                                   List<String> tableHeaders, List<List<String>> tableRows, String footerNote) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 40, 40);
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font instFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(30, 58, 95));
            Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, new Color(15, 118, 110));
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, new Color(71, 85, 105));
            Font valFont = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, new Color(15, 23, 42));
            Font thFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            Font tdFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(30, 41, 59));

            doc.add(new Paragraph(institutionName, instFont));
            Paragraph h = new Paragraph(heading, headFont);
            h.setSpacingAfter(14);
            doc.add(h);

            if (keyValues != null && !keyValues.isEmpty()) {
                PdfPTable kv = new PdfPTable(2);
                kv.setWidthPercentage(100);
                kv.setWidths(new float[]{35f, 65f});
                for (String[] pair : keyValues) {
                    PdfPCell c1 = new PdfPCell(new Phrase(pair[0], labelFont));
                    c1.setBorderColor(new Color(226, 232, 240));
                    c1.setBackgroundColor(new Color(248, 250, 252));
                    c1.setPadding(6);
                    PdfPCell c2 = new PdfPCell(new Phrase(pair[1] == null ? "-" : pair[1], valFont));
                    c2.setBorderColor(new Color(226, 232, 240));
                    c2.setPadding(6);
                    kv.addCell(c1);
                    kv.addCell(c2);
                }
                kv.setSpacingAfter(16);
                doc.add(kv);
            }

            if (tableHeaders != null && !tableHeaders.isEmpty()) {
                PdfPTable table = new PdfPTable(tableHeaders.size());
                table.setWidthPercentage(100);
                for (String th : tableHeaders) {
                    PdfPCell c = new PdfPCell(new Phrase(th, thFont));
                    c.setBackgroundColor(new Color(30, 58, 95));
                    c.setPadding(6);
                    table.addCell(c);
                }
                for (List<String> row : tableRows) {
                    for (String cell : row) {
                        PdfPCell c = new PdfPCell(new Phrase(cell == null ? "" : cell, tdFont));
                        c.setPadding(5);
                        c.setBorderColor(new Color(226, 232, 240));
                        table.addCell(c);
                    }
                }
                table.setSpacingAfter(16);
                doc.add(table);
            }

            if (footerNote != null && !footerNote.isBlank()) {
                doc.add(new Paragraph(footerNote, FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8.5f, new Color(100, 116, 139))));
            }
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate PDF document", e);
        }
    }
}
