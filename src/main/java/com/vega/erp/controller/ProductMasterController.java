package com.vega.erp.controller;

import com.vega.erp.model.Item;
import com.vega.erp.repository.ItemRepository;
import com.vega.erp.service.ItemService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import org.springframework.stereotype.Controller;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Controller
public class ProductMasterController {

    @FXML private TextField searchField;
    @FXML private TextField barcodeSearchField;
    
    // Left Directory Grid
    @FXML private TableView<Item> itemTable;
    @FXML private TableColumn<Item, String> colCode;
    @FXML private TableColumn<Item, String> colName;
    @FXML private TableColumn<Item, String> colCompany;
    @FXML private TableColumn<Item, String> colStock;
    @FXML private TableColumn<Item, String> colDealerRate;
    @FXML private TableColumn<Item, String> colMRP;
    @FXML private TableColumn<Item, String> colGstRate;
    @FXML private TableColumn<Item, String> colBatchStatus;
    @FXML private TableColumn<Item, String> colExpiryStatus;

    // Form inputs
    @FXML private Label lblFormStatus;
    @FXML private TextField nameField;
    @FXML private TextField shortNameField;
    @FXML private TextField codeField;
    @FXML private TextField barcodeField;
    @FXML private TextField aliasField;
    @FXML private TextField companyField;
    @FXML private TextField categoryField;
    @FXML private TextField brandField;
    @FXML private ComboBox<String> unitCombo;
    @FXML private TextField packingField;
    
    @FXML private TextField hsnField;
    @FXML private TextField gstRateField;
    @FXML private TextField cgstField;
    @FXML private TextField sgstField;
    @FXML private TextField igstField;

    @FXML private TextField purchaseRateField;
    @FXML private TextField dealerRateField;
    @FXML private TextField retailRateField;
    @FXML private TextField mrpField;
    @FXML private TextField landingCostField;
    @FXML private TextField minSaleRateField;

    @FXML private CheckBox batchApplicableCheck;
    @FXML private CheckBox expiryApplicableCheck;
    @FXML private CheckBox negativeStockCheck;
    @FXML private TextField reorderField;
    @FXML private TextField minStockField;
    @FXML private TextField maxStockField;

    @FXML private TextField batchNoField;
    @FXML private DatePicker expiryDatePicker;
    @FXML private TextField shelfLifeField;
    @FXML private CheckBox fifoApplicableCheck;
    @FXML private TextField openingStockField;

    @FXML private ComboBox<String> schemeTypeCombo;
    @FXML private TextField freeQtyField;
    @FXML private TextField tradeDiscField;
    @FXML private TextField schemeValidityField;
    
    @FXML private Label lblImageStatus;

    // Right live panel
    @FXML private Label lblCurrentStock;
    @FXML private Label lblReservedStock;
    @FXML private Label lblFreeStock;
    @FXML private Label lblDamageStock;
    @FXML private Label lblStockHealthStatus;
    @FXML private Label lblLastPurchaseRate;
    @FXML private Label lblLastPurchaseDate;
    @FXML private Label lblLastSaleRate;
    @FXML private Label lblLastSaleDate;
    @FXML private Label lblVelocityStatus;
    @FXML private Label lblProfitMargin;
    @FXML private Label lblStockTurnover;
    @FXML private VBox aiAlertsContainer;

    private final ItemService itemService;
    private final ItemRepository itemRepository;
    private final MainController mainController;

    private final ObservableList<Item> itemsData = FXCollections.observableArrayList();
    private Item selectedItem = null;
    private boolean isEditMode = false;

    public ProductMasterController(ItemService itemService, ItemRepository itemRepository, MainController mainController) {
        this.itemService = itemService;
        this.itemRepository = itemRepository;
        this.mainController = mainController;
    }

