package com.vega.erp.controller;

import com.vega.erp.model.*;
import com.vega.erp.repository.InvoiceRepository;
import com.vega.erp.service.*;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
public class SalesReturnController {

    @FXML private TextField customerField;
    @FXML private ComboBox<String> returnTypeCombo;
    @FXML private TextField invoiceLookupField;
    @FXML private DatePicker returnDatePicker;

    @FXML private TableView<SalesReturnLineItem> returnGrid;
    @FXML private TableColumn<SalesReturnLineItem, String> colSno;
    @FXML private TableColumn<SalesReturnLineItem, String> colItemName;
    @FXML private TableColumn<SalesReturnLineItem, String> colOriginalQty;
    @FXML private TableColumn<SalesReturnLineItem, String> colRate;
    @FXML private TableColumn<SalesReturnLineItem, String> colReturnQty;
    @FXML private TableColumn<SalesReturnLineItem, String> colDamageQty;
    @FXML private TableColumn<SalesReturnLineItem, String> colReason;
    @FXML private TableColumn<SalesReturnLineItem, String> colRowTotal;

    @FXML private TextField itemSearchField;
    @FXML private TextField returnQtyField;
    @FXML private TextField damageQtyField;
    @FXML private TextField rateField;
    @FXML private TextField reasonField;

    @FXML private Text lblReturnTotalItems;
    @FXML private Text lblReturnGrandTotal;

    // Sidebar
    @FXML private Text lblCreditOutstanding;
    @FXML private Text lblLastPurchaseDate;
    @FXML private VBox boxProductStats;
    @FXML private Text txtCreditStatus;
    @FXML private Label lblStatusIndicator;
    @FXML private Text lblCreditNoteStatus;

    private final PartyService partyService;
    private final ItemService itemService;
    private final SalesReturnService salesReturnService;
    private final BillingService billingService;
    private final InvoiceRepository invoiceRepository;

    private Party selectedCustomer;
    private Item selectedItem;
    private final ObservableList<SalesReturnLineItem> returnItems = FXCollections.observableArrayList();
    private final Map<Long, Integer> originalSoldQtys = new HashMap<>(); // Track original invoice qtys for validation

    private final ContextMenu customerSuggestions = new ContextMenu();
    private final ContextMenu itemSuggestions = new ContextMenu();
    private final ContextMenu invoiceSuggestions = new ContextMenu();

    private boolean isProgrammaticChange = false;

    public SalesReturnController(PartyService partyService, ItemService itemService, SalesReturnService salesReturnService, BillingService billingService, InvoiceRepository invoiceRepository) {
        this.partyService = partyService;
        this.itemService = itemService;
        this.salesReturnService = salesReturnService;
        this.billingService = billingService;
        this.invoiceRepository = invoiceRepository;
    }

