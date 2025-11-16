package com.system.controller;

import com.system.util.Navigator;
import com.system.Session;
import javafx.fxml.FXML;
import javafx.scene.control.Button;

import java.io.IOException;

public class EmployeeDashboardController {

    @FXML private Button productButton;
    @FXML private Button customerButton;
    @FXML private Button orderButton;
    @FXML private Button logoutButton;

    @FXML
    public void initialize() {

    }

    @FXML
    private void openProductView() throws IOException {
        Navigator.push("/com/system/product.fxml");
    }

    @FXML
    private void openCustomerView() throws IOException {
        Navigator.push("/com/system/customer.fxml");
    }

    @FXML
    private void openOrderView() throws IOException {
        Navigator.push("/com/system/order.fxml");
    }

    @FXML
    private void handleLogout() throws IOException {

        Session.clear();
        Navigator.push("/com/system/login.fxml");
    }
}