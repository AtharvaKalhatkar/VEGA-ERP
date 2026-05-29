package com.vega.erp.controller;

import com.vega.erp.model.DispatchTrip;
import com.vega.erp.model.Invoice;
import com.vega.erp.model.InvoiceLineItem;
import com.vega.erp.model.Party;
import com.vega.erp.repository.DispatchTripRepository;
import com.vega.erp.repository.InvoiceRepository;
import javafx.application.Platform;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.text.Text;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Component
public class DispatchController {

    @FXML private DatePicker dispatchDatePicker;
    @FXML private ComboBox<String> routeCombo;
    @FXML private ComboBox<String> vehicleCombo;
    @FXML private ComboBox<String> driverCombo;

    // Invoices grid
    @FXML private TableView<Invoice> invoiceGrid;
    @FXML private TableColumn<Invoice, Integer> colSeq;
    @FXML private TableColumn<Invoice, String> colInvNo;
    @FXML private TableColumn<Invoice, String> colShopName;
    @FXML private TableColumn<Invoice, String> colArea;
    @FXML private TableColumn<Invoice, Integer> colBoxes;
    @FXML private TableColumn<Invoice, BigDecimal> colAmount;
    @FXML private TableColumn<Invoice, String> colPaymentType;
    @FXML private TableColumn<Invoice, BigDecimal> colOutstanding;
    @FXML private TableColumn<Invoice, String> colPriority;
    @FXML private TableColumn<Invoice, String> colStatus;

    // Live capacity KPIs
    @FXML private Text txtTripBills;
    @FXML private Text txtTripBoxes;
    @FXML private Text txtTripValue;
    @FXML private Label lblCapacityPct;
    @FXML private ProgressBar barCapacity;

    // Barcode & picking grid
    @FXML private TextField txtBarcodeScanner;
    @FXML private TableView<PickingItem> pickingGrid;
    @FXML private TableColumn<PickingItem, String> colProductName;
    @FXML private TableColumn<PickingItem, String> colBatchNo;
    @FXML private TableColumn<PickingItem, Integer> colQtyToLoad;
    @FXML private TableColumn<PickingItem, Integer> colQtyLoaded;
    @FXML private TableColumn<PickingItem, String> colLoadingStatus;

    @FXML private Button btnStartTrip;

    private final InvoiceRepository invoiceRepository;
    private final DispatchTripRepository dispatchTripRepository;

    private final ObservableList<Invoice> routeInvoicesList = FXCollections.observableArrayList();
    private final ObservableList<PickingItem> pickingItemsList = FXCollections.observableArrayList();

    public DispatchController(InvoiceRepository invoiceRepository, DispatchTripRepository dispatchTripRepository) {
        this.invoiceRepository = invoiceRepository;
        this.dispatchTripRepository = dispatchTripRepository;
    }

