module com.system {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires java.desktop;
    requires org.apache.poi.poi;
    requires org.apache.poi.ooxml;
    requires org.apache.pdfbox;
    requires itextpdf;
    // opens com.system.controller to javafx.fxml, javafx.base;
    opens com.system.model to javafx.base;
    exports com.system.controller;
    exports com.system;
    opens com.system.controller to javafx.fxml;
    opens com.system to javafx.fxml;
}