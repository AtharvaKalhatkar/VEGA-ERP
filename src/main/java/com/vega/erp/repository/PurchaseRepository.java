package com.vega.erp.repository;

import com.vega.erp.model.Purchase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseRepository extends JpaRepository<Purchase, Long> {
    List<Purchase> findBySupplierId(Long supplierId);
    Purchase findBySupplierInvoiceNumber(String supplierInvoiceNumber);
}
