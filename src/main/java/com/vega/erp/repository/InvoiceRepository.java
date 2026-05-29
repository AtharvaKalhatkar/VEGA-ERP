package com.vega.erp.repository;

import com.vega.erp.model.Invoice;
import com.vega.erp.model.Party;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    List<Invoice> findByParty(Party party);

    List<Invoice> findByDeliveryStatus(String deliveryStatus);

    @Query("SELECT SUM(i.grandTotal) FROM Invoice i WHERE i.invoiceDate >= :startOfDay")
    BigDecimal sumSalesSince(@Param("startOfDay") LocalDateTime startOfDay);

    @Query("SELECT DISTINCT i FROM Invoice i LEFT JOIN FETCH i.lineItems")
    List<Invoice> findAllWithLineItems();
}
