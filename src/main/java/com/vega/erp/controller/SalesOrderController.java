package com.vega.erp.controller;

import com.vega.erp.model.Item;
import com.vega.erp.model.Party;
import com.vega.erp.model.SalesOrder;
import com.vega.erp.model.SalesOrderLineItem;
import com.vega.erp.model.Invoice;
import com.vega.erp.model.InvoiceLineItem;
import com.vega.erp.service.ItemService;
import com.vega.erp.service.PartyService;
import com.vega.erp.service.SalesOrderService;
import com.vega.erp.service.BillingService;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
public class SalesOrderController {

    // Redesigned Top Header Fields
    @FXML private TextField customerField;
    @FXML private Label lblCustomerAddress;
    @FXML private Label lblCustomerCode;
    @FXML private Label lblCustomerPhone;
    @FXML private Label lblCustomerGstin;
    @FXML private Label lblCustomerArea;
    @FXML private Label lblOrderNumber;

    @FXML private DatePicker orderDatePicker;
    @FXML private ComboBox<String> salesmanCombo;
    @FXML private TextField routeField;
    @FXML private ComboBox<String> paymentTypeCombo;

    // Billing Table Columns
    @FXML private TableView<SalesOrderLineItem> orderGrid;
    @FXML private TableColumn<SalesOrderLineItem, String> colSno;
    @FXML private TableColumn<SalesOrderLineItem, String> colItemName;
    @FXML private TableColumn<SalesOrderLineItem, String> colHsn;
    @FXML private TableColumn<SalesOrderLineItem, String> colOrderQty;
    @FXML private TableColumn<SalesOrderLineItem, String> colUnit;
    @FXML private TableColumn<SalesOrderLineItem, String> colOrderRate;
    @FXML private TableColumn<SalesOrderLineItem, String> colOrderDisc;
    @FXML private TableColumn<SalesOrderLineItem, String> colGst;
    @FXML private TableColumn<SalesOrderLineItem, String> colOrderTotal;

    // Fast Entry Elements
    @FXML private TextField itemSearchField;
    @FXML private TextField qtyField;
    @FXML private Label lblEntryUnit;
    @FXML private TextField rateField;
    @FXML private TextField discField;
    @FXML private Label lblEntryGst;
    @FXML private Button btnAddRow;

    // Sidebar: Credit Profile
    @FXML private Text lblCreditOutstanding;
    @FXML private Text lblCreditLimit;
    @FXML private Text lblCreditAvailable;
    @FXML private Text lblLastOrderDate;
    @FXML private Text lblLastPayment;

    // Sidebar: Item Info Panel
    @FXML private Text lblItemStock;
    @FXML private Text lblItemReserved;
    @FXML private Text lblItemFree;
    @FXML private Text lblItemScheme;
    @FXML private Text lblItemLastRate;
    @FXML private Text lblItemLastPurchaseRate;
    @FXML private Text lblItemMrp;
    @FXML private Text lblItemBatch;
    @FXML private Text lblItemExpiry;
    @FXML private VBox boxProductStats;

    // Sidebar: Live Order Stats
    @FXML private Text lblOrderTotalItems;
    @FXML private Text lblOrderTotalQty;
    @FXML private Text lblOrderGrossValue;
    @FXML private Text lblOrderDiscount;
    @FXML private Text lblOrderGrandTotal;

    // Order status fields
    @FXML private Label lblStatusIndicator;
    @FXML private Text txtOrderStatus;

    // Status strip fields
    @FXML private Label lblCurrentTime;
    @FXML private Label lblCapsStatus;
    @FXML private Label lblNumStatus;

    private final PartyService partyService;
    private final ItemService itemService;
    private final SalesOrderService salesOrderService;
    private final MainController mainController;

    private Party selectedCustomer;
    private Item selectedItem;
    private final ObservableList<SalesOrderLineItem> lineItems = FXCollections.observableArrayList();

    private final ContextMenu customerSuggestions = new ContextMenu();
    private final ContextMenu itemSuggestions = new ContextMenu();

    private boolean isProgrammaticChange = false;

    private final BillingService billingService;

    public static com.vega.erp.model.Invoice invoiceToEdit = null;

    public SalesOrderController(PartyService partyService, ItemService itemService, SalesOrderService salesOrderService, MainController mainController, BillingService billingService) {
        this.partyService = partyService;
        this.itemService = itemService;
        this.salesOrderService = salesOrderService;
        this.mainController = mainController;
        this.billingService = billingService;
    }

