package com.vega.erp.controller;

import com.vega.erp.model.Invoice;
import com.vega.erp.model.Party;
import com.vega.erp.repository.InvoiceRepository;
import com.vega.erp.service.PartyService;
import com.vega.erp.service.WhatsAppService;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;
import org.springframework.stereotype.Component;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
public class PartiesController {

    @FXML private TextField customerSearchField;

    // Form fields
    @FXML private TextField shopNameField;
    @FXML private TextField ownerNameField;
    @FXML private TextField mobileField;
    @FXML private TextField altMobileField;
    @FXML private TextField gstField;
    @FXML private TextField panField;
    @FXML private TextField areaField;
    @FXML private TextField routeField;
    @FXML private TextField cityField;
    @FXML private TextField pincodeField;
    @FXML private ComboBox<String> categoryCombo;
    @FXML private ComboBox<String> salesmanCombo;
    @FXML private TextField creditLimitField;
    @FXML private TextField creditDaysField;
    @FXML private ComboBox<String> paymentTypeCombo;

    // Analytics Dashboard
    @FXML private Text txtTotalSales;
    @FXML private Text txtTotalOutstanding;
    @FXML private Text txtCreditUsage;
    @FXML private Label lblRiskIndicator;
    @FXML private Text txtRiskStatus;

    // Table view & columns
    @FXML private TableView<Invoice> historyGrid;
    @FXML private TableColumn<Invoice, String> colBillNo;
    @FXML private TableColumn<Invoice, String> colBillDate;
    @FXML private TableColumn<Invoice, BigDecimal> colBillAmt;
    @FXML private TableColumn<Invoice, BigDecimal> colPaidAmt;
    @FXML private TableColumn<Invoice, BigDecimal> colPendingAmt;
    @FXML private TableColumn<Invoice, String> colPaymentStatus;
    @FXML private TableColumn<Invoice, String> colDeliveryStatus;

    private final PartyService partyService;
    private final InvoiceRepository invoiceRepository;
    private final WhatsAppService whatsAppService;

    private Party selectedParty;
    private final ObservableList<Invoice> allInvoicesList = FXCollections.observableArrayList();
    private final ObservableList<Invoice> filteredInvoicesList = FXCollections.observableArrayList();
    private ContextMenu searchAutocompleteMenu;

    public PartiesController(PartyService partyService, InvoiceRepository invoiceRepository, WhatsAppService whatsAppService) {
        this.partyService = partyService;
        this.invoiceRepository = invoiceRepository;
        this.whatsAppService = whatsAppService;
    }