    @FXML
    public void initialize() {
        // Initialize Table Columns for Invoices
        colSeq.setCellValueFactory(cellData -> {
            Invoice inv = cellData.getValue();
            if (inv.getDeliverySequence() == null) {
                inv.setDeliverySequence(1);
            }
            return new SimpleIntegerProperty(inv.getDeliverySequence()).asObject();
        });
        colInvNo.setCellValueFactory(new PropertyValueFactory<>("invoiceNumber"));
        colShopName.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getParty().getName()));
        colArea.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getParty().getAreaRoute()));
        colBoxes.setCellValueFactory(new PropertyValueFactory<>("totalBoxes"));
        colAmount.setCellValueFactory(new PropertyValueFactory<>("grandTotal"));
        colPaymentType.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getParty().getPaymentType()));
        colOutstanding.setCellValueFactory(cellData -> new SimpleObjectProperty<>(cellData.getValue().getParty().getOutstandingBalance()));
        
        colPriority.setCellValueFactory(cellData -> {
            BigDecimal amt = cellData.getValue().getGrandTotal();
            if (amt.compareTo(new BigDecimal("15000")) > 0) {
                return new SimpleStringProperty("🔴 HIGH");
            } else if (amt.compareTo(new BigDecimal("5000")) > 0) {
                return new SimpleStringProperty("🟡 MEDIUM");
            } else {
                return new SimpleStringProperty("🟢 LOW");
            }
        });
        colStatus.setCellValueFactory(new PropertyValueFactory<>("deliveryStatus"));

        invoiceGrid.setItems(routeInvoicesList);

        // Initialize Table Columns for Picking Grid
        colProductName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colBatchNo.setCellValueFactory(new PropertyValueFactory<>("batchNo"));
        colQtyToLoad.setCellValueFactory(new PropertyValueFactory<>("targetQty"));
        colQtyLoaded.setCellValueFactory(new PropertyValueFactory<>("loadedQty"));
        colLoadingStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        pickingGrid.setItems(pickingItemsList);

        // Populate comboboxes
        dispatchDatePicker.setValue(LocalDate.now());
        routeCombo.getItems().addAll("Bhiwandi Route", "Wada Route", "Vasai Route", "Palghar Route");
        vehicleCombo.getItems().addAll("MH04AB1234 (Pickup Van)", "MH04CD5678 (Tempo 2)", "MH04EF9012 (Three Wheeler)");
        driverCombo.getItems().addAll("Suresh Patil", "Ramesh Kumar", "Vinod Kadam", "Sanjay Singh");

        // Set default combo values
        routeCombo.setValue("Bhiwandi Route");
        vehicleCombo.setValue("MH04AB1234 (Pickup Van)");
        driverCombo.setValue("Suresh Patil");

        // Listeners for load trip
        routeCombo.valueProperty().addListener((obs, oldVal, newVal) -> loadRouteTripData());
        dispatchDatePicker.valueProperty().addListener((obs, oldVal, newVal) -> loadRouteTripData());

        // Add scan logic on Enter key
        txtBarcodeScanner.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                handleBarcodeScan();
            }
        });

        // Double-click picking grid to mock barcode scan load
        pickingGrid.setRowFactory(tv -> {
            TableRow<PickingItem> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && (!row.isEmpty())) {
                    PickingItem item = row.getItem();
                    item.setLoadedQty(item.getTargetQty());
                    item.setStatus("LOADED");
                    pickingGrid.refresh();
                    calculateKPIs();
                }
            });
            return row;
        });

        loadRouteTripData();

        Platform.runLater(() -> dispatchDatePicker.requestFocus());
        dispatchDatePicker.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                registerGlobalShortcuts();
            }
        });
    }

    private void registerGlobalShortcuts() {
        if (dispatchDatePicker.getScene() != null) {
            dispatchDatePicker.getScene().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.F1) {
                    handleSaveDispatch();
                    event.consume();
                } else if (event.getCode() == KeyCode.F2) {
                    handleStartTrip();
                    event.consume();
                } else if (event.getCode() == KeyCode.F3) {
                    handlePrintChallan();
                    event.consume();
                }
            });
        }
    }

    private void loadRouteTripData() {
        String route = routeCombo.getValue();
        if (route == null) return;

        LocalDate date = dispatchDatePicker.getValue();
        if (date == null) date = LocalDate.now();

        // Fetch all invoices matching the route
        List<Invoice> invoices = invoiceRepository.findAllWithLineItems().stream()
                .filter(inv -> {
                    Party party = inv.getParty();
                    if (party == null) return false;
                    String partyRoute = party.getDeliveryRoute();
                    if (partyRoute == null) partyRoute = party.getAreaRoute();
                    
                    return partyRoute != null && partyRoute.equalsIgnoreCase(route);
                })
                .sorted(Comparator.comparing(inv -> inv.getDeliverySequence() != null ? inv.getDeliverySequence() : 999))
                .toList();

        routeInvoicesList.setAll(invoices);
        
        // Re-assign sequential sequences if they are null
        for (int i = 0; i < routeInvoicesList.size(); i++) {
            Invoice inv = routeInvoicesList.get(i);
            if (inv.getDeliverySequence() == null || inv.getDeliverySequence() == 0) {
                inv.setDeliverySequence(i + 1);
            }
        }
        invoiceGrid.refresh();

        // Build Picking Items
        buildPickingItems(invoices);

        // Compute KPIs
        calculateKPIs();
    }

    private void buildPickingItems(List<Invoice> invoices) {
        Map<String, PickingItem> mapping = new HashMap<>();
        for (Invoice invoice : invoices) {
            for (InvoiceLineItem line : invoice.getLineItems()) {
                String key = line.getItem().getName() + "||" + line.getItem().getBatchNo();
                int qty = line.getQuantity() != null ? line.getQuantity() : 1;
                
                if (mapping.containsKey(key)) {
                    PickingItem item = mapping.get(key);
                    item.setTargetQty(item.getTargetQty() + qty);
                } else {
                    PickingItem item = new PickingItem(
                            line.getItem().getName(),
                            line.getItem().getBatchNo(),
                            qty,
                            0,
                            "PENDING"
                    );
                    mapping.put(key, item);
                }
            }
        }
        pickingItemsList.setAll(mapping.values());
    }

    private void calculateKPIs() {
        int invoicesCount = routeInvoicesList.size();
        int totalBoxes = routeInvoicesList.stream()
                .mapToInt(inv -> inv.getTotalBoxes() != null ? inv.getTotalBoxes() : 1)
                .sum();
        
        BigDecimal grossVal = routeInvoicesList.stream()
                .map(Invoice::getGrandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        txtTripBills.setText(invoicesCount + " Bills");
        txtTripBoxes.setText(totalBoxes + " / 80 Boxes");
        txtTripValue.setText(String.format("₹ %.2f", grossVal));

        // Capacity used progress
        double capacityPct = Math.min((double) totalBoxes / 80.0, 1.0);
        barCapacity.setProgress(capacityPct);
        lblCapacityPct.setText(String.format("%.0f%%", capacityPct * 100));

        // If trip is already active
        boolean allOut = !routeInvoicesList.isEmpty() && routeInvoicesList.stream().allMatch(inv -> "OUT_FOR_DELIVERY".equalsIgnoreCase(inv.getDeliveryStatus()));
        if (allOut) {
            btnStartTrip.setText("🔒 TRIP IN TRANSIT (Out for Delivery)");
            btnStartTrip.setDisable(true);
            btnStartTrip.setStyle("-fx-background-color: #f59e0b; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10;");
        } else {
            btnStartTrip.setText("🔒 START DELIVERY TRIP (F2)");
            btnStartTrip.setDisable(false);
            btnStartTrip.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10;");
        }
    }

    @FXML
    public void handleMoveUp() {
        int selectedIndex = invoiceGrid.getSelectionModel().getSelectedIndex();
        if (selectedIndex > 0) {
            Invoice inv1 = routeInvoicesList.get(selectedIndex);
            Invoice inv2 = routeInvoicesList.get(selectedIndex - 1);

            int seq1 = inv1.getDeliverySequence();
            int seq2 = inv2.getDeliverySequence();

            inv1.setDeliverySequence(seq2);
            inv2.setDeliverySequence(seq1);

            Collections.swap(routeInvoicesList, selectedIndex, selectedIndex - 1);
            invoiceGrid.getSelectionModel().select(selectedIndex - 1);
            invoiceGrid.refresh();
        }
    }

    @FXML
    public void handleMoveDown() {
        int selectedIndex = invoiceGrid.getSelectionModel().getSelectedIndex();
        if (selectedIndex >= 0 && selectedIndex < routeInvoicesList.size() - 1) {
            Invoice inv1 = routeInvoicesList.get(selectedIndex);
            Invoice inv2 = routeInvoicesList.get(selectedIndex + 1);

            int seq1 = inv1.getDeliverySequence();
            int seq2 = inv2.getDeliverySequence();

            inv1.setDeliverySequence(seq2);
            inv2.setDeliverySequence(seq1);

            Collections.swap(routeInvoicesList, selectedIndex, selectedIndex + 1);
            invoiceGrid.getSelectionModel().select(selectedIndex + 1);
            invoiceGrid.refresh();
        }
    }

    @FXML
    public void handleBarcodeScan() {
        String bar = txtBarcodeScanner.getText().trim();
        if (bar.isEmpty()) return;

        boolean matched = false;
        for (PickingItem item : pickingItemsList) {
            // Fuzzy match productName or batch or simulate barcode number check
            if (item.getProductName().toLowerCase().contains(bar.toLowerCase()) || bar.equals(item.getBatchNo())) {
                item.setLoadedQty(item.getTargetQty());
                item.setStatus("LOADED");
                matched = true;
            }
        }

        if (matched) {
            pickingGrid.refresh();
            txtBarcodeScanner.clear();
            calculateKPIs();
        } else {
            showWarning("Barcode Mismatch", "Scanned item '" + bar + "' does not match any scheduled product in the picking list.");
        }
    }

    @FXML
    public void handleSaveDispatch() {
        for (Invoice inv : routeInvoicesList) {
            invoiceRepository.save(inv);
        }
        showInfo("Success", "Dispatch sequences and loading draft saved successfully.");
    }

    @FXML
    public void handleStartTrip() {
        String driver = driverCombo.getValue();
        String vehicle = vehicleCombo.getValue();
        String route = routeCombo.getValue();

        if (driver == null || vehicle == null || route == null) {
            showError("Dispatch Error", "Please assign Route, Vehicle, and Driver before starting the trip.");
            return;
        }

        if (routeInvoicesList.isEmpty()) {
            showError("Dispatch Error", "There are no pending invoices to deliver for the selected route.");
            return;
        }

        // Check if picking loading is incomplete
        boolean loadingIncomplete = pickingItemsList.stream().anyMatch(item -> !"LOADED".equalsIgnoreCase(item.getStatus()));
        if (loadingIncomplete) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Loading Reconciliation");
            alert.setHeaderText("Reconciliation Loading Incomplete");
            alert.setContentText("Some products are not fully loaded in the vehicle. Do you want to dispatch anyway?");
            Optional<ButtonType> result = alert.showAndWait();
            if (result.isEmpty() || result.get() != ButtonType.OK) {
                return;
            }
        }

        // Save Dispatch Trip Entity
        DispatchTrip trip = new DispatchTrip();
        trip.setTripDate(dispatchDatePicker.getValue() != null ? dispatchDatePicker.getValue() : LocalDate.now());
        trip.setRouteName(route);
        trip.setVehicleNumber(vehicle);
        trip.setDriverName(driver);
        trip.setStatus("OUT_FOR_DELIVERY");
        trip.setTotalInvoices(routeInvoicesList.size());
        
        BigDecimal grossVal = routeInvoicesList.stream()
                .map(Invoice::getGrandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        trip.setTotalAmount(grossVal);
        dispatchTripRepository.save(trip);

        // Update Invoices to OUT_FOR_DELIVERY
        for (Invoice inv : routeInvoicesList) {
            inv.setDeliveryStatus("OUT_FOR_DELIVERY");
            inv.setDriverName(driver);
            inv.setVehicleNumber(vehicle);
            invoiceRepository.save(inv);
        }

        showInfo("Delivery Trip Dispatched", String.format("Trip successfully initiated!\n\nRoute: %s\nVehicle: %s\nDriver: %s\nTotal Bills: %d\nGross Value: ₹%.2f\n\nOut for Delivery state updated in ERP.",
                route, vehicle, driver, trip.getTotalInvoices(), trip.getTotalAmount()));

        loadRouteTripData();
    }

    @FXML
    public void handlePrintChallan() {
        if (routeInvoicesList.isEmpty()) {
            showError("Print Error", "No invoices listed for printing challan.");
            return;
        }

        String route = routeCombo.getValue();
        String vehicle = vehicleCombo.getValue();
        String driver = driverCombo.getValue();

        StringBuilder text = new StringBuilder();
        text.append("=========================================================================\n");
        text.append("                    VEGA ERP - TRIP LOADING SHEET & CHALLAN              \n");
        text.append("=========================================================================\n");
        text.append(String.format("Date: %s    Route: %-15s    Vehicle: %-15s    Driver: %s\n",
                dispatchDatePicker.getValue(), route, vehicle, driver));
        text.append("-------------------------------------------------------------------------\n");
        text.append("Seq  Invoice No      Shop Name                Area             Amount (₹)\n");
        text.append("-------------------------------------------------------------------------\n");
        
        for (Invoice inv : routeInvoicesList) {
            text.append(String.format("%-3d  %-14s  %-23s  %-15s  %10.2f\n",
                    inv.getDeliverySequence(),
                    inv.getInvoiceNumber(),
                    inv.getParty().getName(),
                    inv.getParty().getAreaRoute(),
                    inv.getGrandTotal()));
        }
        text.append("-------------------------------------------------------------------------\n");
        text.append(String.format("Total Invoices: %d                               Gross Amt: ₹%.2f\n",
                routeInvoicesList.size(),
                routeInvoicesList.stream().map(Invoice::getGrandTotal).reduce(BigDecimal.ZERO, BigDecimal::add)));
        text.append("=========================================================================\n");

        TextArea textArea = new TextArea(text.toString());
        textArea.setEditable(false);
        textArea.setFont(javafx.scene.text.Font.font("Courier New", 12));
        textArea.setPrefSize(600, 400);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Delivery Challan Print Preview");
        alert.setHeaderText("Trip Loading Challan Generated successfully.");
        alert.getDialogPane().setContent(textArea);
        alert.showAndWait();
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

    // Inner class for TableView representation
    public static class PickingItem {
        private String productName;
        private String batchNo;
        private int targetQty;
        private int loadedQty;
        private String status;

        public PickingItem(String productName, String batchNo, int targetQty, int loadedQty, String status) {
            this.productName = productName;
            this.batchNo = batchNo;
            this.targetQty = targetQty;
            this.loadedQty = loadedQty;
            this.status = status;
        }

        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }

        public String getBatchNo() { return batchNo; }
        public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

        public int getTargetQty() { return targetQty; }
        public void setTargetQty(int targetQty) { this.targetQty = targetQty; }

        public int getLoadedQty() { return loadedQty; }
        public void setLoadedQty(int loadedQty) { this.loadedQty = loadedQty; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
}
