package com.vega.erp.service;

import com.vega.erp.repository.*;
import com.vega.erp.model.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DashboardService {

    private final InvoiceRepository invoiceRepository;
    private final ItemRepository itemRepository;
    private final PartyRepository partyRepository;
    private final ReceiptRepository receiptRepository;
    private final PurchaseRepository purchaseRepository;
    private final DispatchTripRepository dispatchTripRepository;
    private final SalesOrderRepository salesOrderRepository;

    public DashboardService(InvoiceRepository invoiceRepository, 
                            ItemRepository itemRepository, 
                            PartyRepository partyRepository,
                            ReceiptRepository receiptRepository,
                            PurchaseRepository purchaseRepository,
                            DispatchTripRepository dispatchTripRepository,
                            SalesOrderRepository salesOrderRepository) {
        this.invoiceRepository = invoiceRepository;
        this.itemRepository = itemRepository;
        this.partyRepository = partyRepository;
        this.receiptRepository = receiptRepository;
        this.purchaseRepository = purchaseRepository;
        this.dispatchTripRepository = dispatchTripRepository;
        this.salesOrderRepository = salesOrderRepository;
    }

    public long getTotalParties() {
        return partyRepository.count();
    }

    public long getTotalItems() {
        return itemRepository.count();
    }

    public long getTotalInvoices() {
        return invoiceRepository.count();
    }

    public BigDecimal getTodaySales() {
        BigDecimal sum = invoiceRepository.sumSalesSince(LocalDate.now().atStartOfDay());
        return sum != null ? sum : BigDecimal.ZERO;
    }

    // Marg-style redesigned dashboard calculations
    
    public BigDecimal getTodayCollections() {
        LocalDate today = LocalDate.now();
        return receiptRepository.findAll().stream()
                .filter(r -> today.equals(r.getCollectionDate()))
                .map(Receipt::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getOutstandingAmount() {
        return partyRepository.findAll().stream()
                .filter(p -> "CUSTOMER".equalsIgnoreCase(p.getPartyType()))
                .map(p -> p.getOutstandingBalance() != null ? p.getOutstandingBalance() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getTodayPurchases() {
        LocalDate today = LocalDate.now();
        return purchaseRepository.findAll().stream()
                .filter(p -> today.equals(p.getInvoiceDate()))
                .map(Purchase::getGrandTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public long getPendingDeliveriesCount() {
        return invoiceRepository.findAll().stream()
                .filter(i -> "OUT_FOR_DELIVERY".equalsIgnoreCase(i.getDeliveryStatus()) 
                          || "PENDING_DISPATCH".equalsIgnoreCase(i.getDeliveryStatus())
                          || "SHIPPED".equalsIgnoreCase(i.getDeliveryStatus()))
                .count();
    }

    public long getLowStockCount() {
        return itemRepository.findAll().stream()
                .filter(i -> i.getStockQty() != null && i.getStockQty() <= 10)
                .count();
    }

    public long getNearExpiryCount() {
        LocalDate now = LocalDate.now();
        LocalDate nextMonth = now.plusDays(30);
        return itemRepository.findAll().stream()
                .filter(i -> i.getExpiryDate() != null 
                          && !i.getExpiryDate().isBefore(now) 
                          && !i.getExpiryDate().isAfter(nextMonth))
                .count();
    }
}
