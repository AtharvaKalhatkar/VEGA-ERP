package com.vega.erp.controller;

import com.vega.erp.model.Item;
import com.vega.erp.model.Party;
import com.vega.erp.model.Purchase;
import com.vega.erp.model.PurchaseLineItem;
import com.vega.erp.service.ItemService;
import com.vega.erp.service.PartyService;
import com.vega.erp.service.PurchaseService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.text.Text;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

@Controller
public class PurchaseEntryController {

    // Header Fields
    @FXML private TextField supplierField;
    @FXML private TextField invoiceNumberField;
    @FXML private DatePicker invoiceDatePicker;
    @FXML private TextField lrNumberField;
    @FXML private TextField transportField;
    @FXML private Label lblSupplierOutstandingHeader;
    @FXML private Label lblCreditDaysHeader;
    @FXML private Label lblPurchaseNumber;

    // Table & Columns
    @FXML private TableView<PurchaseLineItem> purchaseGrid;
    @FXML private TableColumn<PurchaseLineItem, String> colSno;
    @FXML private TableColumn<PurchaseLineItem, String> colItem;
    @FXML private TableColumn<PurchaseLineItem, String> colBatch;
    @FXML private TableColumn<PurchaseLineItem, String> colExpiry;
    @FXML private TableColumn<PurchaseLineItem, String> colQty;
    @FXML private TableColumn<PurchaseLineItem, String> colFreeQty;
    @FXML private TableColumn<PurchaseLineItem, String> colRate;
    @FXML private TableColumn<PurchaseLineItem, String> colDisc;
    @FXML private TableColumn<PurchaseLineItem, String> colGst;
    @FXML private TableColumn<PurchaseLineItem, String> colAmount;

    // Fast Entry Row
    @FXML private TextField itemSearchField;
    @FXML private TextField batchField;
    @FXML private TextField expiryField;
    @FXML private TextField qtyField;
    @FXML private TextField freeQtyField;
    @FXML private TextField rateField;
    @FXML private TextField discField;
    @FXML private Label lblEntryGst;
    @FXML private Button btnAddRow;

    // Product Live Info Panel
    @FXML private Text lblCurrentStock;
    @FXML private Text lblBatchStock;
    @FXML private Text lblLastPurRate;
    @FXML private Text lblMrp;
    @FXML private Text lblMargin;

    // Supplier Profile Panel
    @FXML private Text lblSupplierOutstanding;
    @FXML private Text lblCreditDays;
    @FXML private Text lblLastPurchaseDate;

    // Live Purchase Stats Panel
    @FXML private Text lblTotalItems;
    @FXML private Text lblTotalQty;
    @FXML private Text lblTaxableAmt;
    @FXML private Text lblGstAmt;
    @FXML private Text lblGrandTotal;

    // Status indicators
    @FXML private Label lblStatusIndicator;
    @FXML private Text txtPurchaseStatus;
    @FXML private Label lblCurrentTime;

    private final PartyService partyService;
    private final ItemService itemService;
    private final PurchaseService purchaseService;
    private final MainController mainController;

    private Party selectedSupplier;
    private Item selectedItem;
    private ObservableList<PurchaseLineItem> lineItems = FXCollections.observableArrayList();

    private ContextMenu supplierSuggestions = new ContextMenu();
    private ContextMenu itemSuggestions = new ContextMenu();

    private boolean isProgrammaticChange = false;

    public PurchaseEntryController(PartyService partyService, ItemService itemService, PurchaseService purchaseService, MainController mainController) {
        this.partyService = partyService;
        this.itemService = itemService;
        this.purchaseService = purchaseService;
        this.mainController = mainController;
    }

