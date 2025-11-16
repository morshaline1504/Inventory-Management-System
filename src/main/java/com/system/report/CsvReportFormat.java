package com.system.report;

import javafx.collections.ObservableList;
import com.system.model.SaleItem;
import java.io.FileWriter;

public class CsvReportFormat implements ReportFormat {

    @Override
    public void save(ObservableList<SaleItem> items, String filePath) throws Exception {
        try (FileWriter writer = new FileWriter(filePath)) {
            writer.write("Customer,Product,Price,Quantity,Total\n");
            for (SaleItem item : items) {
                writer.write(String.format("%s,%s,%.2f,%d,%.2f\n",
                        item.getCustomer(),
                        item.getProduct(),
                        item.getPrice(),
                        item.getQuantity(),
                        item.getTotal()));
            }
        }
    }
}