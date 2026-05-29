package com.vega.erp.service;

import com.vega.erp.model.Item;
import com.vega.erp.repository.ItemRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ItemService {

    private final ItemRepository itemRepository;

    public ItemService(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }

    public List<Item> getAllItems() {
        return itemRepository.findAll();
    }

    public Item saveItem(Item item) {
        return itemRepository.save(item);
    }

    public List<Item> searchItem(String query) {
        Optional<Item> itemByCode = itemRepository.findByCode(query);
        if (itemByCode.isPresent()) {
            return List.of(itemByCode.get());
        }
        return itemRepository.findByNameContainingIgnoreCase(query);
    }
}
