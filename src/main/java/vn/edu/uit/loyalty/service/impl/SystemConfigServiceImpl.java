package vn.edu.uit.loyalty.service.impl;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.SystemConfig;
import vn.edu.uit.loyalty.repository.SystemConfigRepository;
import vn.edu.uit.loyalty.service.SystemConfigService;
import vn.edu.uit.loyalty.service.dto.SystemConfigDTO;
import vn.edu.uit.loyalty.service.mapper.SystemConfigMapper;

/**
 * Service Implementation for managing {@link vn.edu.uit.loyalty.domain.SystemConfig}.
 */
@Service
@Transactional
public class SystemConfigServiceImpl implements SystemConfigService {

    private static final Logger LOG = LoggerFactory.getLogger(SystemConfigServiceImpl.class);

    private final SystemConfigRepository systemConfigRepository;

    private final SystemConfigMapper systemConfigMapper;

    public SystemConfigServiceImpl(SystemConfigRepository systemConfigRepository, SystemConfigMapper systemConfigMapper) {
        this.systemConfigRepository = systemConfigRepository;
        this.systemConfigMapper = systemConfigMapper;
    }

    @Override
    public SystemConfigDTO save(SystemConfigDTO systemConfigDTO) {
        LOG.debug("Request to save SystemConfig : {}", systemConfigDTO);
        SystemConfig systemConfig = systemConfigMapper.toEntity(systemConfigDTO);
        systemConfig = systemConfigRepository.save(systemConfig);
        return systemConfigMapper.toDto(systemConfig);
    }

    @Override
    public SystemConfigDTO update(SystemConfigDTO systemConfigDTO) {
        LOG.debug("Request to update SystemConfig : {}", systemConfigDTO);
        SystemConfig systemConfig = systemConfigMapper.toEntity(systemConfigDTO);
        systemConfig = systemConfigRepository.save(systemConfig);
        return systemConfigMapper.toDto(systemConfig);
    }

    @Override
    public Optional<SystemConfigDTO> partialUpdate(SystemConfigDTO systemConfigDTO) {
        LOG.debug("Request to partially update SystemConfig : {}", systemConfigDTO);

        return systemConfigRepository
            .findById(systemConfigDTO.getId())
            .map(existingSystemConfig -> {
                systemConfigMapper.partialUpdate(existingSystemConfig, systemConfigDTO);

                return existingSystemConfig;
            })
            .map(systemConfigRepository::save)
            .map(systemConfigMapper::toDto);
    }

    public List<SystemConfigDTO> findAllWithEagerRelationships() {
        return systemConfigRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(systemConfigMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SystemConfigDTO> findOne(Long id) {
        LOG.debug("Request to get SystemConfig : {}", id);
        return systemConfigRepository.findOneWithEagerRelationships(id).map(systemConfigMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete SystemConfig : {}", id);
        systemConfigRepository.deleteById(id);
    }
}
