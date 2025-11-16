package com.system.report;

import javafx.collections.ObservableList;
import com.system.model.SaleItem;

public interface ReportFormat {
    void save(ObservableList<SaleItem> items, String filePath) throws Exception;
}