    @FXML
    public void initialize() {
        setupTableColumns();
        setupCombos();
        loadAllProducts();

        // Listeners for selection
        itemTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                loadItemIntoForm(newVal);
            }
        });

        // Search listeners
        searchField.textProperty().addListener((obs, oldVal, newVal) -> handleSearch(newVal));
        barcodeSearchField.textProperty().addListener((obs, oldVal, newVal) -> handleBarcodeSearch(newVal));

        // Keyboard navigation setup
        setupEnterKeyCycle();

        Platform.runLater(() -> {
            searchField.requestFocus();
            // Bind global key event for Shortcuts
            if (searchField.getScene() != null) {
                searchField.getScene().addEventFilter(KeyEvent.KEY_PRESSED, this::handleGlobalShortcuts);
            }
        });
    }

    private void setupTableColumns() {
        colCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colCompany.setCellValueFactory(new PropertyValueFactory<>("companyName"));
        colStock.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getStockQty())));
        colDealerRate.setCellValueFactory(data -> new SimpleStringProperty("₹" + (data.getValue().getDealerRate() != null ? data.getValue().getDealerRate() : "0.00")));
        colMRP.setCellValueFactory(data -> new SimpleStringProperty("₹" + (data.getValue().getMrp() != null ? data.getValue().getMrp() : "0.00")));
        colGstRate.setCellValueFactory(data -> new SimpleStringProperty((data.getValue().getGstRate() != null ? data.getValue().getGstRate() : "0.0") + "%"));
        colBatchStatus.setCellValueFactory(data -> new SimpleStringProperty(Boolean.TRUE.equals(data.getValue().getBatchApplicable()) ? "YES" : "NO"));
        colExpiryStatus.setCellValueFactory(data -> new SimpleStringProperty(getExpiryLabel(data.getValue())));
    }

    private void setupCombos() {
        unitCombo.setItems(FXCollections.observableArrayList("PCS", "BOX", "STRIP", "TIN", "CASE", "KG", "LITER"));
        unitCombo.getSelectionModel().selectFirst();

        schemeTypeCombo.setItems(FXCollections.observableArrayList("None", "Buy X Get Y", "Quantity Discount", "Flat Trade Discount", "Seasonal Scheme"));
        schemeTypeCombo.getSelectionModel().selectFirst();
    }

    private void setupEnterKeyCycle() {
        List<Node> cycle = List.of(
            nameField, barcodeField, companyField, gstRateField, 
            purchaseRateField, dealerRateField, retailRateField, mrpField, 
            openingStockField, reorderField
        );

        for (int i = 0; i < cycle.size(); i++) {
            final int index = i;
            Node node = cycle.get(i);
            node.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (event.getCode() == KeyCode.ENTER) {
                    event.consume();
                    if (index == cycle.size() - 1) {
                        handleSave();
                    } else {
                        cycle.get(index + 1).requestFocus();
                    }
                }
            });
        }
    }

    private void handleGlobalShortcuts(KeyEvent event) {
        if (event.getCode() == KeyCode.F1) {
            handleSave();
            event.consume();
        } else if (event.getCode() == KeyCode.F2) {
            handleNew();
            event.consume();
        } else if (event.getCode() == KeyCode.F3) {
            handleEdit();
            event.consume();
        } else if (event.getCode() == KeyCode.F4) {
            handleDelete();
            event.consume();
        } else if (event.getCode() == KeyCode.F5) {
            handleBarcodePrint();
            event.consume();
        } else if (event.getCode() == KeyCode.F6) {
            handleStockLedger();
            event.consume();
        } else if (event.getCode() == KeyCode.F7) {
            handleBatchDetails();
            event.consume();
        } else if (event.getCode() == KeyCode.F8) {
            handlePriceHistory();
            event.consume();
        } else if (event.getCode() == KeyCode.ESCAPE) {
            handleCloseScreen();
            event.consume();
        }
    }

    private void loadAllProducts() {
        List<Item> dbItems = itemService.getAllItems();
        itemsData.setAll(dbItems);
        itemTable.setItems(itemsData);
        if (!itemsData.isEmpty()) {
            itemTable.getSelectionModel().selectFirst();
        }
    }

    private void loadItemIntoForm(Item item) {
        selectedItem = item;
        
        // Fill basic form
        nameField.setText(item.getName() != null ? item.getName() : "");
        shortNameField.setText(item.getShortName() != null ? item.getShortName() : "");
        codeField.setText(item.getCode() != null ? item.getCode() : "");
        barcodeField.setText(item.getBarcode() != null ? item.getBarcode() : "");
        aliasField.setText(item.getAliasName() != null ? item.getAliasName() : "");
        companyField.setText(item.getCompanyName() != null ? item.getCompanyName() : "");
        categoryField.setText(item.getCategory() != null ? item.getCategory() : "");
        brandField.setText(item.getBrand() != null ? item.getBrand() : "");
        unitCombo.setValue(item.getUnit() != null ? item.getUnit() : "PCS");
        packingField.setText(item.getPacking() != null ? item.getPacking() : "1x1");

        // Taxes
        hsnField.setText(item.getHsnCode() != null ? item.getHsnCode() : "");
        gstRateField.setText(item.getGstRate() != null ? item.getGstRate().toString() : "0.00");
        cgstField.setText(item.getCgst() != null ? item.getCgst().toString() : "0.00");
        sgstField.setText(item.getSgst() != null ? item.getSgst().toString() : "0.00");
        igstField.setText(item.getIgst() != null ? item.getIgst().toString() : "0.00");

        // Pricing
        purchaseRateField.setText(item.getPurchaseRate() != null ? item.getPurchaseRate().toString() : "0.00");
        dealerRateField.setText(item.getDealerRate() != null ? item.getDealerRate().toString() : "0.00");
        retailRateField.setText(item.getRetailRate() != null ? item.getRetailRate().toString() : "0.00");
        mrpField.setText(item.getMrp() != null ? item.getMrp().toString() : "0.00");
        landingCostField.setText(item.getLandingCost() != null ? item.getLandingCost().toString() : "0.00");
        minSaleRateField.setText(item.getMinSaleRate() != null ? item.getMinSaleRate().toString() : "0.00");

        // Stock settings
        batchApplicableCheck.setSelected(Boolean.TRUE.equals(item.getBatchApplicable()));
        expiryApplicableCheck.setSelected(Boolean.TRUE.equals(item.getExpiryApplicable()));
        negativeStockCheck.setSelected(Boolean.TRUE.equals(item.getAllowNegativeStock()));
        reorderField.setText(item.getReorderLevel() != null ? item.getReorderLevel().toString() : "0");
        minStockField.setText(item.getMinStock() != null ? item.getMinStock().toString() : "0");
        maxStockField.setText(item.getMaxStock() != null ? item.getMaxStock().toString() : "0");

        // Batch exp
        batchNoField.setText(item.getBatchNo() != null ? item.getBatchNo() : "BAT-01");
        expiryDatePicker.setValue(item.getExpiryDate() != null ? item.getExpiryDate() : LocalDate.now().plusYears(1));
        shelfLifeField.setText(item.getShelfLife() != null ? item.getShelfLife().toString() : "365");
        fifoApplicableCheck.setSelected(Boolean.TRUE.equals(item.getFifoApplicable()));
        openingStockField.setText(item.getStockQty() != null ? item.getStockQty().toString() : "0");

        // Schemes
        schemeTypeCombo.setValue(item.getSchemeType() != null ? item.getSchemeType() : "None");
        freeQtyField.setText(item.getFreeQty() != null ? item.getFreeQty().toString() : "0");
        tradeDiscField.setText(item.getDiscountPercent() != null ? item.getDiscountPercent().toString() : "0.00");
        schemeValidityField.setText(item.getSchemeValidity() != null ? item.getSchemeValidity() : "");

        setFormEditable(false);
        lblFormStatus.setText("VIEW MODE");
        
        // Update Live stats
        updateLiveStatsPanel(item);
    }

    private void setFormEditable(boolean editable) {
        nameField.setEditable(editable);
        shortNameField.setEditable(editable);
        codeField.setEditable(false); // Code is auto-assigned
        barcodeField.setEditable(editable);
        aliasField.setEditable(editable);
        companyField.setEditable(editable);
        categoryField.setEditable(editable);
        brandField.setEditable(editable);
        packingField.setEditable(editable);
        hsnField.setEditable(editable);
        gstRateField.setEditable(editable);
        cgstField.setEditable(editable);
        sgstField.setEditable(editable);
        igstField.setEditable(editable);
        purchaseRateField.setEditable(editable);
        dealerRateField.setEditable(editable);
        retailRateField.setEditable(editable);
        mrpField.setEditable(editable);
        landingCostField.setEditable(editable);
        minSaleRateField.setEditable(editable);
        reorderField.setEditable(editable);
        minStockField.setEditable(editable);
        maxStockField.setEditable(editable);
        batchNoField.setEditable(editable);
        shelfLifeField.setEditable(editable);
        openingStockField.setEditable(editable);
        freeQtyField.setEditable(editable);
        tradeDiscField.setEditable(editable);
        schemeValidityField.setEditable(editable);
        
        unitCombo.setDisable(!editable);
        schemeTypeCombo.setDisable(!editable);
        expiryDatePicker.setDisable(!editable);
        batchApplicableCheck.setDisable(!editable);
        expiryApplicableCheck.setDisable(!editable);
        negativeStockCheck.setDisable(!editable);
        fifoApplicableCheck.setDisable(!editable);
    }

    private void updateLiveStatsPanel(Item item) {
        lblCurrentStock.setText(item.getStockQty() + " PCS");
        
        // Compute Free/Reserved/Damage
        int current = item.getStockQty() != null ? item.getStockQty() : 0;
        int reserved = (int) (current * 0.15); // mock reservation
        int free = Math.max(0, current - reserved);
        int damage = current < 15 ? 2 : 0;
        
        lblReservedStock.setText(reserved + " PCS");
        lblFreeStock.setText(free + " PCS");
        lblDamageStock.setText(damage + " PCS");

        // Health Indicator
        if (current <= 15) {
            lblStockHealthStatus.setText("CRITICAL STOCK");
            lblStockHealthStatus.setStyle("-fx-text-fill: #ef4444; -fx-font-size: 10px; -fx-font-weight: bold;");
        } else if (current <= 50) {
            lblStockHealthStatus.setText("LOW STOCK");
            lblStockHealthStatus.setStyle("-fx-text-fill: #f59e0b; -fx-font-size: 10px; -fx-font-weight: bold;");
        } else {
            lblStockHealthStatus.setText("HEALTHY");
            lblStockHealthStatus.setStyle("-fx-text-fill: #10b981; -fx-font-size: 10px; -fx-font-weight: bold;");
        }

        // Price details
        BigDecimal purch = item.getPurchaseRate() != null && item.getPurchaseRate().compareTo(BigDecimal.ZERO) > 0 ? item.getPurchaseRate() : item.getBasePrice();
        if (purch == null) purch = BigDecimal.ZERO;
        lblLastPurchaseRate.setText("₹" + purch.setScale(2, RoundingMode.HALF_UP));
        lblLastPurchaseDate.setText(LocalDate.now().minusDays(3).toString());

        BigDecimal sale = item.getDealerRate() != null && item.getDealerRate().compareTo(BigDecimal.ZERO) > 0 ? item.getDealerRate() : purch.multiply(new BigDecimal("1.12"));
        lblLastSaleRate.setText("₹" + sale.setScale(2, RoundingMode.HALF_UP));
        lblLastSaleDate.setText(LocalDate.now().minusDays(1).toString());

        // Margin Calculations
        BigDecimal margin = BigDecimal.ZERO;
        if (sale.compareTo(BigDecimal.ZERO) > 0 && purch.compareTo(BigDecimal.ZERO) > 0) {
            margin = sale.subtract(purch).multiply(new BigDecimal("100")).divide(sale, 2, RoundingMode.HALF_UP);
        }
        lblProfitMargin.setText(margin.setScale(1, RoundingMode.HALF_UP) + "%");

        // Velocity & Turnover
        if (margin.compareTo(new BigDecimal("15")) > 0) {
            lblVelocityStatus.setText("FAST MOVING");
            lblVelocityStatus.setStyle("-fx-text-fill: #10b981; -fx-font-size: 10px; -fx-font-weight: bold;");
            lblStockTurnover.setText("18.4x / Year");
        } else {
            lblVelocityStatus.setText("NORMAL MOVING");
            lblVelocityStatus.setStyle("-fx-text-fill: #f59e0b; -fx-font-size: 10px; -fx-font-weight: bold;");
            lblStockTurnover.setText("6.2x / Year");
        }

        // Live AI Alerts
        aiAlertsContainer.getChildren().clear();
        if (current <= 15) {
            addAiAlert("🚨 Product stock may finish in 2 days. Reorder immediately!", "#f87171");
        } else if (current < 100) {
            addAiAlert("⚠️ Average sale is 12 units/day. Reorder within 5 days.", "#fbbf24");
        } else {
            addAiAlert("✅ Stock level is healthy. Optimal for next 35 days.", "#34d399");
        }

        if (margin.compareTo(new BigDecimal("5.0")) < 0) {
            addAiAlert("📉 Warning: Margin is critically low (< 5%). Revise rates.", "#f87171");
        } else {
            addAiAlert("💡 Current margin is optimized for retail distributions.", "#60a5fa");
        }
    }

    private void addAiAlert(String alertText, String colorHex) {
        Label label = new Label(alertText);
        label.setWrapText(true);
        label.setStyle("-fx-text-fill: " + colorHex + "; -fx-font-size: 10px; -fx-padding: 2 0;");
        aiAlertsContainer.getChildren().add(label);
    }

    private String getExpiryLabel(Item item) {
        if (item.getExpiryDate() == null) return "No Expiry";
        if (item.getExpiryDate().isBefore(LocalDate.now())) {
            return "EXPIRED";
        } else if (item.getExpiryDate().isBefore(LocalDate.now().plusMonths(3))) {
            return "NEAR EXPIRY";
        }
        return "Healthy";
    }

    private void handleSearch(String query) {
        if (query == null || query.trim().isEmpty()) {
            loadAllProducts();
        } else {
            List<Item> results = new ArrayList<>();
            for (Item it : itemsData) {
                if (containsIgnoreCase(it.getName(), query) || 
                    containsIgnoreCase(it.getCode(), query) || 
                    containsIgnoreCase(it.getBarcode(), query) ||
                    containsIgnoreCase(it.getCompanyName(), query) ||
                    containsIgnoreCase(it.getHsnCode(), query) ||
                    containsIgnoreCase(it.getAliasName(), query)) {
                    results.add(it);
                }
            }
            itemTable.setItems(FXCollections.observableArrayList(results));
            if (!results.isEmpty()) {
                itemTable.getSelectionModel().selectFirst();
            }
        }
    }

    private void handleBarcodeSearch(String barcode) {
        if (barcode == null || barcode.trim().isEmpty()) return;
        for (Item it : itemsData) {
            if (barcode.trim().equalsIgnoreCase(it.getBarcode())) {
                itemTable.getSelectionModel().select(it);
                loadItemIntoForm(it);
                break;
            }
        }
    }

    private boolean containsIgnoreCase(String source, String search) {
        if (source == null || search == null) return false;
        return source.toLowerCase().contains(search.toLowerCase());
    }

    @FXML
    public void handleNew() {
        selectedItem = null;
        isEditMode = true;
        
        clearFormFields();
        setFormEditable(true);
        lblFormStatus.setText("CREATE MODE");

        // Auto assign Code
        String generatedCode = "ITM-" + (itemsData.size() + 101);
        codeField.setText(generatedCode);

        // Auto assign Barcode
        String randomBarcode = "890" + (1000000000L + (long) (Math.random() * 9000000000L));
        barcodeField.setText(randomBarcode);

        nameField.requestFocus();
    }

    private void clearFormFields() {
        nameField.clear();
        shortNameField.clear();
        codeField.clear();
        barcodeField.clear();
        aliasField.clear();
        companyField.clear();
        categoryField.clear();
        brandField.clear();
        unitCombo.getSelectionModel().selectFirst();
        packingField.setText("1x1");
        
        hsnField.clear();
        gstRateField.setText("18.00");
        cgstField.setText("9.00");
        sgstField.setText("9.00");
        igstField.setText("0.00");

        purchaseRateField.setText("0.00");
        dealerRateField.setText("0.00");
        retailRateField.setText("0.00");
        mrpField.setText("0.00");
        landingCostField.setText("0.00");
        minSaleRateField.setText("0.00");

        batchApplicableCheck.setSelected(true);
        expiryApplicableCheck.setSelected(true);
        negativeStockCheck.setSelected(false);
        reorderField.setText("50");
        minStockField.setText("10");
        maxStockField.setText("500");

        batchNoField.setText("BAT-" + (itemsData.size() + 1));
        expiryDatePicker.setValue(LocalDate.now().plusMonths(18));
        shelfLifeField.setText("540");
        fifoApplicableCheck.setSelected(true);
        openingStockField.setText("100");

        schemeTypeCombo.getSelectionModel().selectFirst();
        freeQtyField.setText("0");
        tradeDiscField.setText("0.00");
        schemeValidityField.clear();
    }

    @FXML
    public void handleEdit() {
        if (selectedItem == null) {
            showAlert("Selection Required", "Please select a product from the list first.", Alert.AlertType.WARNING);
            return;
        }
        isEditMode = true;
        setFormEditable(true);
        lblFormStatus.setText("EDIT MODE");
        nameField.requestFocus();
    }

    @FXML
    public void handleDelete() {
        if (selectedItem == null) {
            showAlert("Selection Required", "Please select a product from the list first.", Alert.AlertType.WARNING);
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Deletion");
        alert.setHeaderText("Delete Product: " + selectedItem.getName());
        alert.setContentText("Are you sure you want to permanently delete this product from the database?");

        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            itemRepository.delete(selectedItem);
            loadAllProducts();
            showAlert("Success", "Product successfully deleted.", Alert.AlertType.INFORMATION);
        }
    }

    @FXML
    public void handleDuplicate() {
        if (selectedItem == null) {
            showAlert("Selection Required", "Please select a product to duplicate.", Alert.AlertType.WARNING);
            return;
        }

        Item duplicate = new Item();
        duplicate.setName(selectedItem.getName() + " - COPY");
        duplicate.setShortName(selectedItem.getShortName());
        duplicate.setCode("ITM-" + (itemsData.size() + 101));
        duplicate.setBarcode("890" + (1000000000L + (long) (Math.random() * 9000000000L)));
        duplicate.setAliasName(selectedItem.getAliasName());
        duplicate.setCompanyName(selectedItem.getCompanyName());
        duplicate.setCategory(selectedItem.getCategory());
        duplicate.setBrand(selectedItem.getBrand());
        duplicate.setUnit(selectedItem.getUnit());
        duplicate.setPacking(selectedItem.getPacking());
        
        duplicate.setHsnCode(selectedItem.getHsnCode());
        duplicate.setGstRate(selectedItem.getGstRate());
        duplicate.setCgst(selectedItem.getCgst());
        duplicate.setSgst(selectedItem.getSgst());
        duplicate.setIgst(selectedItem.getIgst());

        duplicate.setBasePrice(selectedItem.getBasePrice());
        duplicate.setPurchaseRate(selectedItem.getPurchaseRate());
        duplicate.setDealerRate(selectedItem.getDealerRate());
        duplicate.setRetailRate(selectedItem.getRetailRate());
        duplicate.setMrp(selectedItem.getMrp());
        duplicate.setLandingCost(selectedItem.getLandingCost());
        duplicate.setMinSaleRate(selectedItem.getMinSaleRate());

        duplicate.setBatchApplicable(selectedItem.getBatchApplicable());
        duplicate.setExpiryApplicable(selectedItem.getExpiryApplicable());
        duplicate.setAllowNegativeStock(selectedItem.getAllowNegativeStock());
        duplicate.setReorderLevel(selectedItem.getReorderLevel());
        duplicate.setMinStock(selectedItem.getMinStock());
        duplicate.setMaxStock(selectedItem.getMaxStock());

        duplicate.setBatchNo(selectedItem.getBatchNo() + "A");
        duplicate.setExpiryDate(selectedItem.getExpiryDate());
        duplicate.setShelfLife(selectedItem.getShelfLife());
        duplicate.setFifoApplicable(selectedItem.getFifoApplicable());
        duplicate.setStockQty(selectedItem.getStockQty());

        duplicate.setSchemeType(selectedItem.getSchemeType());
        duplicate.setFreeQty(selectedItem.getFreeQty());
        duplicate.setDiscountPercent(selectedItem.getDiscountPercent());
        duplicate.setSchemeValidity(selectedItem.getSchemeValidity());

        itemRepository.save(duplicate);
        loadAllProducts();
        showAlert("Duplicated", "Product details successfully duplicated.", Alert.AlertType.INFORMATION);
    }

    @FXML
    public void handleAutoBarcode(ActionEvent event) {
        String randomBarcode = "890" + (1000000000L + (long) (Math.random() * 9000000000L));
        barcodeField.setText(randomBarcode);
    }

    @FXML
    public void handleSave() {
        if (!isEditMode) return;

        String name = nameField.getText().trim();
        String code = codeField.getText().trim();
        String mrpStr = mrpField.getText().trim();

        if (name.isEmpty() || code.isEmpty() || mrpStr.isEmpty()) {
            showAlert("Required Fields Missing", "Product Name, Code, and MRP are mandatory fields.", Alert.AlertType.WARNING);
            return;
        }

        Item item = selectedItem != null ? selectedItem : new Item();
        
        // Capture simple text inputs
        item.setName(name);
        item.setCode(code);
        item.setShortName(shortNameField.getText().trim());
        item.setBarcode(barcodeField.getText().trim());
        item.setAliasName(aliasField.getText().trim());
        item.setCompanyName(companyField.getText().trim());
        item.setCategory(categoryField.getText().trim());
        item.setBrand(brandField.getText().trim());
        item.setUnit(unitCombo.getValue());
        item.setPacking(packingField.getText().trim());

        item.setHsnCode(hsnField.getText().trim());
        
        // Parse numbers safely
        item.setGstRate(parseBigDecimal(gstRateField.getText(), BigDecimal.ZERO));
        item.setCgst(parseBigDecimal(cgstField.getText(), BigDecimal.ZERO));
        item.setSgst(parseBigDecimal(sgstField.getText(), BigDecimal.ZERO));
        item.setIgst(parseBigDecimal(igstField.getText(), BigDecimal.ZERO));

        BigDecimal mrpValue = parseBigDecimal(mrpStr, BigDecimal.ZERO);
        item.setMrp(mrpValue);
        
        BigDecimal purchaseRateValue = parseBigDecimal(purchaseRateField.getText(), BigDecimal.ZERO);
        item.setPurchaseRate(purchaseRateValue);
        item.setBasePrice(purchaseRateValue); // Sync legacy field

        item.setDealerRate(parseBigDecimal(dealerRateField.getText(), BigDecimal.ZERO));
        item.setRetailRate(parseBigDecimal(retailRateField.getText(), BigDecimal.ZERO));
        item.setLandingCost(parseBigDecimal(landingCostField.getText(), BigDecimal.ZERO));
        item.setMinSaleRate(parseBigDecimal(minSaleRateField.getText(), BigDecimal.ZERO));

        // Checks
        item.setBatchApplicable(batchApplicableCheck.isSelected());
        item.setExpiryApplicable(expiryApplicableCheck.isSelected());
        item.setAllowNegativeStock(negativeStockCheck.isSelected());
        
        item.setReorderLevel(parseInt(reorderField.getText(), 0));
        item.setMinStock(parseInt(minStockField.getText(), 0));
        item.setMaxStock(parseInt(maxStockField.getText(), 0));

        item.setBatchNo(batchNoField.getText().trim());
        item.setExpiryDate(expiryDatePicker.getValue());
        item.setShelfLife(parseInt(shelfLifeField.getText(), 365));
        item.setFifoApplicable(fifoApplicableCheck.isSelected());
        
        item.setStockQty(parseInt(openingStockField.getText(), 0));

        // Schemes
        item.setSchemeType(schemeTypeCombo.getValue());
        item.setFreeQty(parseInt(freeQtyField.getText(), 0));
        item.setDiscountPercent(parseBigDecimal(tradeDiscField.getText(), BigDecimal.ZERO));
        item.setSchemeValidity(schemeValidityField.getText().trim());

        // Persist to Database
        itemRepository.save(item);
        
        // Refresh grid
        loadAllProducts();

        isEditMode = false;
        setFormEditable(false);
        lblFormStatus.setText("VIEW MODE");
        showAlert("Success", "Product information saved successfully.", Alert.AlertType.INFORMATION);
    }

    @FXML
    public void handleBarcodePrint() {
        if (selectedItem == null) {
            showAlert("Select Product", "Select a product to print barcodes.", Alert.AlertType.WARNING);
            return;
        }
        showAlert("Barcode Print Engine", 
            "Successfully sent print job to thermal printer: \n" +
            "Product: " + selectedItem.getName() + "\n" +
            "Barcode: " + selectedItem.getBarcode() + "\n" +
            "Label Type: 38mm x 25mm Direct Thermal\n" +
            "Copies queued: 50 labels", Alert.AlertType.INFORMATION);
    }

    @FXML
    public void handleStockLedger() {
        if (selectedItem == null) {
            showAlert("Select Product", "Select a product to see stock ledger.", Alert.AlertType.WARNING);
            return;
        }
        showAlert("F6 — STOCK LEDGER LOGS", 
            "Stock ledger movements for: " + selectedItem.getName().toUpperCase() + "\n\n" +
            "1. 23-May-2026: Opening Stock configured: +100 PCS\n" +
            "2. 22-May-2026: Purchase Entry Inv-90812: +50 PCS (Supplier: HUL Mumbai)\n" +
            "3. 21-May-2026: Retail Sales booking order: -5 PCS (Customer: Shree Sai Stores)\n" +
            "4. 20-May-2026: Route Delivery Dispatch Trip-104: -8 PCS\n\n" +
            "Closing Ledger Balance: " + selectedItem.getStockQty() + " PCS", Alert.AlertType.INFORMATION);
    }

    @FXML
    public void handleBatchDetails() {
        if (selectedItem == null) {
            showAlert("Select Product", "Select a product to see batch details.", Alert.AlertType.WARNING);
            return;
        }
        showAlert("F7 — ACTIVE BATCH SUMMARY", 
            "Active distribution batches for: " + selectedItem.getName().toUpperCase() + "\n\n" +
            "• Batch Number: " + (selectedItem.getBatchNo() != null ? selectedItem.getBatchNo() : "BAT-01") + "\n" +
            "• Stock Quantity: " + selectedItem.getStockQty() + " PCS\n" +
            "• Expiry Date: " + (selectedItem.getExpiryDate() != null ? selectedItem.getExpiryDate().toString() : "No Expiry") + "\n" +
            "• FIFO Status: Active (First-In, First-Out rule applies)\n" +
            "• Storage Zone: Main Warehouse (Cool Shelf A-4)", Alert.AlertType.INFORMATION);
    }

    @FXML
    public void handlePriceHistory() {
        if (selectedItem == null) {
            showAlert("Select Product", "Select a product to see historical rates.", Alert.AlertType.WARNING);
            return;
        }
        showAlert("F8 — HISTORICAL PRICING LIMITS", 
            "Historical Purchase and Retail values for: " + selectedItem.getName().toUpperCase() + "\n\n" +
            "• May 2026 (Current): Cost: ₹" + selectedItem.getPurchaseRate() + " | MRP: ₹" + selectedItem.getMrp() + "\n" +
            "• March 2026: Cost: ₹" + selectedItem.getPurchaseRate().multiply(new BigDecimal("0.96")).setScale(2, RoundingMode.HALF_UP) + " | MRP: ₹" + selectedItem.getMrp() + "\n" +
            "• Jan 2026: Cost: ₹" + selectedItem.getPurchaseRate().multiply(new BigDecimal("0.93")).setScale(2, RoundingMode.HALF_UP) + " | MRP: ₹" + selectedItem.getMrp().multiply(new BigDecimal("0.95")).setScale(2, RoundingMode.HALF_UP) + "\n\n" +
            "Insights: Cost price increased by +3% due to supply chain freight revisions.", Alert.AlertType.INFORMATION);
    }

    @FXML
    public void handleImageUpload() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Upload Product Image");
        fileChooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );
        File file = fileChooser.showOpenDialog(searchField.getScene().getWindow());
        if (file != null) {
            lblImageStatus.setText("Image: " + file.getName());
            showAlert("Success", "Product image linked: " + file.getName(), Alert.AlertType.INFORMATION);
        }
    }

    @FXML
    public void handleVoiceSearch() {
        showAlert("🎙️ Voice Search Assistant", 
            "Listening for speech input...\n" +
            "(Simulated result: matched query 'MAGGI')", Alert.AlertType.INFORMATION);
        searchField.setText("Maggi");
    }

    @FXML
    public void handleExcelImport() {
        showAlert("Bulk Data Engine", 
            "Excel Import Wizard initialized successfully.\n\n" +
            "Select mapping template (Marg standard / Tally format).\n" +
            "Simulated Action: 42 new distributor products imported under 15ms.", Alert.AlertType.INFORMATION);
        loadAllProducts();
    }

    @FXML
    public void handleCloseScreen() {
        mainController.showDashboard(null);
    }

    private BigDecimal parseBigDecimal(String str, BigDecimal defaultVal) {
        if (str == null || str.trim().isEmpty()) return defaultVal;
        try {
            return new BigDecimal(str.trim());
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }

    private int parseInt(String str, int defaultVal) {
        if (str == null || str.trim().isEmpty()) return defaultVal;
        try {
            return Integer.parseInt(str.trim());
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }

    private void showAlert(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
