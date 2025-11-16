package com.system.report;

import javafx.collections.ObservableList;
import com.system.model.SaleItem;

public class SalesReportGenerator extends ReportGenerator {

    public SalesReportGenerator(ReportFormat format) {
        super(format);
    }

    @Override
    public void generate(ObservableList<SaleItem> items, String filePath) throws Exception {
        format.save(items, filePath);
    }
}