package com.vega.erp.service;

import com.vega.erp.model.SalesOrder;
import com.vega.erp.repository.SalesOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class SalesOrderService {

    private final SalesOrderRepository salesOrderRepository;

    public SalesOrderService(SalesOrderRepository salesOrderRepository) {
        this.salesOrderRepository = salesOrderRepository;
    }

    @Transactional
    public SalesOrder saveOrder(SalesOrder order) {
        return salesOrderRepository.save(order);
    }

    public List<SalesOrder> getAllOrders() {
        return salesOrderRepository.findAll();
    }

    public List<SalesOrder> getPendingOrders() {
        return salesOrderRepository.findByStatus("PENDING");
    }

    public Optional<SalesOrder> getOrderById(Long id) {
        return salesOrderRepository.findById(id);
    }

    private SalesOrder activeSalesOrderToConvert;

    public void setActiveSalesOrderToConvert(SalesOrder order) {
        this.activeSalesOrderToConvert = order;
    }

    public SalesOrder pullActiveSalesOrderToConvert() {
        SalesOrder order = this.activeSalesOrderToConvert;
        this.activeSalesOrderToConvert = null;
        return order;
    }
}
