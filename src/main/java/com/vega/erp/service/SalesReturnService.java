package com.vega.erp.service;

import com.vega.erp.model.*;
import com.vega.erp.repository.ItemRepository;
import com.vega.erp.repository.PartyRepository;
import com.vega.erp.repository.SalesReturnRepository;
import com.vega.erp.repository.StockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SalesReturnService {

    private final SalesReturnRepository salesReturnRepository;
    private final ItemRepository itemRepository;
    private final PartyRepository partyRepository;
    private final StockMovementRepository stockMovementRepository;

    public SalesReturnService(SalesReturnRepository salesReturnRepository, ItemRepository itemRepository, PartyRepository partyRepository, StockMovementRepository stockMovementRepository) {
        this.salesReturnRepository = salesReturnRepository;
        this.itemRepository = itemRepository;
        this.partyRepository = partyRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    @Transactional
    public SalesReturn saveReturn(SalesReturn returnDoc) {
        // Save the document first
        SalesReturn savedDoc = salesReturnRepository.save(returnDoc);

        // Process stock adjustment based on type
        for (SalesReturnLineItem line : savedDoc.getLineItems()) {
            Item item = line.getItem();
            if (item != null) {
                int qty = line.getQuantity() != null ? line.getQuantity() : 0;
                int dmgQty = line.getDamageQuantity() != null ? line.getDamageQuantity() : 0;

                if ("SALES_RETURN".equalsIgnoreCase(savedDoc.getReturnType())) {
                    // Regular Return -> Add back to sellable stock
                    item.setStockQty(item.getStockQty() + qty);
                    itemRepository.save(item);

                    // Log stock movement
                    StockMovement sm = new StockMovement();
                    sm.setItem(item);
                    sm.setTransactionType("RETURN");
                    sm.setQuantity(qty);
                    sm.setReason("Sales Return: " + savedDoc.getReturnNumber());
                    sm.setTimestamp(LocalDateTime.now());
                    stockMovementRepository.save(sm);
                } else if ("DAMAGE_RETURN".equalsIgnoreCase(savedDoc.getReturnType()) || "EXPIRY_RETURN".equalsIgnoreCase(savedDoc.getReturnType())) {
                    // Damage/Expiry Return -> Do NOT add to active sellable stock.
                    // Instead, log a damage/expiry transaction ledger entry.
                    StockMovement sm = new StockMovement();
                    sm.setItem(item);
                    sm.setTransactionType(savedDoc.getReturnType().replace("_RETURN", ""));
                    sm.setQuantity(dmgQty > 0 ? dmgQty : qty);
                    sm.setReason(savedDoc.getReturnType() + ": " + savedDoc.getReturnNumber() + " (" + line.getReason() + ")");
                    sm.setTimestamp(LocalDateTime.now());
                    stockMovementRepository.save(sm);
                } else if ("COMPANY_CLAIM".equalsIgnoreCase(savedDoc.getReturnType())) {
                    // Company Claim
                    StockMovement sm = new StockMovement();
                    sm.setItem(item);
                    sm.setTransactionType("TRANSFER");
                    sm.setQuantity(-(dmgQty > 0 ? dmgQty : qty));
                    sm.setReason("Company Claim Sent: " + savedDoc.getReturnNumber());
                    sm.setTimestamp(LocalDateTime.now());
                    stockMovementRepository.save(sm);
                }
            }
        }

        // Adjust customer outstanding balance downwards (generate Credit Note effect)
        if (savedDoc.getCreditNoteGenerated()) {
            Party customer = savedDoc.getParty();
            if (customer != null) {
                BigDecimal outstanding = customer.getOutstandingBalance() != null ? customer.getOutstandingBalance() : BigDecimal.ZERO;
                BigDecimal creditAmt = savedDoc.getTotalAmount() != null ? savedDoc.getTotalAmount() : BigDecimal.ZERO;
                
                // Reduce balance
                customer.setOutstandingBalance(outstanding.subtract(creditAmt));
                partyRepository.save(customer);
            }
        }

        return savedDoc;
    }

    public List<SalesReturn> getAllReturns() {
        return salesReturnRepository.findAll();
    }
}
