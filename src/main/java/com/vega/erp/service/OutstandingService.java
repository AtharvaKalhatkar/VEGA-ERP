package com.vega.erp.service;

import com.vega.erp.model.Invoice;
import com.vega.erp.model.Party;
import com.vega.erp.model.Receipt;
import com.vega.erp.repository.InvoiceRepository;
import com.vega.erp.repository.PartyRepository;
import com.vega.erp.repository.ReceiptRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class OutstandingService {

    private final InvoiceRepository invoiceRepository;
    private final ReceiptRepository receiptRepository;
    private final PartyRepository partyRepository;

    public OutstandingService(InvoiceRepository invoiceRepository, ReceiptRepository receiptRepository, PartyRepository partyRepository) {
        this.invoiceRepository = invoiceRepository;
        this.receiptRepository = receiptRepository;
        this.partyRepository = partyRepository;
    }

    public List<Invoice> getPendingInvoices() {
        return invoiceRepository.findAll().stream()
                .filter(inv -> !"PAID".equals(inv.getPaymentStatus()))
                .toList();
    }

    public BigDecimal getTodayCollections() {
        return receiptRepository.findAll().stream()
                .filter(r -> r.getCollectionDate().equals(LocalDate.now()))
                .map(Receipt::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    public Receipt recordCollection(Receipt receipt) {
        Invoice invoice = receipt.getInvoice();
        if (invoice != null) {
            BigDecimal newPaidAmount = invoice.getPaidAmount().add(receipt.getAmount());
            invoice.setPaidAmount(newPaidAmount);
            if (newPaidAmount.compareTo(invoice.getGrandTotal()) >= 0) {
                invoice.setPaymentStatus("PAID");
            } else {
                invoice.setPaymentStatus("PARTIAL");
            }
            invoiceRepository.save(invoice);
        }

        Party party = receipt.getParty();
        party.setOutstandingBalance(party.getOutstandingBalance().subtract(receipt.getAmount()));
        party.setLastPaymentDate(receipt.getCollectionDate());
        partyRepository.save(party);

        return receiptRepository.save(receipt);
    }
}
