package vn.edu.uit.loyalty.service.impl;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.LedgerAllocation;
import vn.edu.uit.loyalty.repository.LedgerAllocationRepository;
import vn.edu.uit.loyalty.service.LedgerAllocationService;
import vn.edu.uit.loyalty.service.dto.LedgerAllocationDTO;
import vn.edu.uit.loyalty.service.mapper.LedgerAllocationMapper;

/**
 * Service Implementation for managing {@link vn.edu.uit.loyalty.domain.LedgerAllocation}.
 */
@Service
@Transactional
public class LedgerAllocationServiceImpl implements LedgerAllocationService {

    private static final Logger LOG = LoggerFactory.getLogger(LedgerAllocationServiceImpl.class);

    private final LedgerAllocationRepository ledgerAllocationRepository;

    private final LedgerAllocationMapper ledgerAllocationMapper;

    public LedgerAllocationServiceImpl(
        LedgerAllocationRepository ledgerAllocationRepository,
        LedgerAllocationMapper ledgerAllocationMapper
    ) {
        this.ledgerAllocationRepository = ledgerAllocationRepository;
        this.ledgerAllocationMapper = ledgerAllocationMapper;
    }

    @Override
    public LedgerAllocationDTO save(LedgerAllocationDTO ledgerAllocationDTO) {
        LOG.debug("Request to save LedgerAllocation : {}", ledgerAllocationDTO);
        LedgerAllocation ledgerAllocation = ledgerAllocationMapper.toEntity(ledgerAllocationDTO);
        ledgerAllocation = ledgerAllocationRepository.save(ledgerAllocation);
        return ledgerAllocationMapper.toDto(ledgerAllocation);
    }

    @Override
    public LedgerAllocationDTO update(LedgerAllocationDTO ledgerAllocationDTO) {
        LOG.debug("Request to update LedgerAllocation : {}", ledgerAllocationDTO);
        LedgerAllocation ledgerAllocation = ledgerAllocationMapper.toEntity(ledgerAllocationDTO);
        ledgerAllocation = ledgerAllocationRepository.save(ledgerAllocation);
        return ledgerAllocationMapper.toDto(ledgerAllocation);
    }

    @Override
    public Optional<LedgerAllocationDTO> partialUpdate(LedgerAllocationDTO ledgerAllocationDTO) {
        LOG.debug("Request to partially update LedgerAllocation : {}", ledgerAllocationDTO);

        return ledgerAllocationRepository
            .findById(ledgerAllocationDTO.getId())
            .map(existingLedgerAllocation -> {
                ledgerAllocationMapper.partialUpdate(existingLedgerAllocation, ledgerAllocationDTO);

                return existingLedgerAllocation;
            })
            .map(ledgerAllocationRepository::save)
            .map(ledgerAllocationMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LedgerAllocationDTO> findOne(Long id) {
        LOG.debug("Request to get LedgerAllocation : {}", id);
        return ledgerAllocationRepository.findById(id).map(ledgerAllocationMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete LedgerAllocation : {}", id);
        ledgerAllocationRepository.deleteById(id);
    }
}