    @FXML
    public void initialize() {
        // Initialize Table Columns
        colBillNo.setCellValueFactory(new PropertyValueFactory<>("invoiceNumber"));
        colBillDate.setCellValueFactory(cellData -> {
            if (cellData.getValue().getInvoiceDate() != null) {
                return new SimpleStringProperty(cellData.getValue().getInvoiceDate().toLocalDate().toString());
            }
            return new SimpleStringProperty("");
        });
        colBillAmt.setCellValueFactory(new PropertyValueFactory<>("grandTotal"));
        colPaidAmt.setCellValueFactory(new PropertyValueFactory<>("paidAmount"));
        colPendingAmt.setCellValueFactory(cellData -> {
            Invoice inv = cellData.getValue();
            BigDecimal pending = inv.getGrandTotal().subtract(inv.getPaidAmount());
            return new SimpleObjectProperty<>(pending);
        });
        colPaymentStatus.setCellValueFactory(new PropertyValueFactory<>("paymentStatus"));
        colDeliveryStatus.setCellValueFactory(new PropertyValueFactory<>("deliveryStatus"));

        historyGrid.setItems(filteredInvoicesList);

        // Initialize combos
        categoryCombo.getItems().addAll("Retailer", "Wholesaler", "Semi-wholesaler");
        salesmanCombo.getItems().addAll("Rajesh Kumar", "Amit Singh", "Sanjay Patil", "Vijay Sharma");
        paymentTypeCombo.getItems().addAll("CASH", "CREDIT", "UPI");

        // Autocomplete setup
        setupSearchAutocomplete();

        // Keyboard Enter navigation setup
        setupEnterNavigation();

        // Drag and Drop mock setup
        setupDragAndDrop();

        // Focus search field on start
        Platform.runLater(() -> customerSearchField.requestFocus());
        customerSearchField.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                registerGlobalShortcuts();
            }
        });

        // Initialize with first party if available
        List<Party> parties = partyService.getAllParties();
        if (!parties.isEmpty()) {
            selectParty(parties.get(0));
        }
    }

    private void registerGlobalShortcuts() {
        if (customerSearchField.getScene() != null) {
            customerSearchField.getScene().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.F1) {
                    handleSaveCustomer();
                    event.consume();
                } else if (event.getCode() == KeyCode.F2) {
                    handleFilterPending();
                    event.consume();
                } else if (event.getCode() == KeyCode.F3) {
                    handleFilterPaid();
                    event.consume();
                } else if (event.getCode() == KeyCode.F4) {
                    handleSendEnglishReminder();
                    event.consume();
                } else if (event.getCode() == KeyCode.F6) {
                    handleNewCustomer();
                    event.consume();
                }
            });
        }
    }

    private void setupSearchAutocomplete() {
        searchAutocompleteMenu = new ContextMenu();
        customerSearchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal.trim().isEmpty()) {
                searchAutocompleteMenu.hide();
                return;
            }

            String q = newVal.toLowerCase();
            List<Party> matches = partyService.getAllParties().stream()
                    .filter(p -> (p.getName() != null && p.getName().toLowerCase().contains(q))
                            || (p.getOwnerName() != null && p.getOwnerName().toLowerCase().contains(q))
                            || (p.getMobileNumber() != null && p.getMobileNumber().contains(q))
                            || (p.getGstin() != null && p.getGstin().toLowerCase().contains(q))
                            || (p.getAreaRoute() != null && p.getAreaRoute().toLowerCase().contains(q))
                            || (p.getId() != null && p.getId().toString().contains(q)))
                    .toList();

            searchAutocompleteMenu.getItems().clear();
            for (Party party : matches) {
                String desc = String.format("%s | Area: %s | Outstanding: ₹%s", 
                        party.getName(), 
                        party.getAreaRoute() != null ? party.getAreaRoute() : "N/A", 
                        party.getOutstandingBalance() != null ? party.getOutstandingBalance() : "0.00");
                MenuItem item = new MenuItem(desc);
                item.setOnAction(e -> selectParty(party));
                searchAutocompleteMenu.getItems().add(item);
            }

            if (!matches.isEmpty() && !searchAutocompleteMenu.isShowing()) {
                searchAutocompleteMenu.show(customerSearchField, javafx.geometry.Side.BOTTOM, 0, 0);
            } else if (matches.isEmpty()) {
                searchAutocompleteMenu.hide();
            }
        });

        customerSearchField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DOWN && searchAutocompleteMenu.isShowing()) {
                searchAutocompleteMenu.requestFocus();
            } else if (e.getCode() == KeyCode.ENTER) {
                if (searchAutocompleteMenu.isShowing() && !searchAutocompleteMenu.getItems().isEmpty()) {
                    searchAutocompleteMenu.getItems().get(0).fire();
                } else {
                    shopNameField.requestFocus();
                }
            }
        });
    }

    private void selectParty(Party party) {
        selectedParty = party;
        if (searchAutocompleteMenu != null) {
            searchAutocompleteMenu.hide();
        }
        shopNameField.setText(party.getName());
        ownerNameField.setText(party.getOwnerName() != null ? party.getOwnerName() : "");
        mobileField.setText(party.getMobileNumber() != null ? party.getMobileNumber() : "");
        altMobileField.setText(party.getAlternateNumber() != null ? party.getAlternateNumber() : "");
        gstField.setText(party.getGstin() != null ? party.getGstin() : "");
        panField.setText(party.getPanNumber() != null ? party.getPanNumber() : "");
        areaField.setText(party.getAreaRoute() != null ? party.getAreaRoute() : "");
        routeField.setText(party.getDeliveryRoute() != null ? party.getDeliveryRoute() : "");
        cityField.setText(party.getCity() != null ? party.getCity() : "");
        pincodeField.setText(party.getPincode() != null ? party.getPincode() : "");
        categoryCombo.setValue(party.getCustomerCategory() != null ? party.getCustomerCategory() : "Retailer");
        salesmanCombo.setValue(party.getSalesmanAssigned() != null ? party.getSalesmanAssigned() : "Rajesh Kumar");
        creditLimitField.setText(party.getCreditLimit() != null ? party.getCreditLimit().toString() : "50000");
        creditDaysField.setText(party.getCreditDays() != null ? party.getCreditDays().toString() : "30");
        paymentTypeCombo.setValue(party.getPaymentType() != null ? party.getPaymentType() : "CREDIT");

        // Load transaction ledger & calculate stats
        loadPartyTransactions(party);
        calculateStats(party);
    }

    private void loadPartyTransactions(Party party) {
        List<Invoice> invoices = invoiceRepository.findByParty(party);
        allInvoicesList.setAll(invoices);
        filteredInvoicesList.setAll(invoices);
    }

    private void calculateStats(Party party) {
        BigDecimal totalSales = allInvoicesList.stream()
                .map(Invoice::getGrandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalOutstanding = party.getOutstandingBalance() != null ? party.getOutstandingBalance() : BigDecimal.ZERO;
        BigDecimal creditLimit = party.getCreditLimit() != null && party.getCreditLimit().compareTo(BigDecimal.ZERO) > 0 
                ? party.getCreditLimit() : new BigDecimal("50000");

        txtTotalSales.setText(String.format("₹ %.2f", totalSales));
        txtTotalOutstanding.setText(String.format("₹ %.2f", totalOutstanding));

        BigDecimal usagePercent = BigDecimal.ZERO;
        if (creditLimit.compareTo(BigDecimal.ZERO) > 0) {
            usagePercent = totalOutstanding.multiply(new BigDecimal("100")).divide(creditLimit, 2, RoundingMode.HALF_UP);
        }
        txtCreditUsage.setText(usagePercent + "%");

        // Risk indicators
        if (usagePercent.compareTo(new BigDecimal("100")) > 0) {
            lblRiskIndicator.setStyle("-fx-background-color: #ef4444; -fx-background-radius: 5; -fx-pref-width: 10; -fx-pref-height: 10;");
            txtRiskStatus.setText("LIMIT CROSSED / BLOCKED");
            txtRiskStatus.setFill(Paint.valueOf("#ef4444"));
        } else if (usagePercent.compareTo(new BigDecimal("80")) >= 0) {
            lblRiskIndicator.setStyle("-fx-background-color: #f59e0b; -fx-background-radius: 5; -fx-pref-width: 10; -fx-pref-height: 10;");
            txtRiskStatus.setText("HIGH RISK WARNING");
            txtRiskStatus.setFill(Paint.valueOf("#f59e0b"));
        } else {
            lblRiskIndicator.setStyle("-fx-background-color: #10b981; -fx-background-radius: 5; -fx-pref-width: 10; -fx-pref-height: 10;");
            txtRiskStatus.setText("EXCELLENT HEALTH");
            txtRiskStatus.setFill(Paint.valueOf("#10b981"));
        }
    }

    private void setupEnterNavigation() {
        setEnterNext(shopNameField, ownerNameField);
        setEnterNext(ownerNameField, mobileField);
        setEnterNext(mobileField, altMobileField);
        setEnterNext(altMobileField, gstField);
        setEnterNext(gstField, panField);
        setEnterNext(panField, areaField);
        setEnterNext(areaField, routeField);
        setEnterNext(routeField, cityField);
        setEnterNext(cityField, pincodeField);
        
        pincodeField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                categoryCombo.requestFocus();
            }
        });

        categoryCombo.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                salesmanCombo.requestFocus();
            }
        });

        salesmanCombo.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                creditLimitField.requestFocus();
            }
        });

        creditLimitField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                creditDaysField.requestFocus();
            }
        });

        creditDaysField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                paymentTypeCombo.requestFocus();
            }
        });

        paymentTypeCombo.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                handleSaveCustomer();
            }
        });

        // Trigger dynamic salesman/route assignment on city typing
        cityField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.trim().isEmpty()) {
                String cityUpper = newVal.toUpperCase().trim();
                if (cityUpper.contains("WADA")) {
                    routeField.setText("Wada Route");
                    salesmanCombo.setValue("Rajesh Kumar");
                } else if (cityUpper.contains("BHIWANDI")) {
                    routeField.setText("Bhiwandi Route");
                    salesmanCombo.setValue("Sanjay Patil");
                } else if (cityUpper.contains("VASAI")) {
                    routeField.setText("Vasai Route");
                    salesmanCombo.setValue("Amit Singh");
                } else if (cityUpper.contains("PALGHAR")) {
                    routeField.setText("Palghar Route");
                    salesmanCombo.setValue("Vijay Sharma");
                }
            }
        });

        // Smart alerts on duplicate mobile / GST
        mobileField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal) { // Focus lost
                String mob = mobileField.getText().trim();
                if (!mob.isEmpty()) {
                    boolean duplicate = partyService.getAllParties().stream()
                            .anyMatch(p -> (selectedParty == null || !p.getId().equals(selectedParty.getId()))
                                    && mob.equals(p.getMobileNumber()));
                    if (duplicate) {
                        showWarning("Duplicate Mobile Warning", "Another retailer is already registered with mobile: " + mob);
                    }
                }
            }
        });

        gstField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal) {
                String gst = gstField.getText().trim();
                if (!gst.isEmpty()) {
                    // Quick validation
                    if (!gst.matches("\\d{2}[A-Z]{5}\\d{4}[A-Z]{1}[A-Z\\d]{1}[Z]{1}[A-Z\\d]{1}")) {
                        showWarning("GST Validation", "The GSTIN format seems incorrect. Should be 15-digit standard (e.g., 27ABCDE1234F1Z5)");
                    }
                    boolean duplicate = partyService.getAllParties().stream()
                            .anyMatch(p -> (selectedParty == null || !p.getId().equals(selectedParty.getId()))
                                    && gst.equalsIgnoreCase(p.getGstin()));
                    if (duplicate) {
                        showWarning("Duplicate GST Warning", "Another retailer is already registered with GSTIN: " + gst);
                    }
                }
            }
        });
    }

    private void setEnterNext(TextField current, TextField next) {
        current.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                next.requestFocus();
            }
        });
    }

    private void setupDragAndDrop() {
        historyGrid.setOnDragOver(event -> {
            if (event.getGestureSource() != historyGrid && event.getDragboard().hasFiles()) {
                event.acceptTransferModes(TransferMode.COPY_OR_MOVE);
            }
            event.consume();
        });

        historyGrid.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            if (db.hasFiles() && selectedParty != null) {
                File file = db.getFiles().get(0);
                selectedParty.setDocumentPath(file.getAbsolutePath());
                partyService.saveParty(selectedParty);
                showInfo("Document Uploaded", "KYC Document registered for customer: " + file.getName());
                success = true;
            }
            event.setDropCompleted(success);
            event.consume();
        });
    }

    @FXML
    public void handleNewCustomer() {
        selectedParty = null;
        shopNameField.clear();
        ownerNameField.clear();
        mobileField.clear();
        altMobileField.clear();
        gstField.clear();
        panField.clear();
        areaField.clear();
        routeField.clear();
        cityField.clear();
        pincodeField.clear();
        categoryCombo.setValue("Retailer");
        salesmanCombo.setValue("Rajesh Kumar");
        creditLimitField.setText("50000");
        creditDaysField.setText("30");
        paymentTypeCombo.setValue("CREDIT");

        txtTotalSales.setText("₹ 0.00");
        txtTotalOutstanding.setText("₹ 0.00");
        txtCreditUsage.setText("0%");
        lblRiskIndicator.setStyle("-fx-background-color: #10b981; -fx-background-radius: 5; -fx-pref-width: 10; -fx-pref-height: 10;");
        txtRiskStatus.setText("NEW ACCOUNT");
        txtRiskStatus.setFill(Paint.valueOf("#10b981"));

        allInvoicesList.clear();
        filteredInvoicesList.clear();

        shopNameField.requestFocus();
    }

    @FXML
    public void handleSaveCustomer() {
        String name = shopNameField.getText().trim();
        if (name.isEmpty()) {
            showError("Input Error", "Shop Name is a mandatory field.");
            shopNameField.requestFocus();
            return;
        }

        String mobile = mobileField.getText().trim();
        if (mobile.isEmpty()) {
            showError("Input Error", "Mobile Number is a mandatory field.");
            mobileField.requestFocus();
            return;
        }

        Party party = selectedParty;
        if (party == null) {
            party = new Party();
            party.setPartyType("CUSTOMER");
            party.setOutstandingBalance(BigDecimal.ZERO);
        }

        party.setName(name);
        party.setOwnerName(ownerNameField.getText().trim());
        party.setMobileNumber(mobile);
        party.setAlternateNumber(altMobileField.getText().trim());
        party.setGstin(gstField.getText().trim().toUpperCase());
        party.setPanNumber(panField.getText().trim().toUpperCase());
        party.setAreaRoute(areaField.getText().trim());
        party.setDeliveryRoute(routeField.getText().trim());
        party.setCity(cityField.getText().trim());
        party.setPincode(pincodeField.getText().trim());
        party.setCustomerCategory(categoryCombo.getValue());
        party.setSalesmanAssigned(salesmanCombo.getValue());
        
        try {
            party.setCreditLimit(new BigDecimal(creditLimitField.getText().trim()));
        } catch (Exception e) {
            party.setCreditLimit(new BigDecimal("50000"));
        }

        try {
            party.setCreditDays(Integer.parseInt(creditDaysField.getText().trim()));
        } catch (Exception e) {
            party.setCreditDays(30);
        }

        party.setPaymentType(paymentTypeCombo.getValue());

        selectedParty = partyService.saveParty(party);
        showInfo("Success", "Customer Master saved successfully: " + party.getName());
        selectParty(selectedParty);
    }

    @FXML
    public void handleFilterAll() {
        filteredInvoicesList.setAll(allInvoicesList);
    }

    @FXML
    public void handleFilterPending() {
        filteredInvoicesList.setAll(allInvoicesList.stream()
                .filter(inv -> !"PAID".equalsIgnoreCase(inv.getPaymentStatus()))
                .toList());
    }

    @FXML
    public void handleFilterPaid() {
        filteredInvoicesList.setAll(allInvoicesList.stream()
                .filter(inv -> "PAID".equalsIgnoreCase(inv.getPaymentStatus()))
                .toList());
    }

    @FXML
    public void handleSendHindiReminder() {
        if (selectedParty == null) {
            showError("WhatsApp Alert", "Please select or load a customer first.");
            return;
        }
        whatsAppService.sendOutstandingReminder(selectedParty, "HINDI");
    }

    @FXML
    public void handleSendMarathiReminder() {
        if (selectedParty == null) {
            showError("WhatsApp Alert", "Please select or load a customer first.");
            return;
        }
        whatsAppService.sendOutstandingReminder(selectedParty, "MARATHI");
    }

    @FXML
    public void handleSendEnglishReminder() {
        if (selectedParty == null) {
            showError("WhatsApp Alert", "Please select or load a customer first.");
            return;
        }
        whatsAppService.sendOutstandingReminder(selectedParty, "ENGLISH");
    }

    private void showWarning(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showInfo(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showError(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
