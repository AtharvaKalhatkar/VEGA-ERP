package com.vega.erp.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.application.Platform;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class MainController {

    @FXML private StackPane contentArea;
    @FXML private VBox sidebarNav;
    @FXML private Button btnDashboard;
    private final ApplicationContext applicationContext;

    public MainController(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    @FXML
    public void initialize() {
        showDashboard(null);
        
        contentArea.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.addEventHandler(KeyEvent.KEY_PRESSED, event -> {
                    if (event.isControlDown()) {
                        switch (event.getCode()) {
                            case DIGIT1: showDashboard(null); event.consume(); break;
                            case DIGIT2: showSalesOrder(null); event.consume(); break;
                            case DIGIT3: showInventory(null); event.consume(); break;
                            case DIGIT4: showParties(null); event.consume(); break;
                            case DIGIT5: showInvoices(null); event.consume(); break;
                            case DIGIT6: showAccounting(null); event.consume(); break;
                            case DIGIT7: showReports(null); event.consume(); break;
                            case S: showSalesOrder(null); event.consume(); break;
                            case C: showParties(null); event.consume(); break;
                            case P: showProductMaster(null); event.consume(); break;
                        }
                    } else if (event.getCode() == KeyCode.F5) {
                        showSalesOrder(null);
                        event.consume();
                    } else if (event.getCode() == KeyCode.F6) {
                        showPurchaseEntry(null);
                        event.consume();
                    } else if (event.getCode() == KeyCode.F7) {
                        showOutstanding(null);
                        event.consume();
                    } else if (event.getCode() == KeyCode.F8) {
                        showInventory(null);
                        event.consume();
                    } else if (event.getCode() == KeyCode.F9) {
                        showSalesOrder(null);
                        event.consume();
                    } else if (event.getCode() == KeyCode.F10) {
                        showSalesReturn(null);
                        event.consume();
                    } else if (event.getCode() == KeyCode.F11) {
                        showDispatch(null);
                        event.consume();
                    }
                });
            }
        });
    }

    @FXML
    public void showDashboard(ActionEvent event) {
        setActiveButton(event, btnDashboard);
        loadFxmlIntoCenter("/fxml/Dashboard.fxml");
    }

    @FXML
    public void showBilling(ActionEvent event) {
        showSalesOrder(event);
    }

    @FXML
    public void showPurchaseEntry(ActionEvent event) {
        setActiveButton(event, null);
        loadFxmlIntoCenter("/fxml/PurchaseEntry.fxml");
    }

    @FXML
    public void showOutstanding(ActionEvent event) {
        setActiveButton(event, null);
        loadFxmlIntoCenter("/fxml/Outstanding.fxml");
    }

    @FXML
    public void showInventory(ActionEvent event) {
        setActiveButton(event, null);
        loadFxmlIntoCenter("/fxml/Inventory.fxml");
    }

    @FXML
    public void showProductMaster(ActionEvent event) {
        setActiveButton(event, null);
        loadFxmlIntoCenter("/fxml/ProductMaster.fxml");
    }

    @FXML
    public void showSalesOrder(ActionEvent event) {
        setActiveButton(event, null);
        loadFxmlIntoCenter("/fxml/SalesOrder.fxml");
    }

    @FXML
    public void showSalesReturn(ActionEvent event) {
        setActiveButton(event, null);
        loadFxmlIntoCenter("/fxml/SalesReturn.fxml");
    }

    @FXML
    public void showParties(ActionEvent event) {
        setActiveButton(event, null);
        loadFxmlIntoCenter("/fxml/Parties.fxml");
    }

    @FXML
    public void showDispatch(ActionEvent event) {
        setActiveButton(event, null);
        loadFxmlIntoCenter("/fxml/Dispatch.fxml");
    }

    @FXML
    public void showInvoices(ActionEvent event) {
        setActiveButton(event, null);
        loadFxmlIntoCenter("/fxml/Invoices.fxml");
    }

    @FXML
    public void showAccounting(ActionEvent event) {
        setActiveButton(event, null);
        setContent("Accounting & Finance", "Ledgers, P&L, Balance Sheet, and Bank Reconciliation.");
    }

    @FXML
    public void showReports(ActionEvent event) {
        setActiveButton(event, null);
        setContent("Reports & Analytics", "View over 100+ business reports.");
    }

    @FXML
    public void showAiChat(ActionEvent event) {
        setActiveButton(event, null);
        loadFxmlIntoCenter("/fxml/AiChat.fxml");
    }

    @FXML
    public void handleLogout(ActionEvent event) {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/fxml/Login.fxml"));
            fxmlLoader.setControllerFactory(applicationContext::getBean);
            Parent root = fxmlLoader.load();

            Stage stage = (Stage) contentArea.getScene().getWindow();
            stage.getScene().setRoot(root);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void setContent(String title, String description) {
        // Fallback placeholder logic
        VBox vbox = new VBox(20);
        vbox.setStyle("-fx-alignment: center;");
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("title-1");
        Label descLabel = new Label(description);
        descLabel.getStyleClass().add("subtitle");
        
        vbox.getChildren().addAll(titleLabel, descLabel);
        contentArea.getChildren().clear();
        contentArea.getChildren().add(vbox);
    }

    private void setActiveButton(ActionEvent event, Button defaultButton) {
        Button clickedButton = defaultButton;
        if (event != null && event.getSource() instanceof Button) {
            clickedButton = (Button) event.getSource();
        }
        if (clickedButton != null && sidebarNav != null) {
            sidebarNav.getChildren().forEach(node -> {
                if (node instanceof Button) {
                    node.getStyleClass().remove("selected");
                }
            });
            clickedButton.getStyleClass().add("selected");
        }
    }

    private void loadFxmlIntoCenter(String fxmlPath) {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource(fxmlPath));
            fxmlLoader.setControllerFactory(applicationContext::getBean);
            Parent root = fxmlLoader.load();
            contentArea.getChildren().clear();
            contentArea.getChildren().add(root);
        } catch (IOException e) {
            e.printStackTrace();
            setContent("Error Loading Module", "Could not load " + fxmlPath);
        }
    }
}
