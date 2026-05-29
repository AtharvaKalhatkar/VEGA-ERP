package com.vega.erp.service;

import com.vega.erp.model.Party;
import com.vega.erp.repository.PartyRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PartyService {

    private final PartyRepository partyRepository;

    public PartyService(PartyRepository partyRepository) {
        this.partyRepository = partyRepository;
    }

    public List<Party> getAllParties() {
        return partyRepository.findAll();
    }

    public Party saveParty(Party party) {
        return partyRepository.save(party);
    }

    public List<Party> searchParties(String query) {
        return partyRepository.findAll().stream()
                .filter(p -> p.getName().toLowerCase().contains(query.toLowerCase()))
                .toList();
    }

    public java.util.Optional<Party> getPartyById(Long id) {
        return partyRepository.findById(id);
    }
}
