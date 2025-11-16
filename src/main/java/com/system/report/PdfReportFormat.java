package com.system.report;

import javafx.collections.ObservableList;
import com.system.model.SaleItem;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import java.io.FileOutputStream;

public class PdfReportFormat implements ReportFormat {

    @Override
    public void save(ObservableList<SaleItem> items, String filePath) throws Exception {
        Document document = new Document();
        PdfWriter.getInstance(document, new FileOutputStream(filePath));
        document.open();

        document.add(new Paragraph("PDF Sales Report"));
        document.add(new Paragraph(" "));

        PdfPTable table = new PdfPTable(5); // 5 columns

        table.addCell("Customer");
        table.addCell("Product");
        table.addCell("Price");
        table.addCell("Quantity");
        table.addCell("Total");

        for (SaleItem item : items) {
            table.addCell(item.getCustomerName());
            table.addCell(item.getProductName());
            table.addCell(String.format("%.2f", item.getPrice()));
            table.addCell(String.valueOf(item.getQuantity()));
            table.addCell(String.format("%.2f", item.getTotal()));
        }

        document.add(table);
        document.close();
    }
}