package com.vega.erp.controller;

import com.vega.erp.model.Invoice;
import com.vega.erp.model.Party;
import com.vega.erp.model.Receipt;
import com.vega.erp.service.OutstandingService;
import com.vega.erp.service.PartyService;
import com.vega.erp.service.WhatsAppService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.text.Text;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Controller
public class OutstandingController {

    @FXML private TextField partySearchField;
    @FXML private Text lblTotalOutstanding;
    @FXML private Text lblCreditLimit;
    @FXML private Text lblAvailableCredit;
    @FXML private Text lblLastPaymentDate;

    @FXML private TableView<Invoice> outstandingGrid;
    @FXML private TableColumn<Invoice, String> colInvNo;
    @FXML private TableColumn<Invoice, String> colDate;
    @FXML private TableColumn<Invoice, String> colAmount;
    @FXML private TableColumn<Invoice, String> colPaid;
    @FXML private TableColumn<Invoice, String> colBalance;
    @FXML private TableColumn<Invoice, String> colDueDate;
    @FXML private TableColumn<Invoice, String> colStatus;

    @FXML private TextField collectionAmountField;
    @FXML private ComboBox<String> paymentModeCombo;
    @FXML private TextField referenceField;

    @FXML private Text lblReceivableToday;
    @FXML private Text lblCollectionToday;

    private final PartyService partyService;
    private final OutstandingService outstandingService;
    private final WhatsAppService whatsAppService;

    private Party selectedParty;
    private ObservableList<Invoice> invoiceList = FXCollections.observableArrayList();
    private ContextMenu partySuggestions = new ContextMenu();
    private boolean isProgrammaticChange = false;

    public OutstandingController(PartyService partyService, OutstandingService outstandingService, WhatsAppService whatsAppService) {
        this.partyService = partyService;
        this.outstandingService = outstandingService;
        this.whatsAppService = whatsAppService;
    }

