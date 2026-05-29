package com.vega.erp.service;

import com.vega.erp.model.Invoice;
import com.vega.erp.model.InvoiceLineItem;
import com.vega.erp.model.Item;
import com.vega.erp.model.Party;
import com.vega.erp.model.StockMovement;
import com.vega.erp.repository.InvoiceRepository;
import com.vega.erp.repository.ItemRepository;
import com.vega.erp.repository.PartyRepository;
import com.vega.erp.repository.StockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;

@Service
public class BillingService {

    private final InvoiceRepository invoiceRepository;
    private final ItemRepository itemRepository;
    private final PartyRepository partyRepository;
    private final StockMovementRepository stockMovementRepository;

    public BillingService(InvoiceRepository invoiceRepository, ItemRepository itemRepository, PartyRepository partyRepository, StockMovementRepository stockMovementRepository) {
        this.invoiceRepository = invoiceRepository;
        this.itemRepository = itemRepository;
        this.partyRepository = partyRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    public List<Invoice> getAllInvoices() {
        return invoiceRepository.findAllWithLineItems();
    }

    @Transactional
    public Invoice createInvoice(Invoice invoice) {
        // Save the invoice
        Invoice savedInvoice = invoiceRepository.save(invoice);

        // Deduct stock and save stock movement for each line item
        for (InvoiceLineItem lineItem : savedInvoice.getLineItems()) {
            Item item = lineItem.getItem();
            if (item != null) {
                // Deduct stock
                int qty = lineItem.getQuantity() != null ? lineItem.getQuantity() : 0;
                item.setStockQty(item.getStockQty() - qty);
                itemRepository.save(item);

                // Record stock movement
                StockMovement movement = new StockMovement();
                movement.setItem(item);
                movement.setTransactionType("SALE");
                movement.setQuantity(qty);
                movement.setReason("Sales Invoice: " + savedInvoice.getInvoiceNumber());
                movement.setTimestamp(LocalDateTime.now());
                stockMovementRepository.save(movement);
            }
        }

        // Increase customer outstanding balance
        Party customer = savedInvoice.getParty();
        if (customer != null) {
            BigDecimal outstanding = customer.getOutstandingBalance() != null ? customer.getOutstandingBalance() : BigDecimal.ZERO;
            BigDecimal grandTotal = savedInvoice.getGrandTotal() != null ? savedInvoice.getGrandTotal() : BigDecimal.ZERO;
            customer.setOutstandingBalance(outstanding.add(grandTotal));
            customer.setLastPaymentDate(LocalDate.now());
            partyRepository.save(customer);
        }

        return savedInvoice;
    }
}
