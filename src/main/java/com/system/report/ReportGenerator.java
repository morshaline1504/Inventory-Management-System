package com.system.report;

import javafx.collections.ObservableList;
import com.system.model.SaleItem;

public abstract class ReportGenerator {
    protected ReportFormat format;

    public ReportGenerator(ReportFormat format) {
        this.format = format;
    }

    public abstract void generate(ObservableList<SaleItem> items, String filePath) throws Exception;
}