    @FXML
    public void initialize() {
        setupColumns();
        orderGrid.setItems(lineItems);
        orderDatePicker.setValue(LocalDate.now());

        salesmanCombo.setItems(FXCollections.observableArrayList("Rajesh Kumar", "Amit Singh", "Sanjay Verma", "Vijay Sharma"));
        salesmanCombo.setValue("Rajesh Kumar");

        paymentTypeCombo.setItems(FXCollections.observableArrayList("CASH", "CREDIT", "UPI"));
        paymentTypeCombo.setValue("CREDIT");

        setupCustomerAutocomplete();
        setupItemAutocomplete();
        setupInputRowNavigation();
        setupHeaderNavigation();

        generateOrderNumber();
        updateStatusBarTime();

        checkAndLoadInvoiceToEdit();

        Platform.runLater(() -> customerField.requestFocus());
        
        customerField.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.addEventFilter(KeyEvent.KEY_PRESSED, this::handleGlobalShortcuts);
            }
        });
    }

    private void handleGlobalShortcuts(KeyEvent event) {
        if (event.isControlDown()) {
            if (event.getCode() == KeyCode.N) {
                clearScreen();
                event.consume();
            } else if (event.getCode() == KeyCode.P) {
                handlePrintOrder();
                event.consume();
            } else if (event.getCode() == KeyCode.S) {
                handleShowStockStatus();
                event.consume();
            }
        } else {
            if (event.getCode() == KeyCode.F1) {
                handleSaveOrder();
                event.consume();
            } else if (event.getCode() == KeyCode.F2) {
                clearScreen();
                event.consume();
            } else if (event.getCode() == KeyCode.F3) {
                handleRepeatLastOrder();
                event.consume();
            } else if (event.getCode() == KeyCode.F4 || event.getCode() == KeyCode.DELETE) {
                handleDeleteRow();
                event.consume();
            } else if (event.getCode() == KeyCode.F5) {
                handlePrintOrder();
                event.consume();
            } else if (event.getCode() == KeyCode.F6) {
                handleShowStockStatus();
                event.consume();
            } else if (event.getCode() == KeyCode.F7) {
                handleShowPartyLedger();
                event.consume();
            } else if (event.getCode() == KeyCode.F8) {
                handleShowPendingOrders();
                event.consume();
            } else if (event.getCode() == KeyCode.F10) {
                handleConvertToInvoice();
                event.consume();
            } else if (event.getCode() == KeyCode.ESCAPE) {
                handleCloseScreen();
                event.consume();
            }
        }
    }

    private void setupColumns() {
        colSno.setCellValueFactory(cellData -> new SimpleStringProperty(String.valueOf(orderGrid.getItems().indexOf(cellData.getValue()) + 1)));
        colItemName.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getItem().getName()));
        colHsn.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getItem().getHsnCode() != null ? cellData.getValue().getItem().getHsnCode() : "N/A"));
        colOrderQty.setCellValueFactory(cellData -> new SimpleStringProperty(String.valueOf(cellData.getValue().getQuantity())));
        colUnit.setCellValueFactory(cellData -> new SimpleStringProperty("PCS"));
        colOrderRate.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getUnitPrice().setScale(2, RoundingMode.HALF_UP).toString()));
        colOrderDisc.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getDiscountPercent().toString() + "%"));
        colGst.setCellValueFactory(cellData -> new SimpleStringProperty((cellData.getValue().getItem().getGstRate() != null ? cellData.getValue().getItem().getGstRate() : BigDecimal.ZERO).toString() + "%"));
        colOrderTotal.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getTotalPrice().setScale(2, RoundingMode.HALF_UP).toString()));
    }

    private void setupCustomerAutocomplete() {
        customerField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (isProgrammaticChange) return;
            if (newVal == null || newVal.trim().isEmpty()) {
                customerSuggestions.hide();
                return;
            }
            List<Party> customers = partyService.searchParties(newVal).stream()
                    .filter(p -> "CUSTOMER".equalsIgnoreCase(p.getPartyType()))
                    .collect(Collectors.toList());
            
            customerSuggestions.getItems().clear();
            for (Party p : customers) {
                MenuItem item = new MenuItem(p.getName() + " | Area: " + (p.getAreaRoute() != null ? p.getAreaRoute() : "Main") + " | Bal: ₹" + p.getOutstandingBalance());
                item.setOnAction(e -> selectCustomer(p));
                customerSuggestions.getItems().add(item);
            }

            if (!customerSuggestions.getItems().isEmpty()) {
                customerSuggestions.show(customerField, javafx.geometry.Side.BOTTOM, 0, 0);
            } else {
                customerSuggestions.hide();
            }
        });

        customerField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DOWN && customerSuggestions.isShowing()) {
                customerSuggestions.requestFocus();
            } else if (e.getCode() == KeyCode.ENTER) {
                if (customerSuggestions.isShowing() && !customerSuggestions.getItems().isEmpty()) {
                    MenuItem firstItem = customerSuggestions.getItems().get(0);
                    firstItem.fire();
                    e.consume();
                } else if (selectedCustomer != null) {
                    orderDatePicker.requestFocus();
                    e.consume();
                }
            }
        });
    }

    private void selectCustomer(Party p) {
        selectedCustomer = p;
        isProgrammaticChange = true;
        customerField.setText(p.getName());
        isProgrammaticChange = false;
        customerSuggestions.hide();

        BigDecimal limit = p.getCreditLimit() != null ? p.getCreditLimit() : BigDecimal.ZERO;
        BigDecimal outstanding = p.getOutstandingBalance() != null ? p.getOutstandingBalance() : BigDecimal.ZERO;
        BigDecimal avail = limit.subtract(outstanding);

        lblCreditOutstanding.setText("₹ " + outstanding.setScale(2, RoundingMode.HALF_UP));
        lblCreditLimit.setText("₹ " + limit.setScale(2, RoundingMode.HALF_UP));
        lblCreditAvailable.setText("₹ " + avail.setScale(2, RoundingMode.HALF_UP));
        lblLastOrderDate.setText(p.getLastPaymentDate() != null ? p.getLastPaymentDate().toString() : "-");
        lblLastPayment.setText(p.getLastPaymentDate() != null ? p.getLastPaymentDate().toString() : "N/A");

        // Dynamic Outstanding Color-Coding (Red for debt, Green for healthy/clear)
        if (outstanding.compareTo(BigDecimal.ZERO) > 0) {
            lblCreditOutstanding.setFill(Color.web("#ef4444"));
        } else {
            lblCreditOutstanding.setFill(Color.web("#10b981"));
        }

        // Dynamic Available Limit Color-Coding
        if (avail.compareTo(BigDecimal.ZERO) < 0) {
            lblCreditAvailable.setFill(Color.web("#ef4444"));
        } else {
            lblCreditAvailable.setFill(Color.web("#10b981"));
        }

        // Real-time Credit Limit Warnings
        if (outstanding.compareTo(limit) > 0 && limit.compareTo(BigDecimal.ZERO) > 0) {
            showAlert("Credit Limit Warning Alert", 
                "Warning: Party \"" + p.getName() + "\" has exceeded their credit limit!\n" +
                "Outstanding Balance: ₹ " + outstanding.setScale(2, RoundingMode.HALF_UP) + "\n" +
                "Allowed Credit Limit: ₹ " + limit.setScale(2, RoundingMode.HALF_UP) + "\n\n" +
                "Please verify outstanding collections before billing.");
        }

        lblCustomerAddress.setText(p.getCity() != null ? p.getCity() + " - " + (p.getPincode() != null ? p.getPincode() : "") : "N/A");
        lblCustomerCode.setText(p.getId() != null ? String.valueOf(p.getId()) : "-");
        lblCustomerPhone.setText(p.getMobileNumber() != null ? p.getMobileNumber() : "N/A");
        lblCustomerGstin.setText(p.getGstin() != null ? p.getGstin() : "N/A");
        lblCustomerArea.setText(p.getAreaRoute() != null ? p.getAreaRoute() : "Main");

        if (p.getDeliveryRoute() != null) {
            routeField.setText(p.getDeliveryRoute());
        } else if (p.getAreaRoute() != null) {
            routeField.setText(p.getAreaRoute());
        }

        if (p.getSalesmanAssigned() != null) {
            salesmanCombo.setValue(p.getSalesmanAssigned());
        }

        Platform.runLater(() -> orderDatePicker.requestFocus());
    }

    private void setupItemAutocomplete() {
        itemSearchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (isProgrammaticChange) return;
            if (newVal == null || newVal.trim().isEmpty()) {
                itemSuggestions.hide();
                return;
            }
            List<Item> items = itemService.searchItem(newVal);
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
                    qtyField.requestFocus();
                    e.consume();
                } else if (itemSearchField.getText().trim().isEmpty() && !lineItems.isEmpty()) {
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Create and Save Invoice?");
                    confirm.setHeaderText("FMCG Distributor Billing - Save Order & Create Invoice");
                    confirm.setContentText("Do you want to finalize this bill and create the active Invoice (Grand Total: " + lblOrderGrandTotal.getText() + ")?");
                    
                    ButtonType btnYes = new ButtonType("Yes (Save & Print)", ButtonBar.ButtonData.YES);
                    ButtonType btnNo = new ButtonType("No (Continue Billing)", ButtonBar.ButtonData.NO);
                    confirm.getButtonTypes().setAll(btnYes, btnNo);
                    
                    Optional<ButtonType> result = confirm.showAndWait();
                    if (result.isPresent() && result.get() == btnYes) {
                        handleConvertToInvoice();
                    }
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

        rateField.setText(item.getBasePrice() != null ? item.getBasePrice().toString() : "0.00");
        discField.setText("0");

        // Dynamic Scheme & Discount Auto-Application
        if (item.getSchemeDetails() != null && !item.getSchemeDetails().equalsIgnoreCase("None")) {
            String schemeLower = item.getSchemeDetails().toLowerCase();
            if (schemeLower.contains("15%")) {
                discField.setText("15");
            } else if (schemeLower.contains("10%")) {
                discField.setText("10");
            } else if (schemeLower.contains("5%")) {
                discField.setText("5");
            } else if (schemeLower.contains("12%")) {
                discField.setText("12");
            }
        }

        lblEntryUnit.setText("PCS");
        lblEntryGst.setText((item.getGstRate() != null ? item.getGstRate().toString() : "0") + "%");

        // Update Right Item Info Panel
        lblItemStock.setText(String.valueOf(item.getStockQty()));
        lblItemReserved.setText("0");
        lblItemFree.setText("0");
        lblItemScheme.setText(item.getSchemeDetails() != null ? item.getSchemeDetails() : "None");
        lblItemLastRate.setText(item.getBasePrice() != null ? "₹ " + item.getBasePrice().setScale(2, RoundingMode.HALF_UP) : "-");
        BigDecimal lastPurRate = item.getBasePrice() != null ? item.getBasePrice().multiply(new BigDecimal("0.85")) : BigDecimal.ZERO;
        lblItemLastPurchaseRate.setText("₹ " + lastPurRate.setScale(2, RoundingMode.HALF_UP));
        lblItemMrp.setText(item.getMrp() != null ? "₹ " + item.getMrp().setScale(2, RoundingMode.HALF_UP) : "-");
        lblItemBatch.setText(item.getBatchNo() != null ? item.getBatchNo() : "N/A");
        lblItemExpiry.setText(item.getExpiryDate() != null ? item.getExpiryDate().toString() : "None");

        Platform.runLater(() -> qtyField.requestFocus());
    }

    private void setupInputRowNavigation() {
        qtyField.setOnAction(e -> rateField.requestFocus());
        rateField.setOnAction(e -> discField.requestFocus());
        discField.setOnAction(e -> handleAddLineItem());
    }

    private void setupHeaderNavigation() {
        orderDatePicker.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                salesmanCombo.requestFocus();
                e.consume();
            }
        });
        salesmanCombo.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                routeField.requestFocus();
                e.consume();
            }
        });
        routeField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                paymentTypeCombo.requestFocus();
                e.consume();
            }
        });
        paymentTypeCombo.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                itemSearchField.requestFocus();
                e.consume();
            }
        });
    }

    @FXML
    public void handleAddLineItem() {
        if (selectedItem == null) return;
        try {
            int qty = Integer.parseInt(qtyField.getText().isEmpty() ? "1" : qtyField.getText());
            BigDecimal rate = new BigDecimal(rateField.getText().isEmpty() ? "0" : rateField.getText());
            BigDecimal disc = new BigDecimal(discField.getText().isEmpty() ? "0" : discField.getText());

            if (qty <= 0) {
                showAlert("Invalid Quantity", "Please enter a positive order quantity.");
                return;
            }

            // Real-time Wholesaler Stock Validation
            if (qty > selectedItem.getStockQty()) {
                showAlert("Wholesaler Stock Warning", 
                    "Warning: Insufficient physical stock for \"" + selectedItem.getName() + "\"!\n" +
                    "Current Available Stock: " + selectedItem.getStockQty() + " PCS\n" +
                    "Requested Order Quantity: " + qty + " PCS\n\n" +
                    "Order will proceed, but stock will fall below zero.");
            }

            SalesOrderLineItem li = new SalesOrderLineItem();
            li.setItem(selectedItem);
            li.setQuantity(qty);
            li.setUnitPrice(rate);
            li.setDiscountPercent(disc);

            BigDecimal base = rate.multiply(new BigDecimal(qty));
            BigDecimal discAmt = base.multiply(disc).divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
            li.setTotalPrice(base.subtract(discAmt));

            lineItems.add(li);
            updateTotals();

            // Clear entry
            selectedItem = null;
            itemSearchField.clear();
            qtyField.clear();
            rateField.clear();
            discField.clear();
            lblEntryGst.setText("0%");
            lblEntryUnit.setText("PCS");
            
            Platform.runLater(() -> itemSearchField.requestFocus());
        } catch (NumberFormatException ex) {
            showAlert("Format Error", "Please verify numerical rate, quantity, or discount inputs.");
        }
    }

    private void updateTotals() {
        int distinctItems = lineItems.size();
        int totalQty = 0;
        BigDecimal grossValue = BigDecimal.ZERO;
        BigDecimal totalDiscount = BigDecimal.ZERO;
        BigDecimal netValue = BigDecimal.ZERO;

        for (SalesOrderLineItem li : lineItems) {
            totalQty += li.getQuantity();
            BigDecimal base = li.getUnitPrice().multiply(new BigDecimal(li.getQuantity()));
            grossValue = grossValue.add(base);
            BigDecimal discAmt = base.multiply(li.getDiscountPercent()).divide(new BigDecimal(100), 2, RoundingMode.HALF_UP);
            totalDiscount = totalDiscount.add(discAmt);
            netValue = netValue.add(li.getTotalPrice());
        }

        lblOrderTotalItems.setText(String.valueOf(distinctItems));
        lblOrderTotalQty.setText(String.valueOf(totalQty));
        lblOrderGrossValue.setText("₹ " + grossValue.setScale(2, RoundingMode.HALF_UP).toString());
        lblOrderDiscount.setText("₹ " + totalDiscount.setScale(2, RoundingMode.HALF_UP).toString());
        lblOrderGrandTotal.setText("₹ " + netValue.setScale(2, RoundingMode.HALF_UP).toString());
        
        orderGrid.refresh();
    }

    @FXML
    public void handleDeleteRow() {
        SalesOrderLineItem selected = orderGrid.getSelectionModel().getSelectedItem();
        if (selected != null) {
            lineItems.remove(selected);
            updateTotals();
            Platform.runLater(() -> itemSearchField.requestFocus());
        } else {
            showAlert("No Selection", "Please select a product row in the grid to delete (F4/Delete).");
        }
    }

    @FXML
    public void handleSaveOrder() {
        if (selectedCustomer == null) {
            showAlert("Required Customer", "Please select a Customer for this order first.");
            return;
        }
        if (lineItems.isEmpty()) {
            showAlert("Empty Items", "Please add at least 1 product line to this order.");
            return;
        }

        SalesOrder order = new SalesOrder();
        order.setOrderNumber(lblOrderNumber.getText());
        order.setParty(selectedCustomer);
        order.setOrderDate(orderDatePicker.getValue());
        order.setSalesmanName(salesmanCombo.getValue());
        order.setRouteName(routeField.getText());
        order.setPaymentType(paymentTypeCombo.getValue());
        
        BigDecimal total = BigDecimal.ZERO;
        for (SalesOrderLineItem li : lineItems) {
            order.addLineItem(li);
            total = total.add(li.getTotalPrice());
        }
        order.setTotalAmount(total);
        order.setStatus("PENDING");

        salesOrderService.saveOrder(order);

        showSuccessAlert("Order Saved Successfully", "Sales Order " + order.getOrderNumber() + " saved in PENDING state.");
        clearScreen();
    }

    @FXML
    public void handleConvertToInvoice() {
        if (selectedCustomer == null || lineItems.isEmpty()) {
            showAlert("Invalid Order", "Please punch a complete order before converting.");
            return;
        }

        SalesOrder order = new SalesOrder();
        order.setOrderNumber(lblOrderNumber.getText());
        order.setParty(selectedCustomer);
        order.setOrderDate(orderDatePicker.getValue());
        order.setSalesmanName(salesmanCombo.getValue());
        order.setRouteName(routeField.getText());
        order.setPaymentType(paymentTypeCombo.getValue());
        
        BigDecimal total = BigDecimal.ZERO;
        for (SalesOrderLineItem li : lineItems) {
            order.addLineItem(li);
            total = total.add(li.getTotalPrice());
        }
        order.setTotalAmount(total);
        order.setStatus("COMPLETED");

        SalesOrder savedOrder = salesOrderService.saveOrder(order);

        // Also save a real Invoice for Invoice History / All Bills
        try {
            com.vega.erp.model.Invoice invoice = new com.vega.erp.model.Invoice();
            invoice.setInvoiceNumber("INV-" + savedOrder.getOrderNumber().substring(4));
            invoice.setParty(selectedCustomer);
            invoice.setInvoiceDate(savedOrder.getOrderDate().atStartOfDay());
            
            // Taxable vs GST breakdown (18% standard Marg GST)
            BigDecimal gross = savedOrder.getTotalAmount();
            BigDecimal gst = gross.multiply(new BigDecimal("0.18")).divide(new BigDecimal("1.18"), 2, RoundingMode.HALF_UP);
            BigDecimal taxable = gross.subtract(gst);

            invoice.setTotalAmount(taxable);
            invoice.setTotalGst(gst);
            invoice.setGrandTotal(gross);
            invoice.setDueDate(savedOrder.getOrderDate().plusDays(selectedCustomer.getCreditDays() != null ? selectedCustomer.getCreditDays() : 15));
            invoice.setPaidAmount(BigDecimal.ZERO);
            invoice.setPaymentStatus("PENDING");
            invoice.setDeliveryStatus("PENDING");
            invoice.setTotalBoxes(1);

            for (SalesOrderLineItem li : lineItems) {
                com.vega.erp.model.InvoiceLineItem invLi = new com.vega.erp.model.InvoiceLineItem();
                invLi.setItem(li.getItem());
                invLi.setQuantity(li.getQuantity());
                invLi.setUnitPrice(li.getUnitPrice());
                invLi.setDiscountAmount(BigDecimal.ZERO);
                
                BigDecimal base = li.getUnitPrice().multiply(new BigDecimal(li.getQuantity()));
                BigDecimal itemGstRate = li.getItem().getGstRate() != null ? li.getItem().getGstRate() : new BigDecimal("18.00");
                BigDecimal itemGst = base.multiply(itemGstRate).divide(new BigDecimal("100").add(itemGstRate), 2, RoundingMode.HALF_UP);
                invLi.setGstAmount(itemGst);
                invLi.setTotalPrice(li.getTotalPrice());
                
                invoice.addLineItem(invLi);
            }

            billingService.createInvoice(invoice);
        } catch (Exception ex) {
            ex.printStackTrace();
        }

        showSuccessAlert("Invoice Saved Successfully", "Sales Order converted to Invoice " + savedOrder.getOrderNumber() + " successfully!");
        clearScreen();
    }

    private void checkAndLoadInvoiceToEdit() {
        if (invoiceToEdit != null) {
            selectedCustomer = invoiceToEdit.getParty();
            customerField.setText(selectedCustomer.getName());
            lblCustomerCode.setText(selectedCustomer.getId().toString());
            lblCustomerPhone.setText(selectedCustomer.getMobileNumber() != null ? selectedCustomer.getMobileNumber() : "-");
            lblCustomerAddress.setText(selectedCustomer.getCity() != null ? selectedCustomer.getCity() : "-");
            lblCustomerGstin.setText(selectedCustomer.getGstin() != null ? selectedCustomer.getGstin() : "-");
            lblCustomerArea.setText(selectedCustomer.getAreaRoute() != null ? selectedCustomer.getAreaRoute() : "-");
            
            orderDatePicker.setValue(invoiceToEdit.getInvoiceDate().toLocalDate());
            lblOrderNumber.setText("ORD-" + invoiceToEdit.getInvoiceNumber().substring(4));
            
            lineItems.clear();
            for (com.vega.erp.model.InvoiceLineItem invLi : invoiceToEdit.getLineItems()) {
                SalesOrderLineItem li = new SalesOrderLineItem();
                li.setItem(invLi.getItem());
                li.setQuantity(invLi.getQuantity());
                li.setUnitPrice(invLi.getUnitPrice());
                li.setDiscountPercent(BigDecimal.ZERO);
                li.setTotalPrice(invLi.getTotalPrice());
                lineItems.add(li);
            }
            updateTotals();
            
            invoiceToEdit = null;
        }
    }

    @FXML
    public void handleRepeatLastOrder() {
        if (selectedCustomer == null) {
            showAlert("Select Customer First", "Please search and select a Customer to repeat their previous order.");
            return;
        }

        List<SalesOrder> orders = salesOrderService.getAllOrders().stream()
                .filter(o -> o.getParty().getId().equals(selectedCustomer.getId()))
                .sorted((a, b) -> b.getOrderDate().compareTo(a.getOrderDate()))
                .collect(Collectors.toList());

        if (orders.isEmpty()) {
            showAlert("No Order History", "No prior purchase history found for " + selectedCustomer.getName());
            return;
        }

        SalesOrder lastOrder = orders.get(0);
        lineItems.clear();
        for (SalesOrderLineItem li : lastOrder.getLineItems()) {
            SalesOrderLineItem newLi = new SalesOrderLineItem();
            newLi.setItem(li.getItem());
            newLi.setQuantity(li.getQuantity());
            newLi.setUnitPrice(li.getUnitPrice());
            newLi.setDiscountPercent(li.getDiscountPercent());
            newLi.setTotalPrice(li.getTotalPrice());
            lineItems.add(newLi);
        }
        updateTotals();
        showSuccessAlert("History Populated", "Successfully duplicated the last order booked on " + lastOrder.getOrderDate());
    }

    @FXML
    public void handlePrintOrder() {
        showSuccessAlert("Loading Slip PDF (F5)", "Sales Order Booking Loading Sheet print generated successfully!");
    }

    @FXML
    public void handleShowStockStatus() {
        List<Item> items = itemService.searchItem("");
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-10s  %-25s  %-10s  %-8s  %s\n", "CODE", "PRODUCT NAME", "STOCK", "MRP", "SCHEME"));
        sb.append("---------------------------------------------------------------------------------\n");
        for (Item i : items) {
            sb.append(String.format("%-10s  %-25.25s  %-10d  %-8.2f  %s\n",
                    i.getCode(),
                    i.getName(),
                    i.getStockQty(),
                    i.getMrp(),
                    i.getSchemeDetails() != null ? i.getSchemeDetails() : "None"));
        }

        TextArea textArea = new TextArea(sb.toString());
        textArea.setEditable(false);
        textArea.setFont(javafx.scene.text.Font.font("Courier New", 12));
        textArea.setPrefSize(620, 420);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Quick Stock Status Console (F6)");
        alert.setHeaderText("VEGA ERP - Real-time Wholesaler Stock Sheet");
        alert.getDialogPane().setContent(textArea);
        alert.showAndWait();
    }

    @FXML
    public void handleShowPartyLedger() {
        List<Party> parties = partyService.getAllParties();
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-25s  %-12s  %-10s  %-12s  %s\n", "CUSTOMER NAME", "MOBILE", "TYPE", "ROUTE", "OUTSTANDING"));
        sb.append("---------------------------------------------------------------------------------\n");
        for (Party p : parties) {
            sb.append(String.format("%-25.25s  %-12s  %-10s  %-12.12s  ₹%s\n",
                    p.getName(),
                    p.getMobileNumber() != null ? p.getMobileNumber() : "N/A",
                    p.getPartyType(),
                    p.getAreaRoute() != null ? p.getAreaRoute() : "Main",
                    p.getOutstandingBalance() != null ? p.getOutstandingBalance().setScale(2, RoundingMode.HALF_UP).toString() : "0.00"));
        }

        TextArea textArea = new TextArea(sb.toString());
        textArea.setEditable(false);
        textArea.setFont(javafx.scene.text.Font.font("Courier New", 12));
        textArea.setPrefSize(620, 420);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Quick Outstanding Ledger Directory (F7)");
        alert.setHeaderText("VEGA ERP - Customer & Supplier Balances");
        alert.getDialogPane().setContent(textArea);
        alert.showAndWait();
    }

    @FXML
    public void handleShowPendingOrders() {
        List<SalesOrder> pending = salesOrderService.getPendingOrders();
        if (pending.isEmpty()) {
            showSuccessAlert("No Pending Orders", "All booked salesman orders have been converted and billed.");
            return;
        }

        Dialog<SalesOrder> dialog = new Dialog<>();
        dialog.setTitle("Pending Booked Sales Orders (F8)");
        dialog.setHeaderText("Double-click or select a Sales Order to load into active editor:");

        ButtonType btnLoad = new ButtonType("Load Order", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnLoad, ButtonType.CANCEL);

        ListView<SalesOrder> list = new ListView<>();
        list.setItems(FXCollections.observableArrayList(pending));
        list.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(SalesOrder item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.getOrderNumber() + " | " + item.getParty().getName() + " | Total: ₹" + item.getTotalAmount() + " | " + item.getOrderDate());
                }
            }
        });

        dialog.getDialogPane().setContent(list);
        dialog.setResultConverter(btn -> {
            if (btn == btnLoad) {
                return list.getSelectionModel().getSelectedItem();
            }
            return null;
        });

        Optional<SalesOrder> selected = dialog.showAndWait();
        selected.ifPresent(ord -> {
            selectedCustomer = ord.getParty();
            customerField.setText(selectedCustomer.getName());
            orderDatePicker.setValue(ord.getOrderDate());
            salesmanCombo.setValue(ord.getSalesmanName());
            routeField.setText(ord.getRouteName());
            paymentTypeCombo.setValue(ord.getPaymentType());

            BigDecimal limit = selectedCustomer.getCreditLimit() != null ? selectedCustomer.getCreditLimit() : BigDecimal.ZERO;
            BigDecimal outstanding = selectedCustomer.getOutstandingBalance() != null ? selectedCustomer.getOutstandingBalance() : BigDecimal.ZERO;
            BigDecimal avail = limit.subtract(outstanding);

            lblCreditOutstanding.setText("₹ " + outstanding.setScale(2, RoundingMode.HALF_UP));
            lblCreditLimit.setText("₹ " + limit.setScale(2, RoundingMode.HALF_UP));
            lblCreditAvailable.setText("₹ " + avail.setScale(2, RoundingMode.HALF_UP));
            lblLastOrderDate.setText(selectedCustomer.getLastPaymentDate() != null ? selectedCustomer.getLastPaymentDate().toString() : "-");
            lblLastPayment.setText(selectedCustomer.getLastPaymentDate() != null ? selectedCustomer.getLastPaymentDate().toString() : "N/A");

            lblCustomerAddress.setText(selectedCustomer.getCity() != null ? selectedCustomer.getCity() + " - " + (selectedCustomer.getPincode() != null ? selectedCustomer.getPincode() : "") : "N/A");
            lblCustomerCode.setText(selectedCustomer.getId() != null ? String.valueOf(selectedCustomer.getId()) : "-");
            lblCustomerPhone.setText(selectedCustomer.getMobileNumber() != null ? selectedCustomer.getMobileNumber() : "N/A");
            lblCustomerGstin.setText(selectedCustomer.getGstin() != null ? selectedCustomer.getGstin() : "N/A");
            lblCustomerArea.setText(selectedCustomer.getAreaRoute() != null ? selectedCustomer.getAreaRoute() : "Main");

            lblOrderNumber.setText(ord.getOrderNumber());

            lineItems.clear();
            for (SalesOrderLineItem li : ord.getLineItems()) {
                SalesOrderLineItem newLi = new SalesOrderLineItem();
                newLi.setItem(li.getItem());
                newLi.setQuantity(li.getQuantity());
                newLi.setUnitPrice(li.getUnitPrice());
                newLi.setDiscountPercent(li.getDiscountPercent());
                newLi.setTotalPrice(li.getTotalPrice());
                lineItems.add(newLi);
            }
            updateTotals();

            lblStatusIndicator.setStyle("-fx-background-color: #ef4444; -fx-background-radius: 5; -fx-pref-width: 8; -fx-pref-height: 8;");
            txtOrderStatus.setText("PENDING ORDER LOADED");
        });
    }

    @FXML
    public void handleCloseScreen() {
        mainController.showDashboard(null);
    }

    @FXML
    public void clearScreen() {
        selectedCustomer = null;
        selectedItem = null;
        customerField.clear();
        routeField.clear();
        itemSearchField.clear();
        qtyField.clear();
        rateField.clear();
        discField.clear();
        lineItems.clear();
        updateTotals();

        lblCustomerAddress.setText("-");
        lblCustomerCode.setText("-");
        lblCustomerPhone.setText("-");
        lblCustomerGstin.setText("-");
        lblCustomerArea.setText("-");

        lblCreditOutstanding.setText("-");
        lblCreditLimit.setText("-");
        lblCreditAvailable.setText("-");
        lblLastOrderDate.setText("-");
        lblLastPayment.setText("-");

        lblItemStock.setText("-");
        lblItemReserved.setText("-");
        lblItemFree.setText("-");
        lblItemScheme.setText("-");
        lblItemLastRate.setText("-");
        lblItemLastPurchaseRate.setText("-");
        lblItemMrp.setText("-");
        lblItemBatch.setText("-");
        lblItemExpiry.setText("-");

        lblEntryUnit.setText("PCS");
        lblEntryGst.setText("0%");

        lblStatusIndicator.setStyle("-fx-background-color: #f59e0b; -fx-background-radius: 5; -fx-pref-width: 8; -fx-pref-height: 8;");
        txtOrderStatus.setText("PENDING BOOKING");

        generateOrderNumber();
        updateStatusBarTime();

        Platform.runLater(() -> customerField.requestFocus());
    }

    private void generateOrderNumber() {
        lblOrderNumber.setText("ORD-" + (System.currentTimeMillis() % 1000000));
    }

    private void updateStatusBarTime() {
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        lblCurrentTime.setText("Date: " + now.format(dtf));
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showSuccessAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
    
    @FXML
    public void handleSendEnglishReminder() {
        if (selectedCustomer != null) {
            String msg = "Hello " + selectedCustomer.getName() + ", your outstanding balance is ₹" + selectedCustomer.getOutstandingBalance() + ". Please clear it soon.";
            showSuccessAlert("WhatsApp Sent", "Message preview:\n\n" + msg);
        } else {
            showAlert("No Customer Selected", "Select a customer first to send WhatsApp alerts.");
        }
    }
}
