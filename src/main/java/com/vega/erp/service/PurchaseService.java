package com.vega.erp.service;

import com.vega.erp.model.Purchase;
import com.vega.erp.model.PurchaseLineItem;
import com.vega.erp.model.Item;
import com.vega.erp.model.Party;
import com.vega.erp.model.StockMovement;
import com.vega.erp.repository.PurchaseRepository;
import com.vega.erp.repository.StockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.List;

@Service
public class PurchaseService {

    private final PurchaseRepository purchaseRepository;
    private final ItemService itemService;
    private final PartyService partyService;
    private final StockMovementRepository stockMovementRepository;

    public PurchaseService(PurchaseRepository purchaseRepository, ItemService itemService, PartyService partyService, StockMovementRepository stockMovementRepository) {
        this.purchaseRepository = purchaseRepository;
        this.itemService = itemService;
        this.partyService = partyService;
        this.stockMovementRepository = stockMovementRepository;
    }

    @Transactional
    public Purchase savePurchase(Purchase purchase) {
        // Update stock and supplier outstanding balance
        for (PurchaseLineItem lineItem : purchase.getLineItems()) {
            Item item = lineItem.getItem();
            int qty = lineItem.getQuantity() != null ? lineItem.getQuantity() : 0;
            int freeQty = lineItem.getFreeQuantity() != null ? lineItem.getFreeQuantity() : 0;
            int totalInward = qty + freeQty;
            
            item.setStockQty(item.getStockQty() + totalInward);
            // Update batch and expiry info on item for simplicity in this MVP
            if (lineItem.getBatchNo() != null && !lineItem.getBatchNo().isEmpty()) {
                item.setBatchNo(lineItem.getBatchNo());
                item.setExpiryDate(lineItem.getExpiryDate());
            }
            itemService.saveItem(item);

            // Record stock movement
            StockMovement movement = new StockMovement();
            movement.setItem(item);
            movement.setTransactionType("PURCHASE");
            movement.setQuantity(totalInward);
            movement.setReason("Purchase Entry: " + purchase.getSupplierInvoiceNumber());
            movement.setTimestamp(LocalDateTime.now());
            stockMovementRepository.save(movement);
        }

        Party supplier = purchase.getSupplier();
        if (supplier != null) {
            BigDecimal outstanding = supplier.getOutstandingBalance() != null ? supplier.getOutstandingBalance() : BigDecimal.ZERO;
            BigDecimal grandTotal = purchase.getGrandTotal() != null ? purchase.getGrandTotal() : BigDecimal.ZERO;
            supplier.setOutstandingBalance(outstanding.add(grandTotal));
            supplier.setLastPaymentDate(LocalDate.now()); // Update last transaction date
            partyService.saveParty(supplier);
        }

        return purchaseRepository.save(purchase);
    }

    public List<Purchase> getAllPurchases() {
        return purchaseRepository.findAll();
    }
}
