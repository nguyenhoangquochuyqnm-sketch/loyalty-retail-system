package vn.edu.uit.loyalty.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.repository.LedgerAllocationRepository;

/**
 * Service Implementation for managing
 * {@link vn.edu.uit.loyalty.domain.LedgerAllocation}.
 */
@Service
@Transactional
public class LedgerAllocationService {

    private static final Logger LOG = LoggerFactory.getLogger(LedgerAllocationService.class);

    @Autowired
    private LedgerAllocationRepository ledgerAllocationRepository;

    public void delete(Long id) {
        LOG.debug("Request to delete LedgerAllocation : {}", id);
        ledgerAllocationRepository.deleteById(id);
    }
}
