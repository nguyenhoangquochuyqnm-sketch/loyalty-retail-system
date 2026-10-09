package vn.edu.uit.loyalty.service.impl;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.InvoiceRuleHit;
import vn.edu.uit.loyalty.repository.InvoiceRuleHitRepository;
import vn.edu.uit.loyalty.service.InvoiceRuleHitService;
import vn.edu.uit.loyalty.service.dto.InvoiceRuleHitDTO;
import vn.edu.uit.loyalty.service.mapper.InvoiceRuleHitMapper;

/**
 * Service Implementation for managing {@link vn.edu.uit.loyalty.domain.InvoiceRuleHit}.
 */
@Service
@Transactional
public class InvoiceRuleHitServiceImpl implements InvoiceRuleHitService {

    private static final Logger LOG = LoggerFactory.getLogger(InvoiceRuleHitServiceImpl.class);

    private final InvoiceRuleHitRepository invoiceRuleHitRepository;

    private final InvoiceRuleHitMapper invoiceRuleHitMapper;

    public InvoiceRuleHitServiceImpl(InvoiceRuleHitRepository invoiceRuleHitRepository, InvoiceRuleHitMapper invoiceRuleHitMapper) {
        this.invoiceRuleHitRepository = invoiceRuleHitRepository;
        this.invoiceRuleHitMapper = invoiceRuleHitMapper;
    }

    @Override
    public InvoiceRuleHitDTO save(InvoiceRuleHitDTO invoiceRuleHitDTO) {
        LOG.debug("Request to save InvoiceRuleHit : {}", invoiceRuleHitDTO);
        InvoiceRuleHit invoiceRuleHit = invoiceRuleHitMapper.toEntity(invoiceRuleHitDTO);
        invoiceRuleHit = invoiceRuleHitRepository.save(invoiceRuleHit);
        return invoiceRuleHitMapper.toDto(invoiceRuleHit);
    }

    @Override
    public InvoiceRuleHitDTO update(InvoiceRuleHitDTO invoiceRuleHitDTO) {
        LOG.debug("Request to update InvoiceRuleHit : {}", invoiceRuleHitDTO);
        InvoiceRuleHit invoiceRuleHit = invoiceRuleHitMapper.toEntity(invoiceRuleHitDTO);
        invoiceRuleHit = invoiceRuleHitRepository.save(invoiceRuleHit);
        return invoiceRuleHitMapper.toDto(invoiceRuleHit);
    }

    @Override
    public Optional<InvoiceRuleHitDTO> partialUpdate(InvoiceRuleHitDTO invoiceRuleHitDTO) {
        LOG.debug("Request to partially update InvoiceRuleHit : {}", invoiceRuleHitDTO);

        return invoiceRuleHitRepository
            .findById(invoiceRuleHitDTO.getId())
            .map(existingInvoiceRuleHit -> {
                invoiceRuleHitMapper.partialUpdate(existingInvoiceRuleHit, invoiceRuleHitDTO);

                return existingInvoiceRuleHit;
            })
            .map(invoiceRuleHitRepository::save)
            .map(invoiceRuleHitMapper::toDto);
    }

    public List<InvoiceRuleHitDTO> findAllWithEagerRelationships() {
        return invoiceRuleHitRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(invoiceRuleHitMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InvoiceRuleHitDTO> findOne(Long id) {
        LOG.debug("Request to get InvoiceRuleHit : {}", id);
        return invoiceRuleHitRepository.findOneWithEagerRelationships(id).map(invoiceRuleHitMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete InvoiceRuleHit : {}", id);
        invoiceRuleHitRepository.deleteById(id);
    }
}
