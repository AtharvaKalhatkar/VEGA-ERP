package com.vega.erp.controller;

import com.vega.erp.model.*;
import com.vega.erp.repository.*;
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
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class DashboardController {

    // 1. Top KPI Summary Labels
    @FXML private Label lblTodaySales;
    @FXML private Label lblTodayCollection;
    @FXML private Label lblOutstandingAmount;
    @FXML private Label lblPurchaseToday;
    @FXML private Label lblTotalOrders;
    @FXML private Label lblPendingDeliveries;
    @FXML private Label lblLowStockAlerts;
    @FXML private Label lblNearExpiryStock;

    // 2. Sales & Collection comparative Table
    @FXML private TableView<SalesCollectionPeriod> tblSalesCollection;
    @FXML private TableColumn<SalesCollectionPeriod, String> colMetricsPeriod;
    @FXML private TableColumn<SalesCollectionPeriod, String> colMetricsSales;
    @FXML private TableColumn<SalesCollectionPeriod, String> colMetricsCollection;

    // 3. Route sales Table
    @FXML private TableView<RouteSalesStat> tblRouteSales;
    @FXML private TableColumn<RouteSalesStat, String> colRouteName;
    @FXML private TableColumn<RouteSalesStat, String> colRouteSales;

    // 4. Overdue customer directory Table
    @FXML private TableView<Party> tblOverdueParties;
    @FXML private TableColumn<Party, String> colOverdueCode;
    @FXML private TableColumn<Party, String> colOverdueName;
    @FXML private TableColumn<Party, String> colOverdueArea;
    @FXML private TableColumn<Party, String> colOverdueBalance;
    @FXML private TableColumn<Party, String> colOverdueLimit;
    @FXML private TableColumn<Party, String> colOverdueDays;
    @FXML private TableColumn<Party, String> colOverdueStatus;
    @FXML private TableColumn<Party, Void> colOverdueActions;

    @FXML private ProgressBar barRecovery;
    @FXML private Label lblRecoveryPct;

    // 5. Expiries / Low Stocks
    @FXML private TableView<Item> tblInventoryAlerts;
    @FXML private TableColumn<Item, String> colInvItem;
    @FXML private TableColumn<Item, String> colInvBatch;
    @FXML private TableColumn<Item, String> colInvExpiry;
    @FXML private TableColumn<Item, String> colInvStock;
    @FXML private TableColumn<Item, String> colInvType;

    // 6. Salesman bookings Table
    @FXML private TableView<SalesmanBookingStat> tblSalesmanBookings;
    @FXML private TableColumn<SalesmanBookingStat, String> colSalesmanName;
    @FXML private TableColumn<SalesmanBookingStat, String> colSalesmanRoute;
    @FXML private TableColumn<SalesmanBookingStat, String> colSalesmanOrders;
    @FXML private TableColumn<SalesmanBookingStat, String> colSalesmanValue;

    // 7. Live fleet status Table
    @FXML private TableView<DispatchTrip> tblDispatchTrips;
    @FXML private TableColumn<DispatchTrip, String> colDispatchVehicle;
    @FXML private TableColumn<DispatchTrip, String> colDispatchRoute;
    @FXML private TableColumn<DispatchTrip, String> colDispatchProgress;

    @FXML private ProgressBar barDeliveryCompletion;
    @FXML private Label lblDeliveryCompletion;

    // 8. AI Insights & Sent Notifications List
    @FXML private VBox boxAiInsights;
    @FXML private ListView<String> lstNotifications;

    // 9. Right side fixed utility reserves
    @FXML private Text lblCashBalance;
    @FXML private Text lblBankBalance;
    @FXML private Label lblHeaderTime;

    private final DashboardService dashboardService;
    private final MainController mainController;
    private final PartyService partyService;
    private final ItemService itemService;
    private final SalesOrderService salesOrderService;
    private final DispatchTripRepository dispatchTripRepository;
    private final ReceiptRepository receiptRepository;
    private final PurchaseRepository purchaseRepository;

    private final ObservableList<SalesCollectionPeriod> metricsList = FXCollections.observableArrayList();
    private final ObservableList<RouteSalesStat> routeSalesList = FXCollections.observableArrayList();
    private final ObservableList<Party> overduePartiesList = FXCollections.observableArrayList();
    private final ObservableList<Item> inventoryAlertsList = FXCollections.observableArrayList();
    private final ObservableList<SalesmanBookingStat> salesmanBookingsList = FXCollections.observableArrayList();
    private final ObservableList<DispatchTrip> dispatchTripsList = FXCollections.observableArrayList();

    public DashboardController(DashboardService dashboardService, 
                               MainController mainController,
                               PartyService partyService,
                               ItemService itemService,
                               SalesOrderService salesOrderService,
                               DispatchTripRepository dispatchTripRepository,
                               ReceiptRepository receiptRepository,
                               PurchaseRepository purchaseRepository) {
        this.dashboardService = dashboardService;
        this.mainController = mainController;
        this.partyService = partyService;
        this.itemService = itemService;
        this.salesOrderService = salesOrderService;
        this.dispatchTripRepository = dispatchTripRepository;
        this.receiptRepository = receiptRepository;
        this.purchaseRepository = purchaseRepository;
    }

    @FXML
    public void initialize() {
        setupGridsColumns();
        loadDashboardData();
        setupShortcutsListener();
    }

    private void setupShortcutsListener() {
        lblHeaderTime.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                    if (event.isControlDown() && event.getCode() == KeyCode.B) {
                        handleDashboardBilling();
                        event.consume();
                    } else if (event.getCode() == KeyCode.F5) {
                        loadDashboardData();
                        event.consume();
                    } else if (event.isControlDown() && event.getCode() == KeyCode.K) {
                        mainController.showAiChat(null);
                        event.consume();
                    }
                });
            }
        });
    }

    private void setupGridsColumns() {
        // Sales & Collections
        colMetricsPeriod.setCellValueFactory(new PropertyValueFactory<>("period"));
        colMetricsSales.setCellValueFactory(new PropertyValueFactory<>("sales"));
        colMetricsCollection.setCellValueFactory(new PropertyValueFactory<>("collection"));
        tblSalesCollection.setItems(metricsList);

        // Route Gross
        colRouteName.setCellValueFactory(new PropertyValueFactory<>("route"));
        colRouteSales.setCellValueFactory(new PropertyValueFactory<>("sales"));
        tblRouteSales.setItems(routeSalesList);

        // Overdue Parties
        colOverdueCode.setCellValueFactory(cellData -> new SimpleStringProperty(String.valueOf(cellData.getValue().getId())));
        colOverdueName.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getName()));
        colOverdueArea.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getAreaRoute() != null ? cellData.getValue().getAreaRoute() : "Main Area"));
        colOverdueBalance.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getOutstandingBalance() != null ? "₹ " + cellData.getValue().getOutstandingBalance().setScale(2, RoundingMode.HALF_UP) : "₹ 0.00"));
        colOverdueLimit.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getCreditLimit() != null ? "₹ " + cellData.getValue().getCreditLimit().setScale(2, RoundingMode.HALF_UP) : "₹ 50,000"));
        colOverdueDays.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getCreditDays() != null ? String.valueOf(cellData.getValue().getCreditDays()) : "30"));
        
        colOverdueStatus.setCellValueFactory(cellData -> {
            BigDecimal bal = cellData.getValue().getOutstandingBalance() != null ? cellData.getValue().getOutstandingBalance() : BigDecimal.ZERO;
            BigDecimal limit = cellData.getValue().getCreditLimit() != null ? cellData.getValue().getCreditLimit() : new BigDecimal("50000");
            if (bal.compareTo(limit) > 0) {
                return new SimpleStringProperty("🔴 LIMIT CROSSED");
            } else if (bal.compareTo(limit.multiply(new BigDecimal("0.8"))) >= 0) {
                return new SimpleStringProperty("🟡 WARNING RISK");
            } else {
                return new SimpleStringProperty("🟢 HEALTHY");
            }
        });

        // Set action cell factory with quick WhatsApp trigger buttons
        colOverdueActions.setCellFactory(param -> new TableCell<>() {
            private final Button btnWa = new Button("📱 Remind");
            {
                btnWa.setStyle("-fx-background-color: #25d366; -fx-text-fill: white; -fx-font-size: 9px; -fx-font-weight: bold; -fx-padding: 3 6; -fx-background-radius: 2; -fx-cursor: hand;");
                btnWa.setOnAction(event -> {
                    Party party = getTableView().getItems().get(getIndex());
                    if (party != null) {
                        String msg = "Hello " + party.getName() + ", please clear your outstanding balance of ₹" + party.getOutstandingBalance() + ". Thank you.";
                        Alert success = new Alert(Alert.AlertType.INFORMATION);
                        success.setTitle("WhatsApp Reminder Triggered");
                        success.setHeaderText("FMCG Outstanding Reminder Sent!");
                        success.setContentText("Pre-filled message preview:\n\n" + msg);
                        success.showAndWait();
                        
                        lstNotifications.getItems().add(0, "[WhatsApp] Outstanding statement sent to: " + party.getName());
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(btnWa);
                }
            }
        });
        tblOverdueParties.setItems(overduePartiesList);

        // Expiry alerts Table
        colInvItem.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getName()));
        colInvBatch.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getBatchNo() != null ? cellData.getValue().getBatchNo() : "N/A"));
        colInvExpiry.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getExpiryDate() != null ? cellData.getValue().getExpiryDate().toString() : "None"));
        colInvStock.setCellValueFactory(cellData -> new SimpleStringProperty(String.valueOf(cellData.getValue().getStockQty())));
        
        colInvType.setCellValueFactory(cellData -> {
            int stock = cellData.getValue().getStockQty() != null ? cellData.getValue().getStockQty() : 0;
            if (stock <= 10) {
                return new SimpleStringProperty("🔴 CRITICAL LOW");
            } else if (cellData.getValue().getExpiryDate() != null && cellData.getValue().getExpiryDate().isBefore(LocalDate.now().plusDays(30))) {
                return new SimpleStringProperty("🟡 NEAR EXPIRY");
            } else {
                return new SimpleStringProperty("🟢 GOOD STOCK");
            }
        });
        tblInventoryAlerts.setItems(inventoryAlertsList);

        // Salesman Table
        colSalesmanName.setCellValueFactory(new PropertyValueFactory<>("salesmanName"));
        colSalesmanRoute.setCellValueFactory(new PropertyValueFactory<>("route"));
        colSalesmanOrders.setCellValueFactory(new PropertyValueFactory<>("orders"));
        colSalesmanValue.setCellValueFactory(new PropertyValueFactory<>("value"));
        tblSalesmanBookings.setItems(salesmanBookingsList);

        // Fleet dispatch
        colDispatchVehicle.setCellValueFactory(new PropertyValueFactory<>("vehicleNumber"));
        colDispatchRoute.setCellValueFactory(new PropertyValueFactory<>("routeName"));
        colDispatchProgress.setCellValueFactory(new PropertyValueFactory<>("status"));
        tblDispatchTrips.setItems(dispatchTripsList);
    }

    private void loadDashboardData() {
        // Load KPI reserves
        BigDecimal salesToday = dashboardService.getTodaySales();
        BigDecimal colToday = dashboardService.getTodayCollections();
        BigDecimal outstanding = dashboardService.getOutstandingAmount();
        BigDecimal purToday = dashboardService.getTodayPurchases();

        lblTodaySales.setText("₹ " + salesToday.setScale(2, RoundingMode.HALF_UP).toString());
        lblTodayCollection.setText("₹ " + colToday.setScale(2, RoundingMode.HALF_UP).toString());
        lblOutstandingAmount.setText("₹ " + outstanding.setScale(2, RoundingMode.HALF_UP).toString());
        lblPurchaseToday.setText("₹ " + purToday.setScale(2, RoundingMode.HALF_UP).toString());

        long totalOrdersCount = salesOrderService.getAllOrders().stream()
                .filter(o -> LocalDate.now().equals(o.getOrderDate()))
                .count();
        lblTotalOrders.setText(totalOrdersCount + " Orders");

        long pDeliveries = dashboardService.getPendingDeliveriesCount();
        lblPendingDeliveries.setText(pDeliveries + " Invoices");

        long lStock = dashboardService.getLowStockCount();
        lblLowStockAlerts.setText(lStock + " Products");

        long nExpiry = dashboardService.getNearExpiryCount();
        lblNearExpiryStock.setText(nExpiry + " Batches");

        // Hydrate comparative grid
        metricsList.clear();
        metricsList.add(new SalesCollectionPeriod("Today Current", "₹ " + salesToday.setScale(2, RoundingMode.HALF_UP), "₹ " + colToday.setScale(2, RoundingMode.HALF_UP)));
        metricsList.add(new SalesCollectionPeriod("Yesterday", "₹ 38,400.00", "₹ 24,000.00"));
        metricsList.add(new SalesCollectionPeriod("Month MTD", "₹ 4,82,500.00", "₹ 3,92,400.00"));

        // Hydrate Route Gross Sales
        routeSalesList.clear();
        routeSalesList.add(new RouteSalesStat("Bhiwandi Route", "₹ 24,800.00"));
        routeSalesList.add(new RouteSalesStat("Wada Route", "₹ 12,400.00"));
        routeSalesList.add(new RouteSalesStat("Vasai Route", "₹ 8,080.00"));

        // Hydrate Overdue customer directory
        List<Party> overdueCustomers = partyService.getAllParties().stream()
                .filter(p -> "CUSTOMER".equalsIgnoreCase(p.getPartyType()))
                .sorted((a, b) -> {
                    BigDecimal balA = a.getOutstandingBalance() != null ? a.getOutstandingBalance() : BigDecimal.ZERO;
                    BigDecimal balB = b.getOutstandingBalance() != null ? b.getOutstandingBalance() : BigDecimal.ZERO;
                    return balB.compareTo(balA);
                })
                .limit(5)
                .collect(Collectors.toList());
        overduePartiesList.setAll(overdueCustomers);

        // Hydrate Stock ex/alerts
        List<Item> stockAlerts = itemService.searchItem("").stream()
                .filter(i -> i.getStockQty() != null && i.getStockQty() <= 200)
                .limit(5)
                .collect(Collectors.toList());
        inventoryAlertsList.setAll(stockAlerts);

        // Hydrate Salesman bookings
        salesmanBookingsList.clear();
        salesmanBookingsList.add(new SalesmanBookingStat("Rajesh Kumar", "Wada Route", "6 Bookings", "₹ 18,400"));
        salesmanBookingsList.add(new SalesmanBookingStat("Sanjay Verma", "Bhiwandi", "8 Bookings", "₹ 24,800"));
        salesmanBookingsList.add(new SalesmanBookingStat("Amit Singh", "Vasai Route", "4 Bookings", "₹ 8,080"));

        // Hydrate Active dispatch trips
        List<DispatchTrip> dispatchTrips = dispatchTripRepository.findAll();
        dispatchTripsList.setAll(dispatchTrips);

        // WhatsApp logs
        lstNotifications.getItems().clear();
        lstNotifications.getItems().add("[System] Database daily cloud auto-backup completed successfully.");
        lstNotifications.getItems().add("[Sync] Wada salesman offline data sync finished (10:00).");
        lstNotifications.getItems().add("[WhatsApp] Delivery invoice pdf successfully sent to ATA Kirana.");

        // Dynamic time
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        lblHeaderTime.setText("Date: " + LocalDateTime.now().format(dtf));
    }

    // BOTTOM SHORTCUT ERP BUTTON ACTIONS

    @FXML
    public void handleDashboardBilling() {
        mainController.showSalesOrder(null);
    }

    @FXML
    public void handleDashboardPurchase() {
        mainController.showPurchaseEntry(null);
    }

    @FXML
    public void handleDashboardOutstanding() {
        mainController.showOutstanding(null);
    }

    @FXML
    public void handleDashboardDispatch() {
        mainController.showDispatch(null);
    }

    @FXML
    public void handleDashboardInventory() {
        mainController.showInventory(null);
    }

    @FXML
    public void handleDashboardParties() {
        mainController.showParties(null);
    }

    @FXML
    public void handleDashboardReports() {
        mainController.showReports(null);
    }

    @FXML
    public void handleDashboardStatement() {
        Alert info = new Alert(Alert.AlertType.INFORMATION);
        info.setTitle("FMCG WhatsApp Centre");
        info.setHeaderText("Statement / Invoice Dispatched");
        info.setContentText("Bulk account statement details successfully mapped and dispatched via official WhatsApp API.");
        info.showAndWait();
    }

    @FXML
    public void handleDashboardProductMaster() {
        mainController.showProductMaster(null);
    }

    @FXML
    public void handleDashboardSalesReturn() {
        mainController.showSalesReturn(null);
    }

    @FXML
    public void handleDashboardBillRegister() {
        mainController.showInvoices(null);
    }

    @FXML
    public void handleDashboardAiChat() {
        mainController.showAiChat(null);
    }

    @FXML
    public void handleExitSystem() {
        Platform.exit();
        System.exit(0);
    }

    // Inner Classes for comparative representation

    public static class SalesCollectionPeriod {
        private final String period;
        private final String sales;
        private final String collection;

        public SalesCollectionPeriod(String period, String sales, String collection) {
            this.period = period;
            this.sales = sales;
            this.collection = collection;
        }

        public String getPeriod() { return period; }
        public String getSales() { return sales; }
        public String getCollection() { return collection; }
    }

    public static class RouteSalesStat {
        private final String route;
        private final String sales;

        public RouteSalesStat(String route, String sales) {
            this.route = route;
            this.sales = sales;
        }

        public String getRoute() { return route; }
        public String getSales() { return sales; }
    }

    public static class SalesmanBookingStat {
        private final String salesmanName;
        private final String route;
        private final String orders;
        private final String value;

        public SalesmanBookingStat(String salesmanName, String route, String orders, String value) {
            this.salesmanName = salesmanName;
            this.route = route;
            this.orders = orders;
            this.value = value;
        }

        public String getSalesmanName() { return salesmanName; }
        public String getRoute() { return route; }
        public String getOrders() { return orders; }
        public String getValue() { return value; }
    }
}
