package vn.edu.uit.loyalty.service.impl;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.EarningRule;
import vn.edu.uit.loyalty.repository.EarningRuleRepository;
import vn.edu.uit.loyalty.service.EarningRuleService;
import vn.edu.uit.loyalty.service.dto.EarningRuleDTO;
import vn.edu.uit.loyalty.service.mapper.EarningRuleMapper;

/**
 * Service Implementation for managing {@link vn.edu.uit.loyalty.domain.EarningRule}.
 */
@Service
@Transactional
public class EarningRuleServiceImpl implements EarningRuleService {

    private static final Logger LOG = LoggerFactory.getLogger(EarningRuleServiceImpl.class);

    private final EarningRuleRepository earningRuleRepository;

    private final EarningRuleMapper earningRuleMapper;

    public EarningRuleServiceImpl(EarningRuleRepository earningRuleRepository, EarningRuleMapper earningRuleMapper) {
        this.earningRuleRepository = earningRuleRepository;
        this.earningRuleMapper = earningRuleMapper;
    }

    @Override
    public EarningRuleDTO save(EarningRuleDTO earningRuleDTO) {
        LOG.debug("Request to save EarningRule : {}", earningRuleDTO);
        EarningRule earningRule = earningRuleMapper.toEntity(earningRuleDTO);
        earningRule = earningRuleRepository.save(earningRule);
        return earningRuleMapper.toDto(earningRule);
    }

    @Override
    public EarningRuleDTO update(EarningRuleDTO earningRuleDTO) {
        LOG.debug("Request to update EarningRule : {}", earningRuleDTO);
        EarningRule earningRule = earningRuleMapper.toEntity(earningRuleDTO);
        earningRule = earningRuleRepository.save(earningRule);
        return earningRuleMapper.toDto(earningRule);
    }

    @Override
    public Optional<EarningRuleDTO> partialUpdate(EarningRuleDTO earningRuleDTO) {
        LOG.debug("Request to partially update EarningRule : {}", earningRuleDTO);

        return earningRuleRepository
            .findById(earningRuleDTO.getId())
            .map(existingEarningRule -> {
                earningRuleMapper.partialUpdate(existingEarningRule, earningRuleDTO);

                return existingEarningRule;
            })
            .map(earningRuleRepository::save)
            .map(earningRuleMapper::toDto);
    }

    public Page<EarningRuleDTO> findAllWithEagerRelationships(Pageable pageable) {
        return earningRuleRepository.findAllWithEagerRelationships(pageable).map(earningRuleMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EarningRuleDTO> findOne(Long id) {
        LOG.debug("Request to get EarningRule : {}", id);
        return earningRuleRepository.findOneWithEagerRelationships(id).map(earningRuleMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete EarningRule : {}", id);
        earningRuleRepository.deleteById(id);
    }
}
