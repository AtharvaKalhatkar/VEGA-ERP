package com.vega.erp.repository;

import com.vega.erp.model.Item;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {
    Optional<Item> findByCode(String code);
    Optional<Item> findByNameIgnoreCase(String name);
    List<Item> findByNameContainingIgnoreCase(String name);
}