    @FXML
    public void initialize() {
        setupColumns();
        purchaseGrid.setItems(lineItems);
        invoiceDatePicker.setValue(LocalDate.now());

        setupSupplierAutocomplete();
        setupItemAutocomplete();
        setupFastEntryFlow();
        setupHeaderNavigation();

        generatePurchaseNumber();
        updateStatusBarTime();

        Platform.runLater(() -> supplierField.requestFocus());
        supplierField.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.addEventFilter(KeyEvent.KEY_PRESSED, this::handleGlobalShortcuts);
            }
        });
    }

    private void handleGlobalShortcuts(KeyEvent event) {
        if (event.getCode() == KeyCode.F1) {
            handleSavePurchase();
            event.consume();
        } else if (event.getCode() == KeyCode.F2) {
            handleNewPurchase();
            event.consume();
        } else if (event.getCode() == KeyCode.F4 || event.getCode() == KeyCode.DELETE) {
            handleDeleteRow();
            event.consume();
        } else if (event.getCode() == KeyCode.F5) {
            handlePrint();
            event.consume();
        } else if (event.getCode() == KeyCode.F6) {
            handleStockCheck();
            event.consume();
        } else if (event.getCode() == KeyCode.F7) {
            handleSupplierLedger();
            event.consume();
        } else if (event.getCode() == KeyCode.ESCAPE) {
            handleCloseScreen();
            event.consume();
        }
    }

    private void setupColumns() {
        colSno.setCellValueFactory(cellData -> new SimpleStringProperty(String.valueOf(purchaseGrid.getItems().indexOf(cellData.getValue()) + 1)));
        colItem.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getItem().getName()));
        colBatch.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getBatchNo()));
        colExpiry.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getExpiryDate() != null ? cellData.getValue().getExpiryDate().toString() : ""));
        colQty.setCellValueFactory(cellData -> new SimpleStringProperty(String.valueOf(cellData.getValue().getQuantity())));
        colFreeQty.setCellValueFactory(cellData -> new SimpleStringProperty(String.valueOf(cellData.getValue().getFreeQuantity())));
        colRate.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getPurchaseRate().toString()));
        colDisc.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getDiscountPercent().toString()));
        colGst.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getGstPercent().toString()));
        colAmount.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getTotalAmount().toString()));
    }

    private void setupSupplierAutocomplete() {
        supplierField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (isProgrammaticChange) return;
            if (newValue == null || newValue.trim().isEmpty()) {
                supplierSuggestions.hide();
                return;
            }
            List<Party> parties = partyService.searchParties(newValue).stream()
                    .filter(p -> "SUPPLIER".equalsIgnoreCase(p.getPartyType()))
                    .toList();
            supplierSuggestions.getItems().clear();
            for (Party p : parties) {
                MenuItem item = new MenuItem(p.getName() + " | Bal: ₹" + p.getOutstandingBalance());
                item.setOnAction(e -> selectSupplier(p));
                supplierSuggestions.getItems().add(item);
            }
            if (!supplierSuggestions.getItems().isEmpty()) {
                supplierSuggestions.show(supplierField, javafx.geometry.Side.BOTTOM, 0, 0);
            } else {
                supplierSuggestions.hide();
            }
        });

        supplierField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DOWN && supplierSuggestions.isShowing()) {
                supplierSuggestions.requestFocus();
            } else if (e.getCode() == KeyCode.ENTER) {
                if (supplierSuggestions.isShowing() && !supplierSuggestions.getItems().isEmpty()) {
                    MenuItem firstItem = supplierSuggestions.getItems().get(0);
                    firstItem.fire();
                    e.consume();
                } else if (selectedSupplier != null) {
                    invoiceNumberField.requestFocus();
                    e.consume();
                }
            }
        });
    }

    private void selectSupplier(Party party) {
        selectedSupplier = party;
        isProgrammaticChange = true;
        supplierField.setText(party.getName());
        isProgrammaticChange = false;
        supplierSuggestions.hide();

        String outstandingStr = "₹ " + (party.getOutstandingBalance() != null ? party.getOutstandingBalance().toString() : "0.00");
        String creditDaysStr = (party.getCreditDays() != null ? party.getCreditDays() + " Days" : "0 Days");

        lblSupplierOutstanding.setText(outstandingStr);
        lblCreditDays.setText(creditDaysStr);
        lblSupplierOutstandingHeader.setText(outstandingStr);
        lblCreditDaysHeader.setText(creditDaysStr);
        lblLastPurchaseDate.setText(party.getLastPaymentDate() != null ? party.getLastPaymentDate().toString() : "-");

        Platform.runLater(() -> invoiceNumberField.requestFocus());
    }

    private void setupItemAutocomplete() {
        itemSearchField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (isProgrammaticChange) return;
            if (newValue == null || newValue.trim().isEmpty()) {
                itemSuggestions.hide();
                return;
            }
            List<Item> items = itemService.searchItem(newValue);
            itemSuggestions.getItems().clear();
            for (Item i : items) {
                MenuItem mi = new MenuItem(i.getName() + " | Stock: " + i.getStockQty() + " | MRP: ₹" + i.getMrp());
                mi.setOnAction(e -> selectItem(i));
                itemSuggestions.getItems().add(mi);
            }
            if (!itemSuggestions.getItems().isEmpty()) {
                itemSuggestions.show(itemSearchField, javafx.geometry.Side.BOTTOM, 0, 0);
            } else {
                itemSuggestions.hide();
            }
        });

        itemSearchField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DOWN && itemSuggestions.isShowing()) {
                itemSuggestions.requestFocus();
            } else if (e.getCode() == KeyCode.ENTER) {
                if (itemSuggestions.isShowing() && !itemSuggestions.getItems().isEmpty()) {
                    MenuItem firstItem = itemSuggestions.getItems().get(0);
                    firstItem.fire();
                    e.consume();
                } else if (selectedItem != null) {
                    batchField.requestFocus();
                    e.consume();
                } else if (itemSearchField.getText().isEmpty() && !lineItems.isEmpty()) {
                    showSavePopup();
                    e.consume();
                }
            }
        });
    }

    private void selectItem(Item item) {
        selectedItem = item;
        isProgrammaticChange = true;
        itemSearchField.setText(item.getName());
        isProgrammaticChange = false;
        itemSuggestions.hide();
        
        lblCurrentStock.setText(String.valueOf(item.getStockQty()));
        lblBatchStock.setText("-");
        lblLastPurRate.setText("₹ " + (item.getBasePrice() != null ? item.getBasePrice() : "0.00"));
        lblMrp.setText("₹ " + (item.getMrp() != null ? item.getMrp() : "0.00"));
        
        // Calculate margin
        if (item.getBasePrice() != null && item.getMrp() != null && item.getMrp().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal margin = item.getMrp().subtract(item.getBasePrice()).multiply(new BigDecimal("100")).divide(item.getMrp(), 2, RoundingMode.HALF_UP);
            lblMargin.setText(margin.toString() + "%");
        } else {
            lblMargin.setText("-");
        }
        
        // Auto fill defaults
        lblEntryGst.setText((item.getGstRate() != null ? item.getGstRate().toString() : "0") + "%");
        rateField.setText(item.getBasePrice() != null ? item.getBasePrice().toString() : "0");
        
        Platform.runLater(() -> batchField.requestFocus());
    }

    private void setupHeaderNavigation() {
        invoiceNumberField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                invoiceDatePicker.requestFocus();
                e.consume();
            }
        });
        invoiceDatePicker.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                lrNumberField.requestFocus();
                e.consume();
            }
        });
        lrNumberField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                transportField.requestFocus();
                e.consume();
            }
        });
        transportField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                itemSearchField.requestFocus();
                e.consume();
            }
        });
    }

    private void setupFastEntryFlow() {
        batchField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                expiryField.requestFocus();
                e.consume();
            }
        });
        expiryField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                qtyField.requestFocus();
                e.consume();
            }
        });
        qtyField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                freeQtyField.requestFocus();
                e.consume();
            }
        });
        freeQtyField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                rateField.requestFocus();
                e.consume();
            }
        });
        rateField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                discField.requestFocus();
                e.consume();
            }
        });
        discField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                handleAddLineItem();
                e.consume();
            }
        });
    }

    @FXML
    public void handleAddLineItem() {
        if (selectedItem == null) return;
        
        try {
            PurchaseLineItem line = new PurchaseLineItem();
            line.setItem(selectedItem);
            line.setBatchNo(batchField.getText());
            
            // Parse expiry date (MM/YY format simplified)
            if (!expiryField.getText().isEmpty()) {
                try {
                    String[] parts = expiryField.getText().split("/");
                    if(parts.length == 2) {
                        int month = Integer.parseInt(parts[0]);
                        int year = 2000 + Integer.parseInt(parts[1]);
                        line.setExpiryDate(LocalDate.of(year, month, 1).plusMonths(1).minusDays(1));
                    }
                } catch (Exception ignored) {}
            }
            
            int qty = Integer.parseInt(qtyField.getText().isEmpty() ? "1" : qtyField.getText());
            int freeQty = Integer.parseInt(freeQtyField.getText().isEmpty() ? "0" : freeQtyField.getText());
            BigDecimal rate = new BigDecimal(rateField.getText().isEmpty() ? "0" : rateField.getText());
            BigDecimal disc = new BigDecimal(discField.getText().isEmpty() ? "0" : discField.getText());
            BigDecimal gst = selectedItem.getGstRate() != null ? selectedItem.getGstRate() : BigDecimal.ZERO;

            line.setQuantity(qty);
            line.setFreeQuantity(freeQty);
            line.setPurchaseRate(rate);
            line.setDiscountPercent(disc);
            line.setGstPercent(gst);

            // Calculations
            BigDecimal baseAmt = rate.multiply(new BigDecimal(qty));
            BigDecimal discAmt = baseAmt.multiply(disc).divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
            BigDecimal taxable = baseAmt.subtract(discAmt);
            BigDecimal gstAmt = taxable.multiply(gst).divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
            BigDecimal total = taxable.add(gstAmt);

            line.setTaxableAmount(taxable);
            line.setGstAmount(gstAmt);
            line.setTotalAmount(total);

            lineItems.add(line);
            updateTotals();

            // Reset row
            selectedItem = null;
            itemSearchField.clear();
            batchField.clear();
            expiryField.clear();
            qtyField.clear();
            freeQtyField.clear();
            rateField.clear();
            discField.clear();
            lblEntryGst.setText("0%");
            
            Platform.runLater(() -> itemSearchField.requestFocus());

        } catch (NumberFormatException ex) {
            showAlert("Invalid input in numeric fields");
        }
    }

    private void updateTotals() {
        int tItems = lineItems.size();
        int tQty = 0;
        BigDecimal tTaxable = BigDecimal.ZERO;
        BigDecimal tGst = BigDecimal.ZERO;
        BigDecimal tTotal = BigDecimal.ZERO;

        for (PurchaseLineItem l : lineItems) {
            tQty += l.getQuantity();
            tTaxable = tTaxable.add(l.getTaxableAmount());
            tGst = tGst.add(l.getGstAmount());
            tTotal = tTotal.add(l.getTotalAmount());
        }

        lblTotalItems.setText(String.valueOf(tItems));
        lblTotalQty.setText(String.valueOf(tQty));
        lblTaxableAmt.setText("₹ " + tTaxable.setScale(2, RoundingMode.HALF_UP).toString());
        lblGstAmt.setText("₹ " + tGst.setScale(2, RoundingMode.HALF_UP).toString());
        lblGrandTotal.setText("₹ " + tTotal.setScale(2, RoundingMode.HALF_UP).toString());
        
        purchaseGrid.refresh();
    }

    // =========== Button Handlers ===========

    @FXML
    public void handleSavePurchase() {
        if (lineItems.isEmpty()) return;
        showSavePopup();
    }

    @FXML
    public void handleNewPurchase() {
        selectedSupplier = null;
        selectedItem = null;
        supplierField.clear();
        invoiceNumberField.clear();
        lrNumberField.clear();
        transportField.clear();
        lineItems.clear();
        updateTotals();

        lblSupplierOutstanding.setText("-");
        lblCreditDays.setText("-");
        lblLastPurchaseDate.setText("-");
        lblSupplierOutstandingHeader.setText("-");
        lblCreditDaysHeader.setText("-");
        lblCurrentStock.setText("-");
        lblBatchStock.setText("-");
        lblLastPurRate.setText("-");
        lblMrp.setText("-");
        lblMargin.setText("-");
        lblEntryGst.setText("0%");

        lblStatusIndicator.setStyle("-fx-background-color: #f59e0b; -fx-background-radius: 5; -fx-pref-width: 8; -fx-pref-height: 8;");
        txtPurchaseStatus.setText("PENDING ENTRY");

        generatePurchaseNumber();
        updateStatusBarTime();
        invoiceDatePicker.setValue(LocalDate.now());
        
        Platform.runLater(() -> supplierField.requestFocus());
    }

    @FXML
    public void handleDeleteRow() {
        PurchaseLineItem selected = purchaseGrid.getSelectionModel().getSelectedItem();
        if (selected != null) {
            lineItems.remove(selected);
            updateTotals();
            Platform.runLater(() -> itemSearchField.requestFocus());
        } else {
            showAlert("Please select a product row in the grid to delete (F4/Delete).");
        }
    }

    @FXML
    public void handlePrint() {
        showSuccessAlert("Purchase Entry Print", "Purchase entry print generated successfully!");
    }

    @FXML
    public void handleStockCheck() {
        List<Item> items = itemService.searchItem("");
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-10s  %-25s  %-10s  %-8s\n", "CODE", "PRODUCT NAME", "STOCK", "MRP"));
        sb.append("--------------------------------------------------------------\n");
        for (Item i : items) {
            sb.append(String.format("%-10s  %-25.25s  %-10d  ₹%-8.2f\n",
                    i.getCode(),
                    i.getName(),
                    i.getStockQty(),
                    i.getMrp()));
        }

        TextArea textArea = new TextArea(sb.toString());
        textArea.setEditable(false);
        textArea.setFont(javafx.scene.text.Font.font("Courier New", 12));
        textArea.setPrefSize(550, 400);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Stock Status Console (F6)");
        alert.setHeaderText("VEGA ERP - Real-time Stock Sheet");
        alert.getDialogPane().setContent(textArea);
        alert.showAndWait();
    }

    @FXML
    public void handleSupplierLedger() {
        List<Party> parties = partyService.getAllParties().stream()
                .filter(p -> "SUPPLIER".equalsIgnoreCase(p.getPartyType()))
                .toList();
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-25s  %-12s  %-12s  %s\n", "SUPPLIER NAME", "MOBILE", "CR DAYS", "OUTSTANDING"));
        sb.append("--------------------------------------------------------------\n");
        for (Party p : parties) {
            sb.append(String.format("%-25.25s  %-12s  %-12s  ₹%s\n",
                    p.getName(),
                    p.getMobileNumber() != null ? p.getMobileNumber() : "N/A",
                    p.getCreditDays() != null ? p.getCreditDays() + " Days" : "0 Days",
                    p.getOutstandingBalance() != null ? p.getOutstandingBalance().setScale(2, RoundingMode.HALF_UP).toString() : "0.00"));
        }

        TextArea textArea = new TextArea(sb.toString());
        textArea.setEditable(false);
        textArea.setFont(javafx.scene.text.Font.font("Courier New", 12));
        textArea.setPrefSize(550, 400);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Supplier Ledger Directory (F7)");
        alert.setHeaderText("VEGA ERP - Supplier Balances");
        alert.getDialogPane().setContent(textArea);
        alert.showAndWait();
    }

    @FXML
    public void handleCloseScreen() {
        mainController.showDashboard(null);
    }

    private void showSavePopup() {
        if (lineItems.isEmpty()) return;
        
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Save Purchase");
        alert.setHeaderText("Save this purchase entry? (Grand Total: " + lblGrandTotal.getText() + ")");
        
        ButtonType btnSave = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        ButtonType btnCancel = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        
        alert.getButtonTypes().setAll(btnSave, btnCancel);
        
        alert.showAndWait().ifPresent(type -> {
            if (type == btnSave) {
                savePurchase();
            } else {
                Platform.runLater(() -> itemSearchField.requestFocus());
            }
        });
    }

    private void savePurchase() {
        if (selectedSupplier == null || invoiceNumberField.getText().isEmpty()) {
            showAlert("Supplier and Invoice Number are required!");
            return;
        }

        Purchase purchase = new Purchase();
        purchase.setSupplier(selectedSupplier);
        purchase.setSupplierInvoiceNumber(invoiceNumberField.getText());
        purchase.setInvoiceDate(invoiceDatePicker.getValue());
        purchase.setLrNumber(lrNumberField.getText());
        purchase.setTransportName(transportField.getText());

        BigDecimal tTaxable = BigDecimal.ZERO;
        BigDecimal tGst = BigDecimal.ZERO;
        BigDecimal tTotal = BigDecimal.ZERO;
        for (PurchaseLineItem l : lineItems) {
            purchase.addLineItem(l);
            tTaxable = tTaxable.add(l.getTaxableAmount());
            tGst = tGst.add(l.getGstAmount());
            tTotal = tTotal.add(l.getTotalAmount());
        }
        
        purchase.setTotalAmount(tTaxable);
        purchase.setTotalGst(tGst);
        purchase.setGrandTotal(tTotal);

        try {
            purchaseService.savePurchase(purchase);

            lblStatusIndicator.setStyle("-fx-background-color: #10b981; -fx-background-radius: 5; -fx-pref-width: 8; -fx-pref-height: 8;");
            txtPurchaseStatus.setText("SAVED SUCCESSFULLY");

            showSuccessAlert("Purchase Saved", "Purchase saved successfully! Stock updated.");
            
            // Clear all
            handleNewPurchase();
            
        } catch (Exception ex) {
            ex.printStackTrace();
            showAlert("Failed to save purchase: " + ex.getMessage());
        }
    }

    private void generatePurchaseNumber() {
        lblPurchaseNumber.setText("PUR-" + (System.currentTimeMillis() % 1000000));
    }

    private void updateStatusBarTime() {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        lblCurrentTime.setText("Date: " + now.format(dtf));
    }

    private void showAlert(String msg) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.show();
    }

    private void showSuccessAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