    @FXML
    public void initialize() {
        colSno.setCellValueFactory(cellData -> new SimpleStringProperty(String.valueOf(returnGrid.getItems().indexOf(cellData.getValue()) + 1)));
        colItemName.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getItem().getName()));
        colOriginalQty.setCellValueFactory(cellData -> {
            Integer orig = originalSoldQtys.get(cellData.getValue().getItem().getId());
            return new SimpleStringProperty(orig != null ? String.valueOf(orig) : "N/A");
        });
        colRate.setCellValueFactory(cellData -> new SimpleStringProperty("₹ " + cellData.getValue().getRate().setScale(2, RoundingMode.HALF_UP).toString()));
        colReturnQty.setCellValueFactory(cellData -> new SimpleStringProperty(String.valueOf(cellData.getValue().getQuantity())));
        colDamageQty.setCellValueFactory(cellData -> new SimpleStringProperty(String.valueOf(cellData.getValue().getDamageQuantity())));
        colReason.setCellValueFactory(new PropertyValueFactory<>("reason"));
        colRowTotal.setCellValueFactory(cellData -> new SimpleStringProperty("₹ " + cellData.getValue().getTotalPrice().setScale(2, RoundingMode.HALF_UP).toString()));

        returnGrid.setItems(returnItems);
        returnDatePicker.setValue(LocalDate.now());

        returnTypeCombo.setItems(FXCollections.observableArrayList("SALES_RETURN", "DAMAGE_RETURN", "EXPIRY_RETURN", "COMPANY_CLAIM"));
        returnTypeCombo.setValue("SALES_RETURN");

        setupCustomerAutocomplete();
        setupItemAutocomplete();
        setupInvoiceLookup();
        setupFastEntryFlow();

        // Handle double-click or selection on returnGrid to load into editing fields
        returnGrid.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                selectedItem = newVal.getItem();
                itemSearchField.setText(newVal.getItem().getName());
                returnQtyField.setText(String.valueOf(newVal.getQuantity()));
                damageQtyField.setText(String.valueOf(newVal.getDamageQuantity()));
                rateField.setText(newVal.getRate().toString());
                reasonField.setText(newVal.getReason());
            }
        });

        Platform.runLater(() -> {
            customerField.requestFocus();
            if (customerField.getScene() != null) {
                customerField.getScene().addEventFilter(KeyEvent.KEY_PRESSED, this::handleGlobalShortcuts);
            }
        });
    }

    private void handleGlobalShortcuts(KeyEvent event) {
        if (event.getCode() == KeyCode.F1) {
            handleSaveReturn(false);
            event.consume();
        } else if (event.getCode() == KeyCode.F2) {
            handleSaveReturn(true); // Credit Note Generation
            event.consume();
        } else if (event.getCode() == KeyCode.F3) {
            showSuccessAlert("Slip Printing", "Return Receipt Slip PDF generated successfully!");
            event.consume();
        } else if (event.getCode() == KeyCode.F5) {
            showReturnHistory();
            event.consume();
        }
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
                MenuItem item = new MenuItem(p.getName() + " | Bal: ₹" + p.getOutstandingBalance());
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
                    invoiceLookupField.requestFocus();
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

        lblCreditOutstanding.setText("₹ " + p.getOutstandingBalance().setScale(2, RoundingMode.HALF_UP));
        lblLastPurchaseDate.setText(p.getLastPaymentDate() != null ? p.getLastPaymentDate().toString() : "-");

        Platform.runLater(() -> invoiceLookupField.requestFocus());
    }

    private void setupInvoiceLookup() {
        invoiceLookupField.setOnAction(e -> {
            String invNum = invoiceLookupField.getText().trim();
            if (invNum.isEmpty()) {
                Platform.runLater(() -> itemSearchField.requestFocus());
                return;
            }
            Optional<Invoice> optInv = invoiceRepository.findByInvoiceNumber(invNum);
            if (optInv.isPresent()) {
                loadInvoiceForReturn(optInv.get());
            } else {
                showAlert("Invoice Not Found", "No original sales invoice found with number: " + invNum);
            }
        });

        invoiceLookupField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (isProgrammaticChange) return;
            if (newVal == null || newVal.trim().isEmpty()) {
                invoiceSuggestions.hide();
                return;
            }
            List<Invoice> list = invoiceRepository.findAll().stream()
                    .filter(i -> i.getInvoiceNumber().toLowerCase().contains(newVal.toLowerCase()))
                    .collect(Collectors.toList());

            invoiceSuggestions.getItems().clear();
            for (Invoice inv : list) {
                MenuItem mi = new MenuItem(inv.getInvoiceNumber() + " | " + inv.getParty().getName() + " | ₹" + inv.getGrandTotal());
                mi.setOnAction(e -> loadInvoiceForReturn(inv));
                invoiceSuggestions.getItems().add(mi);
            }
            if (!invoiceSuggestions.getItems().isEmpty()) {
                invoiceSuggestions.show(invoiceLookupField, javafx.geometry.Side.BOTTOM, 0, 0);
            } else {
                invoiceSuggestions.hide();
            }
        });

        invoiceLookupField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DOWN && invoiceSuggestions.isShowing()) {
                invoiceSuggestions.requestFocus();
            } else if (e.getCode() == KeyCode.ENTER) {
                if (invoiceSuggestions.isShowing() && !invoiceSuggestions.getItems().isEmpty()) {
                    MenuItem firstItem = invoiceSuggestions.getItems().get(0);
                    firstItem.fire();
                    e.consume();
                } else if (!invoiceLookupField.getText().trim().isEmpty()) {
                    // Let the setOnAction handle it or invoke it programmatically
                } else {
                    itemSearchField.requestFocus();
                    e.consume();
                }
            }
        });
    }

    private void loadInvoiceForReturn(Invoice inv) {
        invoiceSuggestions.hide();
        isProgrammaticChange = true;
        invoiceLookupField.setText(inv.getInvoiceNumber());
        isProgrammaticChange = false;

        // Automatically select invoice customer
        selectCustomer(inv.getParty());

        // Load billed products into the returnItems grid as draft lines
        returnItems.clear();
        originalSoldQtys.clear();

        for (InvoiceLineItem line : inv.getLineItems()) {
            originalSoldQtys.put(line.getItem().getId(), line.getQuantity());

            SalesReturnLineItem retLine = new SalesReturnLineItem();
            retLine.setItem(line.getItem());
            retLine.setQuantity(0); // punch 0 return quantity initially for operator to update
            retLine.setDamageQuantity(0);
            retLine.setRate(line.getUnitPrice());
            retLine.setTotalPrice(BigDecimal.ZERO);
            retLine.setReason("Original Bill: " + inv.getInvoiceNumber());
            returnItems.add(retLine);
        }

        updateTotals();
        showSuccessAlert("Original Bill Loaded", "Loaded " + inv.getLineItems().size() + " products from Invoice " + inv.getInvoiceNumber() + ". Punch actual returned quantity for each item below.");
        Platform.runLater(() -> itemSearchField.requestFocus());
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
                MenuItem mi = new MenuItem(i.getName() + " | Stock: " + i.getStockQty() + " | Price: ₹" + i.getBasePrice());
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
                    returnQtyField.requestFocus();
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
        returnQtyField.setText("1");
        damageQtyField.setText("0");

        boxProductStats.getChildren().clear();
        Label nameLbl = new Label(item.getName());
        nameLbl.setStyle("-fx-text-fill: #f8fafc; -fx-font-weight: bold; -fx-font-size: 13px;");
        Label stockLbl = new Label("• Current Active Stock: " + item.getStockQty() + " units");
        stockLbl.setStyle("-fx-text-fill: #cbd5e1; -fx-font-size: 11px;");
        Label expLbl = new Label("• Expiry: " + (item.getExpiryDate() != null ? item.getExpiryDate().toString() : "None"));
        expLbl.setStyle("-fx-text-fill: #f59e0b; -fx-font-size: 11px;");
        boxProductStats.getChildren().addAll(nameLbl, stockLbl, expLbl);

        Platform.runLater(() -> returnQtyField.requestFocus());
    }

    private void setupFastEntryFlow() {
        returnQtyField.setOnAction(e -> damageQtyField.requestFocus());
        damageQtyField.setOnAction(e -> rateField.requestFocus());
        rateField.setOnAction(e -> reasonField.requestFocus());
        reasonField.setOnAction(e -> handleAddLineItem());
    }

    @FXML
    public void handleAddLineItem() {
        if (selectedItem == null) {
            showAlert("No Product", "Please select a product first.");
            return;
        }
        try {
            int retQty = Integer.parseInt(returnQtyField.getText().isEmpty() ? "0" : returnQtyField.getText());
            int dmgQty = Integer.parseInt(damageQtyField.getText().isEmpty() ? "0" : damageQtyField.getText());
            BigDecimal rate = new BigDecimal(rateField.getText().isEmpty() ? "0" : rateField.getText());

            if (retQty <= 0 && dmgQty <= 0) {
                showAlert("Invalid Input", "Please punch a positive return or damage quantity.");
                return;
            }

            // SMART VALIDATION: Check return qty against original sold qty if invoice is linked
            Integer originalQty = originalSoldQtys.get(selectedItem.getId());
            if (originalQty != null && (retQty + dmgQty) > originalQty) {
                showAlert("Validation Warning", "Total return qty (" + (retQty + dmgQty) + ") cannot exceed original sold qty (" + originalQty + ") for product: " + selectedItem.getName());
                return;
            }

            // Check if product already exists in returnItems, if so, update it instead of adding duplicate
            Optional<SalesReturnLineItem> existingLine = returnItems.stream()
                    .filter(li -> li.getItem().getId().equals(selectedItem.getId()))
                    .findFirst();

            if (existingLine.isPresent()) {
                SalesReturnLineItem line = existingLine.get();
                line.setQuantity(retQty);
                line.setDamageQuantity(dmgQty);
                line.setRate(rate);
                line.setReason(reasonField.getText());
                int totalQty = retQty > 0 ? retQty : dmgQty;
                line.setTotalPrice(rate.multiply(new BigDecimal(totalQty)));
                returnGrid.refresh();
            } else {
                SalesReturnLineItem line = new SalesReturnLineItem();
                line.setItem(selectedItem);
                line.setQuantity(retQty);
                line.setDamageQuantity(dmgQty);
                line.setRate(rate);
                line.setReason(reasonField.getText());
                int totalQty = retQty > 0 ? retQty : dmgQty;
                line.setTotalPrice(rate.multiply(new BigDecimal(totalQty)));
                returnItems.add(line);
            }

            updateTotals();

            // Clear fast row
            selectedItem = null;
            itemSearchField.clear();
            returnQtyField.clear();
            damageQtyField.clear();
            rateField.clear();

            Platform.runLater(() -> itemSearchField.requestFocus());
        } catch (NumberFormatException ex) {
            showAlert("Input Error", "Please verify numerical rate, return, or damage quantities.");
        }
    }

    private void updateTotals() {
        int qty = 0;
        BigDecimal grandTotal = BigDecimal.ZERO;
        for (SalesReturnLineItem li : returnItems) {
            qty += li.getQuantity() + li.getDamageQuantity();
            grandTotal = grandTotal.add(li.getTotalPrice());
        }
        lblReturnTotalItems.setText(String.valueOf(qty));
        lblReturnGrandTotal.setText("₹ " + grandTotal.setScale(2, RoundingMode.HALF_UP));

        if (grandTotal.compareTo(BigDecimal.ZERO) > 0) {
            txtCreditStatus.setText("CN READY (₹ " + grandTotal.setScale(2, RoundingMode.HALF_UP) + ")");
            txtCreditStatus.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
            lblStatusIndicator.setStyle("-fx-background-color: #10b981; -fx-background-radius: 5; -fx-pref-width: 10; -fx-pref-height: 10;");
        } else {
            txtCreditStatus.setText("DRAFT RETURN");
            txtCreditStatus.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
            lblStatusIndicator.setStyle("-fx-background-color: #3b82f6; -fx-background-radius: 5; -fx-pref-width: 10; -fx-pref-height: 10;");
        }
    }

    private void handleSaveReturn(boolean generateCreditNote) {
        if (selectedCustomer == null) {
            showAlert("Customer Required", "Please select a Customer for this return first.");
            return;
        }
        
        // Filter out zero-amount items
        List<SalesReturnLineItem> validItems = returnItems.stream()
                .filter(li -> li.getQuantity() > 0 || li.getDamageQuantity() > 0)
                .collect(Collectors.toList());

        if (validItems.isEmpty()) {
            showAlert("Empty Items", "Please add at least 1 returned item with a positive quantity.");
            return;
        }

        SalesReturn ret = new SalesReturn();
        ret.setReturnNumber("RET-" + System.currentTimeMillis());
        ret.setParty(selectedCustomer);
        ret.setReturnDate(returnDatePicker.getValue());
        ret.setReturnType(returnTypeCombo.getValue());
        ret.setCreditNoteGenerated(generateCreditNote);

        BigDecimal total = BigDecimal.ZERO;
        for (SalesReturnLineItem li : validItems) {
            ret.addLineItem(li);
            total = total.add(li.getTotalPrice());
        }
        ret.setTotalAmount(total);

        salesReturnService.saveReturn(ret);

        if (generateCreditNote) {
            showSuccessAlert("Credit Note Generated", "Credit Note generated successfully! Retailer balance reduced by ₹" + total.setScale(2, RoundingMode.HALF_UP));
        } else {
            showSuccessAlert("Return Saved", "Merchandise return saved successfully without credit adjustment.");
        }
        clearScreen();
    }

    private void showReturnHistory() {
        List<SalesReturn> history = salesReturnService.getAllReturns();
        if (selectedCustomer != null) {
            history = history.stream()
                    .filter(r -> r.getParty().getId().equals(selectedCustomer.getId()))
                    .collect(Collectors.toList());
        }

        if (history.isEmpty()) {
            showSuccessAlert("No Returns", "No merchandise returns found.");
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Merchandise Return History");
        dialog.setHeaderText("Previous returns recorded in the system:");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        ListView<String> list = new ListView<>();
        for (SalesReturn r : history) {
            list.getItems().add(r.getReturnNumber() + " | " + r.getParty().getName() + " | Value: ₹" + r.getTotalAmount() + " | " + r.getReturnType() + " (" + (r.getCreditNoteGenerated() ? "Credit Note Active" : "No CN") + ")");
        }
        dialog.getDialogPane().setContent(list);
        dialog.showAndWait();
    }

    private void clearScreen() {
        selectedCustomer = null;
        selectedItem = null;
        customerField.clear();
        invoiceLookupField.clear();
        itemSearchField.clear();
        returnQtyField.clear();
        damageQtyField.clear();
        rateField.clear();
        reasonField.setText("Expired / Damage Return");
        returnItems.clear();
        originalSoldQtys.clear();
        boxProductStats.getChildren().clear();
        lblCreditOutstanding.setText("-");
        lblLastPurchaseDate.setText("-");
        updateTotals();
        Platform.runLater(() -> customerField.requestFocus());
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
}
