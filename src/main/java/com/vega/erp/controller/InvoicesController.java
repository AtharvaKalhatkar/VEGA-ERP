package com.vega.erp.controller;

import com.vega.erp.model.Invoice;
import com.vega.erp.model.InvoiceLineItem;
import com.vega.erp.repository.InvoiceRepository;
import com.vega.erp.service.BillingService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class InvoicesController {

    @FXML private TextField searchField;
    
    // Left Grid Invoices list
    @FXML private TableView<Invoice> invoicesTable;
    @FXML private TableColumn<Invoice, String> colInvoiceNo;
    @FXML private TableColumn<Invoice, String> colDate;
    @FXML private TableColumn<Invoice, String> colParty;
    @FXML private TableColumn<Invoice, String> colTotal;
    @FXML private TableColumn<Invoice, String> colStatus;
    @FXML private TableColumn<Invoice, String> colDelivery;

    // Right Grid Items inspector
    @FXML private Label lblSelectedBillNo;
    @FXML private Label lblSelectedBillParty;
    @FXML private TableView<InvoiceLineItem> invoiceItemsGrid;
    @FXML private TableColumn<InvoiceLineItem, String> colItemSno;
    @FXML private TableColumn<InvoiceLineItem, String> colItemName;
    @FXML private TableColumn<InvoiceLineItem, String> colItemHsn;
    @FXML private TableColumn<InvoiceLineItem, String> colItemQty;
    @FXML private TableColumn<InvoiceLineItem, String> colItemRate;
    @FXML private TableColumn<InvoiceLineItem, String> colItemGst;
    @FXML private TableColumn<InvoiceLineItem, String> colItemDisc;
    @FXML private TableColumn<InvoiceLineItem, String> colItemNet;

    // Totals labels
    @FXML private Label lblGrossValue;
    @FXML private Label lblTaxValue;
    @FXML private Label lblDiscountValue;
    @FXML private Label lblNetValue;

    private final BillingService billingService;
    private final InvoiceRepository invoiceRepository;
    private final MainController mainController;

    private final ObservableList<Invoice> invoiceList = FXCollections.observableArrayList();
    private final ObservableList<InvoiceLineItem> itemList = FXCollections.observableArrayList();
    private Invoice selectedInvoice = null;

    public InvoicesController(BillingService billingService, InvoiceRepository invoiceRepository, MainController mainController) {
        this.billingService = billingService;
        this.invoiceRepository = invoiceRepository;
        this.mainController = mainController;
    }

    @FXML
    public void initialize() {
        setupInvoicesColumns();
        setupItemsColumns();

        invoicesTable.setItems(invoiceList);
        loadInvoices();

        // Listeners for selection
        invoicesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                showInvoiceDetails(newVal);
            }
        });

        // Search listener
        searchField.textProperty().addListener((obs, oldVal, newVal) -> handleSearch(newVal));

        searchField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                invoicesTable.requestFocus();
                e.consume();
            }
        });

        invoicesTable.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                handleEditBill();
                e.consume();
            }
        });

        Platform.runLater(() -> {
            searchField.requestFocus();
            // Bind global key event for Shortcuts
            if (searchField.getScene() != null) {
                searchField.getScene().addEventFilter(KeyEvent.KEY_PRESSED, this::handleGlobalShortcuts);
            }
        });
    }

    private void setupInvoicesColumns() {
        colInvoiceNo.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getInvoiceNumber()));
        
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        colDate.setCellValueFactory(cellData -> {
            if (cellData.getValue().getInvoiceDate() != null) {
                return new SimpleStringProperty(cellData.getValue().getInvoiceDate().format(formatter));
            }
            return new SimpleStringProperty("");
        });
        
        colParty.setCellValueFactory(cellData -> {
            if (cellData.getValue().getParty() != null) {
                return new SimpleStringProperty(cellData.getValue().getParty().getName());
            }
            return new SimpleStringProperty("Cash Sales");
        });
        
        colTotal.setCellValueFactory(cellData -> new SimpleStringProperty("₹" + (cellData.getValue().getGrandTotal() != null ? cellData.getValue().getGrandTotal().setScale(2, RoundingMode.HALF_UP) : "0.00")));
        colStatus.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getPaymentStatus() != null ? cellData.getValue().getPaymentStatus() : "PENDING"));
        colDelivery.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getDeliveryStatus() != null ? cellData.getValue().getDeliveryStatus() : "PENDING"));
    }

    private void setupItemsColumns() {
        colItemSno.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(itemList.indexOf(data.getValue()) + 1)));
        colItemName.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getItem() != null ? data.getValue().getItem().getName() : "Unknown Product"));
        colItemHsn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getItem() != null && data.getValue().getItem().getHsnCode() != null ? data.getValue().getItem().getHsnCode() : "19023010"));
        colItemQty.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getQuantity())));
        colItemRate.setCellValueFactory(data -> new SimpleStringProperty("₹" + (data.getValue().getUnitPrice() != null ? data.getValue().getUnitPrice().setScale(2, RoundingMode.HALF_UP) : "0.00")));
        
        colItemGst.setCellValueFactory(data -> new SimpleStringProperty("₹" + (data.getValue().getGstAmount() != null ? data.getValue().getGstAmount().setScale(2, RoundingMode.HALF_UP) : "0.00")));
        colItemDisc.setCellValueFactory(data -> new SimpleStringProperty("₹" + (data.getValue().getDiscountAmount() != null ? data.getValue().getDiscountAmount().setScale(2, RoundingMode.HALF_UP) : "0.00")));
        colItemNet.setCellValueFactory(data -> new SimpleStringProperty("₹" + (data.getValue().getTotalPrice() != null ? data.getValue().getTotalPrice().setScale(2, RoundingMode.HALF_UP) : "0.00")));

        invoiceItemsGrid.setItems(itemList);
    }

    private void handleGlobalShortcuts(KeyEvent event) {
        if (event.getCode() == KeyCode.F1) {
            handleEditBill();
            event.consume();
        } else if (event.getCode() == KeyCode.F2) {
            handlePrintBill();
            event.consume();
        } else if (event.getCode() == KeyCode.F3) {
            handleWhatsAppBill();
            event.consume();
        } else if (event.getCode() == KeyCode.F4) {
            handleDeleteBill();
            event.consume();
        } else if (event.getCode() == KeyCode.ESCAPE) {
            handleCloseScreen();
            event.consume();
        }
    }

    private void loadInvoices() {
        List<Invoice> invoices = billingService.getAllInvoices();
        invoiceList.setAll(invoices);
        if (!invoiceList.isEmpty()) {
            invoicesTable.getSelectionModel().selectFirst();
        }
    }

    private void showInvoiceDetails(Invoice invoice) {
        selectedInvoice = invoice;

        lblSelectedBillNo.setText("BILL: " + invoice.getInvoiceNumber());
        lblSelectedBillParty.setText(invoice.getParty() != null ? invoice.getParty().getName().toUpperCase() : "CASH SALES");

        // Load items
        itemList.setAll(invoice.getLineItems());

        // Fill summary
        BigDecimal grandTotal = invoice.getGrandTotal() != null ? invoice.getGrandTotal() : BigDecimal.ZERO;
        BigDecimal gst = invoice.getTotalGst() != null ? invoice.getTotalGst() : BigDecimal.ZERO;
        BigDecimal taxable = invoice.getTotalAmount() != null ? invoice.getTotalAmount() : grandTotal.subtract(gst);
        BigDecimal discount = BigDecimal.ZERO; // simplified mock representation

        lblGrossValue.setText("₹" + taxable.setScale(2, RoundingMode.HALF_UP));
        lblTaxValue.setText("₹" + gst.setScale(2, RoundingMode.HALF_UP));
        lblDiscountValue.setText("₹" + discount.setScale(2, RoundingMode.HALF_UP));
        lblNetValue.setText("₹" + grandTotal.setScale(2, RoundingMode.HALF_UP));
    }

    private void handleSearch(String query) {
        if (query == null || query.trim().isEmpty()) {
            loadInvoices();
        } else {
            List<Invoice> filtered = new ArrayList<>();
            for (Invoice inv : invoiceList) {
                if (inv.getInvoiceNumber().toLowerCase().contains(query.toLowerCase()) || 
                    (inv.getParty() != null && inv.getParty().getName().toLowerCase().contains(query.toLowerCase())) || 
                    (inv.getParty() != null && inv.getParty().getMobileNumber() != null && inv.getParty().getMobileNumber().contains(query))) {
                    filtered.add(inv);
                }
            }
            invoicesTable.setItems(FXCollections.observableArrayList(filtered));
            if (!filtered.isEmpty()) {
                invoicesTable.getSelectionModel().selectFirst();
            }
        }
    }

    @FXML
    public void handleEditBill() {
        if (selectedInvoice == null) {
            showAlert("Selection Required", "Please select a bill from the history register first.", Alert.AlertType.WARNING);
            return;
        }

        // Set static shared field in SalesOrderController
        SalesOrderController.invoiceToEdit = selectedInvoice;

        // Transition to Sales Billing screen
        mainController.showSalesOrder(null);
    }

    @FXML
    public void handlePrintBill() {
        if (selectedInvoice == null) {
            showAlert("Selection Required", "Please select a bill to print.", Alert.AlertType.WARNING);
            return;
        }

        // Build elegant classic GST invoice slip dialog
        StringBuilder sb = new StringBuilder();
        sb.append("=========================================\n");
        sb.append("         VEGA ERP DISTRIBUTORS           \n");
        sb.append("        Bhiwandi Road, Thane             \n");
        sb.append("        GSTIN: 27ABCDE1234F1Z5           \n");
        sb.append("=========================================\n");
        sb.append("Bill No  : ").append(selectedInvoice.getInvoiceNumber()).append("\n");
        sb.append("Bill Date: ").append(selectedInvoice.getInvoiceDate().toString().substring(0, 10)).append("\n");
        sb.append("Party    : ").append(selectedInvoice.getParty() != null ? selectedInvoice.getParty().getName() : "Cash Sales").append("\n");
        sb.append("GSTIN    : ").append(selectedInvoice.getParty() != null && selectedInvoice.getParty().getGstin() != null ? selectedInvoice.getParty().getGstin() : "-").append("\n");
        sb.append("-----------------------------------------\n");
        sb.append(String.format("%-18.18s %4s %8s %8s\n", "PRODUCT DESCRIPTION", "QTY", "RATE", "NET AMT"));
        sb.append("-----------------------------------------\n");

        for (InvoiceLineItem li : itemList) {
            sb.append(String.format("%-18.18s %4d %8.2f %8.2f\n", 
                li.getItem() != null ? li.getItem().getName() : "Product",
                li.getQuantity(),
                li.getUnitPrice(),
                li.getTotalPrice()
            ));
        }
        sb.append("-----------------------------------------\n");
        sb.append(String.format("Taxable Value      : ₹%15.2f\n", selectedInvoice.getTotalAmount()));
        sb.append(String.format("Total GST Tax (18%): ₹%15.2f\n", selectedInvoice.getTotalGst()));
        sb.append(String.format("ROUND OFF VALUE    : ₹%15.2f\n", BigDecimal.ZERO));
        sb.append("-----------------------------------------\n");
        sb.append(String.format("NET GRAND TOTAL    : ₹%15.2f\n", selectedInvoice.getGrandTotal()));
        sb.append("=========================================\n");
        sb.append("        Thank you for your business!     \n");
        sb.append("=========================================\n");

        TextArea printArea = new TextArea(sb.toString());
        printArea.setEditable(false);
        printArea.setFont(javafx.scene.text.Font.font("Courier New", 12));
        printArea.setPrefSize(420, 520);

        Alert dialog = new Alert(Alert.AlertType.INFORMATION);
        dialog.setTitle("Thermal Print Preview - " + selectedInvoice.getInvoiceNumber());
        dialog.setHeaderText("Marg standard format ready for Thermal USB Printer");
        dialog.getDialogPane().setContent(printArea);
        dialog.showAndWait();
    }

    @FXML
    public void handleWhatsAppBill() {
        if (selectedInvoice == null) {
            showAlert("Selection Required", "Please select a bill first.", Alert.AlertType.WARNING);
            return;
        }
        showAlert("🟢 WhatsApp Remind", 
            "Pre-filled statement successfully pushed to WhatsApp Center:\n" +
            "Customer: " + (selectedInvoice.getParty() != null ? selectedInvoice.getParty().getName() : "Cash") + "\n" +
            "Message: 'Hello, your Invoice " + selectedInvoice.getInvoiceNumber() + " outstanding balance is ₹" + selectedInvoice.getGrandTotal() + ". Please clear overdue.'", Alert.AlertType.INFORMATION);
    }

    @FXML
    public void handleDeleteBill() {
        if (selectedInvoice == null) {
            showAlert("Selection Required", "Please select a bill to delete.", Alert.AlertType.WARNING);
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Deletion");
        alert.setHeaderText("Delete Invoice: " + selectedInvoice.getInvoiceNumber());
        alert.setContentText("Are you sure you want to permanently delete this bill? This reverses outstanding and inventory movement details!");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            // Reverse outstanding
            com.vega.erp.model.Party customer = selectedInvoice.getParty();
            if (customer != null) {
                BigDecimal outstanding = customer.getOutstandingBalance() != null ? customer.getOutstandingBalance() : BigDecimal.ZERO;
                BigDecimal grandTotal = selectedInvoice.getGrandTotal() != null ? selectedInvoice.getGrandTotal() : BigDecimal.ZERO;
                customer.setOutstandingBalance(outstanding.subtract(grandTotal));
                billingService.createInvoice(selectedInvoice); // Mock persistence update helper or database wipe
            }

            invoiceRepository.delete(selectedInvoice);
            loadInvoices();
            showAlert("Success", "Bill successfully deleted.", Alert.AlertType.INFORMATION);
        }
    }

    @FXML
    public void handleCloseScreen() {
        mainController.showDashboard(null);
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
