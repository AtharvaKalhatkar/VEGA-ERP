package com.vega.erp.repository;

import com.vega.erp.model.DispatchTrip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface DispatchTripRepository extends JpaRepository<DispatchTrip, Long> {
    List<DispatchTrip> findByTripDate(LocalDate tripDate);
}
