package com.vega.erp.controller.api;

import com.vega.erp.model.Invoice;
import com.vega.erp.service.BillingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceApiController {

    private final BillingService billingService;

    public InvoiceApiController(BillingService billingService) {
        this.billingService = billingService;
    }

    @GetMapping
    public ResponseEntity<List<Invoice>> getAllInvoices() {
        List<Invoice> invoices = billingService.getAllInvoices();
        return ResponseEntity.ok(invoices);
    }
}