    @FXML
    public void initialize() {
        setupColumns();
        outstandingGrid.setItems(invoiceList);
        paymentModeCombo.setItems(FXCollections.observableArrayList("CASH", "UPI", "CHEQUE", "BANK TRANSFER"));
        paymentModeCombo.setValue("CASH");

        setupPartyAutocomplete();
        loadAllPending();

        Platform.runLater(() -> partySearchField.requestFocus());

        outstandingGrid.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null) {
                BigDecimal total = newSel.getGrandTotal() != null ? newSel.getGrandTotal() : BigDecimal.ZERO;
                BigDecimal paid = newSel.getPaidAmount() != null ? newSel.getPaidAmount() : BigDecimal.ZERO;
                BigDecimal balance = total.subtract(paid);
                collectionAmountField.setText(balance.toString());
            }
        });

        outstandingGrid.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                collectionAmountField.requestFocus();
                e.consume();
            }
        });

        // Fast Collection Enter workflow
        collectionAmountField.setOnAction(e -> paymentModeCombo.requestFocus());
        paymentModeCombo.setOnAction(e -> referenceField.requestFocus());
        referenceField.setOnAction(e -> handleRecordCollection());
    }

    private void setupColumns() {
        colInvNo.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getInvoiceNumber()));
        colDate.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getInvoiceDate() != null ? data.getValue().getInvoiceDate().toLocalDate().toString() : ""));
        colAmount.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getGrandTotal() != null ? data.getValue().getGrandTotal().toString() : "0.00"));
        colPaid.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getPaidAmount() != null ? data.getValue().getPaidAmount().toString() : "0.00"));
        colBalance.setCellValueFactory(data -> {
            BigDecimal total = data.getValue().getGrandTotal() != null ? data.getValue().getGrandTotal() : BigDecimal.ZERO;
            BigDecimal paid = data.getValue().getPaidAmount() != null ? data.getValue().getPaidAmount() : BigDecimal.ZERO;
            BigDecimal bal = total.subtract(paid);
            return new SimpleStringProperty(bal.toString());
        });
        colDueDate.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getDueDate() != null ? data.getValue().getDueDate().toString() : ""));
        colStatus.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getPaymentStatus()));
    }

    private void loadAllPending() {
        List<Invoice> pending = outstandingService.getPendingInvoices();
        invoiceList.setAll(pending);
        calculateAnalytics(pending);
    }

    private void calculateAnalytics(List<Invoice> pending) {
        BigDecimal totalReceivable = pending.stream()
                .map(inv -> {
                    BigDecimal total = inv.getGrandTotal() != null ? inv.getGrandTotal() : BigDecimal.ZERO;
                    BigDecimal paid = inv.getPaidAmount() != null ? inv.getPaidAmount() : BigDecimal.ZERO;
                    return total.subtract(paid);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        lblReceivableToday.setText("₹ " + totalReceivable);

        BigDecimal totalCollection = outstandingService.getTodayCollections();
        lblCollectionToday.setText("₹ " + (totalCollection != null ? totalCollection : BigDecimal.ZERO));
    }

    private void setupPartyAutocomplete() {
        partySearchField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (isProgrammaticChange) return;
            if (newValue == null || newValue.trim().isEmpty()) {
                partySuggestions.hide();
                loadAllPending();
                selectedParty = null;
                resetPartySummary();
                return;
            }
            List<Party> parties = partyService.searchParties(newValue).stream()
                    .filter(p -> "CUSTOMER".equalsIgnoreCase(p.getPartyType()))
                    .collect(Collectors.toList());
            partySuggestions.getItems().clear();
            for (Party p : parties) {
                MenuItem item = new MenuItem(p.getName() + " | Bal: ₹" + p.getOutstandingBalance());
                item.setOnAction(e -> selectParty(p));
                partySuggestions.getItems().add(item);
            }
            if (!partySuggestions.getItems().isEmpty()) {
                partySuggestions.show(partySearchField, javafx.geometry.Side.BOTTOM, 0, 0);
            } else {
                partySuggestions.hide();
            }
        });

        partySearchField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DOWN && partySuggestions.isShowing()) {
                partySuggestions.requestFocus();
            } else if (e.getCode() == KeyCode.ENTER) {
                if (partySuggestions.isShowing() && !partySuggestions.getItems().isEmpty()) {
                    MenuItem firstItem = partySuggestions.getItems().get(0);
                    firstItem.fire();
                    e.consume();
                } else if (selectedParty != null) {
                    if (!invoiceList.isEmpty()) {
                        outstandingGrid.getSelectionModel().selectFirst();
                        outstandingGrid.requestFocus();
                    } else {
                        collectionAmountField.requestFocus();
                    }
                    e.consume();
                }
            }
        });
    }

    private void selectParty(Party party) {
        selectedParty = party;
        isProgrammaticChange = true;
        partySearchField.setText(party.getName());
        isProgrammaticChange = false;
        partySuggestions.hide();

        lblTotalOutstanding.setText("₹ " + party.getOutstandingBalance());
        lblCreditLimit.setText("₹ " + party.getCreditLimit());
        BigDecimal available = party.getCreditLimit().subtract(party.getOutstandingBalance());
        lblAvailableCredit.setText("₹ " + available);
        lblLastPaymentDate.setText(party.getLastPaymentDate() != null ? party.getLastPaymentDate().toString() : "-");

        // Filter grid
        List<Invoice> partyInvoices = outstandingService.getPendingInvoices().stream()
                .filter(i -> i.getParty().getId().equals(party.getId()))
                .collect(Collectors.toList());
        invoiceList.setAll(partyInvoices);

        if (!invoiceList.isEmpty()) {
            outstandingGrid.getSelectionModel().selectFirst();
            outstandingGrid.requestFocus();
        }
    }

    private void resetPartySummary() {
        lblTotalOutstanding.setText("₹ 0.00");
        lblCreditLimit.setText("₹ 0.00");
        lblAvailableCredit.setText("₹ 0.00");
        lblLastPaymentDate.setText("-");
    }

    @FXML
    public void handleRecordCollection() {
        Invoice selectedInv = outstandingGrid.getSelectionModel().getSelectedItem();
        if (selectedParty == null && selectedInv == null) {
            new Alert(Alert.AlertType.ERROR, "Please select an invoice or party!").show();
            return;
        }

        try {
            BigDecimal amt = new BigDecimal(collectionAmountField.getText());
            Receipt r = new Receipt();
            r.setAmount(amt);
            r.setCollectionDate(LocalDate.now());
            r.setPaymentMode(paymentModeCombo.getValue());
            r.setReferenceNumber(referenceField.getText());
            r.setInvoice(selectedInv);
            r.setParty(selectedInv != null ? selectedInv.getParty() : selectedParty);

            outstandingService.recordCollection(r);

            new Alert(Alert.AlertType.INFORMATION, "Collection Recorded Successfully!").showAndWait();

            // Refresh
            collectionAmountField.clear();
            referenceField.clear();
            if (selectedParty != null) {
                // Refresh party
                selectParty(partyService.getPartyById(selectedParty.getId()).orElse(selectedParty));
            } else {
                loadAllPending();
            }
            Platform.runLater(() -> partySearchField.requestFocus());

        } catch (Exception ex) {
            new Alert(Alert.AlertType.ERROR, "Invalid collection amount!").show();
        }
    }

    @FXML
    public void handleSendReminder() {
        Invoice selectedInv = outstandingGrid.getSelectionModel().getSelectedItem();
        if (selectedInv == null) {
            new Alert(Alert.AlertType.WARNING, "Please select an invoice to send a reminder!").show();
            return;
        }
        
        whatsAppService.sendPaymentReminder(selectedInv);
    }
}
