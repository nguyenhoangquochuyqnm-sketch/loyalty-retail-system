package vn.edu.uit.loyalty.service.impl;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.IdempotencyKey;
import vn.edu.uit.loyalty.repository.IdempotencyKeyRepository;
import vn.edu.uit.loyalty.service.IdempotencyKeyService;
import vn.edu.uit.loyalty.service.dto.IdempotencyKeyDTO;
import vn.edu.uit.loyalty.service.mapper.IdempotencyKeyMapper;

/**
 * Service Implementation for managing {@link vn.edu.uit.loyalty.domain.IdempotencyKey}.
 */
@Service
@Transactional
public class IdempotencyKeyServiceImpl implements IdempotencyKeyService {

    private static final Logger LOG = LoggerFactory.getLogger(IdempotencyKeyServiceImpl.class);

    private final IdempotencyKeyRepository idempotencyKeyRepository;

    private final IdempotencyKeyMapper idempotencyKeyMapper;

    public IdempotencyKeyServiceImpl(IdempotencyKeyRepository idempotencyKeyRepository, IdempotencyKeyMapper idempotencyKeyMapper) {
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.idempotencyKeyMapper = idempotencyKeyMapper;
    }

    @Override
    public IdempotencyKeyDTO save(IdempotencyKeyDTO idempotencyKeyDTO) {
        LOG.debug("Request to save IdempotencyKey : {}", idempotencyKeyDTO);
        IdempotencyKey idempotencyKey = idempotencyKeyMapper.toEntity(idempotencyKeyDTO);
        idempotencyKey = idempotencyKeyRepository.save(idempotencyKey);
        return idempotencyKeyMapper.toDto(idempotencyKey);
    }

    @Override
    public IdempotencyKeyDTO update(IdempotencyKeyDTO idempotencyKeyDTO) {
        LOG.debug("Request to update IdempotencyKey : {}", idempotencyKeyDTO);
        IdempotencyKey idempotencyKey = idempotencyKeyMapper.toEntity(idempotencyKeyDTO);
        idempotencyKey = idempotencyKeyRepository.save(idempotencyKey);
        return idempotencyKeyMapper.toDto(idempotencyKey);
    }

    @Override
    public Optional<IdempotencyKeyDTO> partialUpdate(IdempotencyKeyDTO idempotencyKeyDTO) {
        LOG.debug("Request to partially update IdempotencyKey : {}", idempotencyKeyDTO);

        return idempotencyKeyRepository
            .findById(idempotencyKeyDTO.getId())
            .map(existingIdempotencyKey -> {
                idempotencyKeyMapper.partialUpdate(existingIdempotencyKey, idempotencyKeyDTO);

                return existingIdempotencyKey;
            })
            .map(idempotencyKeyRepository::save)
            .map(idempotencyKeyMapper::toDto);
    }

    public List<IdempotencyKeyDTO> findAllWithEagerRelationships() {
        return idempotencyKeyRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(idempotencyKeyMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<IdempotencyKeyDTO> findOne(Long id) {
        LOG.debug("Request to get IdempotencyKey : {}", id);
        return idempotencyKeyRepository.findOneWithEagerRelationships(id).map(idempotencyKeyMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete IdempotencyKey : {}", id);
        idempotencyKeyRepository.deleteById(id);
    }
}
