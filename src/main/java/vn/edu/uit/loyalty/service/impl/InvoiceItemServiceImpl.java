package vn.edu.uit.loyalty.service.impl;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.InvoiceItem;
import vn.edu.uit.loyalty.repository.InvoiceItemRepository;
import vn.edu.uit.loyalty.service.InvoiceItemService;
import vn.edu.uit.loyalty.service.dto.InvoiceItemDTO;
import vn.edu.uit.loyalty.service.mapper.InvoiceItemMapper;

/**
 * Service Implementation for managing {@link vn.edu.uit.loyalty.domain.InvoiceItem}.
 */
@Service
@Transactional
public class InvoiceItemServiceImpl implements InvoiceItemService {

    private static final Logger LOG = LoggerFactory.getLogger(InvoiceItemServiceImpl.class);

    private final InvoiceItemRepository invoiceItemRepository;

    private final InvoiceItemMapper invoiceItemMapper;

    public InvoiceItemServiceImpl(InvoiceItemRepository invoiceItemRepository, InvoiceItemMapper invoiceItemMapper) {
        this.invoiceItemRepository = invoiceItemRepository;
        this.invoiceItemMapper = invoiceItemMapper;
    }

    @Override
    public InvoiceItemDTO save(InvoiceItemDTO invoiceItemDTO) {
        LOG.debug("Request to save InvoiceItem : {}", invoiceItemDTO);
        InvoiceItem invoiceItem = invoiceItemMapper.toEntity(invoiceItemDTO);
        invoiceItem = invoiceItemRepository.save(invoiceItem);
        return invoiceItemMapper.toDto(invoiceItem);
    }

    @Override
    public InvoiceItemDTO update(InvoiceItemDTO invoiceItemDTO) {
        LOG.debug("Request to update InvoiceItem : {}", invoiceItemDTO);
        InvoiceItem invoiceItem = invoiceItemMapper.toEntity(invoiceItemDTO);
        invoiceItem = invoiceItemRepository.save(invoiceItem);
        return invoiceItemMapper.toDto(invoiceItem);
    }

    @Override
    public Optional<InvoiceItemDTO> partialUpdate(InvoiceItemDTO invoiceItemDTO) {
        LOG.debug("Request to partially update InvoiceItem : {}", invoiceItemDTO);

        return invoiceItemRepository
            .findById(invoiceItemDTO.getId())
            .map(existingInvoiceItem -> {
                invoiceItemMapper.partialUpdate(existingInvoiceItem, invoiceItemDTO);

                return existingInvoiceItem;
            })
            .map(invoiceItemRepository::save)
            .map(invoiceItemMapper::toDto);
    }

    public List<InvoiceItemDTO> findAllWithEagerRelationships() {
        return invoiceItemRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(invoiceItemMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InvoiceItemDTO> findOne(Long id) {
        LOG.debug("Request to get InvoiceItem : {}", id);
        return invoiceItemRepository.findOneWithEagerRelationships(id).map(invoiceItemMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete InvoiceItem : {}", id);
        invoiceItemRepository.deleteById(id);
    }
}
