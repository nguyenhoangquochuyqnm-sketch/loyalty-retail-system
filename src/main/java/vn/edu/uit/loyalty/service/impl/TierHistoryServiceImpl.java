package vn.edu.uit.loyalty.service.impl;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.TierHistory;
import vn.edu.uit.loyalty.repository.TierHistoryRepository;
import vn.edu.uit.loyalty.service.TierHistoryService;
import vn.edu.uit.loyalty.service.dto.TierHistoryDTO;
import vn.edu.uit.loyalty.service.mapper.TierHistoryMapper;

/**
 * Service Implementation for managing {@link vn.edu.uit.loyalty.domain.TierHistory}.
 */
@Service
@Transactional
public class TierHistoryServiceImpl implements TierHistoryService {

    private static final Logger LOG = LoggerFactory.getLogger(TierHistoryServiceImpl.class);

    private final TierHistoryRepository tierHistoryRepository;

    private final TierHistoryMapper tierHistoryMapper;

    public TierHistoryServiceImpl(TierHistoryRepository tierHistoryRepository, TierHistoryMapper tierHistoryMapper) {
        this.tierHistoryRepository = tierHistoryRepository;
        this.tierHistoryMapper = tierHistoryMapper;
    }

    @Override
    public TierHistoryDTO save(TierHistoryDTO tierHistoryDTO) {
        LOG.debug("Request to save TierHistory : {}", tierHistoryDTO);
        TierHistory tierHistory = tierHistoryMapper.toEntity(tierHistoryDTO);
        tierHistory = tierHistoryRepository.save(tierHistory);
        return tierHistoryMapper.toDto(tierHistory);
    }

    @Override
    public TierHistoryDTO update(TierHistoryDTO tierHistoryDTO) {
        LOG.debug("Request to update TierHistory : {}", tierHistoryDTO);
        TierHistory tierHistory = tierHistoryMapper.toEntity(tierHistoryDTO);
        tierHistory = tierHistoryRepository.save(tierHistory);
        return tierHistoryMapper.toDto(tierHistory);
    }

    @Override
    public Optional<TierHistoryDTO> partialUpdate(TierHistoryDTO tierHistoryDTO) {
        LOG.debug("Request to partially update TierHistory : {}", tierHistoryDTO);

        return tierHistoryRepository
            .findById(tierHistoryDTO.getId())
            .map(existingTierHistory -> {
                tierHistoryMapper.partialUpdate(existingTierHistory, tierHistoryDTO);

                return existingTierHistory;
            })
            .map(tierHistoryRepository::save)
            .map(tierHistoryMapper::toDto);
    }

    public List<TierHistoryDTO> findAllWithEagerRelationships() {
        return tierHistoryRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(tierHistoryMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TierHistoryDTO> findOne(Long id) {
        LOG.debug("Request to get TierHistory : {}", id);
        return tierHistoryRepository.findOneWithEagerRelationships(id).map(tierHistoryMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete TierHistory : {}", id);
        tierHistoryRepository.deleteById(id);
    }
}
