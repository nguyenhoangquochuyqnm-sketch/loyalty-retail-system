package vn.edu.uit.loyalty.service;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.repository.LedgerRepository;
import vn.edu.uit.loyalty.service.dto.LedgerDTO;
import vn.edu.uit.loyalty.service.mapper.LedgerMapper;

@Service
@Transactional
public class LedgerService {

    private static final Logger LOG = LoggerFactory.getLogger(LedgerService.class);

    @Autowired
    private LedgerRepository ledgerRepository;

    @Autowired
    private LedgerMapper ledgerMapper;

    public LedgerDTO save(LedgerDTO ledgerDTO) {
        LOG.debug("Request to save Ledger : {}", ledgerDTO);
        Ledger ledger = ledgerMapper.toEntity(ledgerDTO);
        ledger = ledgerRepository.save(ledger);
        return ledgerMapper.toDto(ledger);
    }

    public LedgerDTO update(LedgerDTO ledgerDTO) {
        LOG.debug("Request to update Ledger : {}", ledgerDTO);
        Ledger ledger = ledgerMapper.toEntity(ledgerDTO);
        ledger = ledgerRepository.save(ledger);
        return ledgerMapper.toDto(ledger);
    }

    public Optional<LedgerDTO> partialUpdate(LedgerDTO ledgerDTO) {
        LOG.debug("Request to partially update Ledger : {}", ledgerDTO);

        return ledgerRepository
            .findById(ledgerDTO.getId())
            .map(existingLedger -> {
                ledgerMapper.partialUpdate(existingLedger, ledgerDTO);

                return existingLedger;
            })
            .map(ledgerRepository::save)
            .map(ledgerMapper::toDto);
    }

    public Page<LedgerDTO> findAllWithEagerRelationships(Pageable pageable) {
        return ledgerRepository.findAllWithEagerRelationships(pageable).map(ledgerMapper::toDto);
    }

    @Transactional(readOnly = true)
    public Optional<LedgerDTO> findOne(Long id) {
        LOG.debug("Request to get Ledger : {}", id);
        return ledgerRepository.findOneWithEagerRelationships(id).map(ledgerMapper::toDto);
    }

    public void delete(Long id) {
        LOG.debug("Request to delete Ledger : {}", id);
        ledgerRepository.deleteById(id);
    }
}
