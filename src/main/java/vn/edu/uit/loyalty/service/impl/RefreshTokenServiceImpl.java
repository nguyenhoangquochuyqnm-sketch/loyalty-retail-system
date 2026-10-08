package vn.edu.uit.loyalty.service.impl;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.RefreshToken;
import vn.edu.uit.loyalty.repository.RefreshTokenRepository;
import vn.edu.uit.loyalty.service.RefreshTokenService;
import vn.edu.uit.loyalty.service.dto.RefreshTokenDTO;
import vn.edu.uit.loyalty.service.mapper.RefreshTokenMapper;

/**
 * Service Implementation for managing {@link vn.edu.uit.loyalty.domain.RefreshToken}.
 */
@Service
@Transactional
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private static final Logger LOG = LoggerFactory.getLogger(RefreshTokenServiceImpl.class);

    private final RefreshTokenRepository refreshTokenRepository;

    private final RefreshTokenMapper refreshTokenMapper;

    public RefreshTokenServiceImpl(RefreshTokenRepository refreshTokenRepository, RefreshTokenMapper refreshTokenMapper) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenMapper = refreshTokenMapper;
    }

    @Override
    public RefreshTokenDTO save(RefreshTokenDTO refreshTokenDTO) {
        LOG.debug("Request to save RefreshToken : {}", refreshTokenDTO);
        RefreshToken refreshToken = refreshTokenMapper.toEntity(refreshTokenDTO);
        refreshToken = refreshTokenRepository.save(refreshToken);
        return refreshTokenMapper.toDto(refreshToken);
    }

    @Override
    public RefreshTokenDTO update(RefreshTokenDTO refreshTokenDTO) {
        LOG.debug("Request to update RefreshToken : {}", refreshTokenDTO);
        RefreshToken refreshToken = refreshTokenMapper.toEntity(refreshTokenDTO);
        refreshToken = refreshTokenRepository.save(refreshToken);
        return refreshTokenMapper.toDto(refreshToken);
    }

    @Override
    public Optional<RefreshTokenDTO> partialUpdate(RefreshTokenDTO refreshTokenDTO) {
        LOG.debug("Request to partially update RefreshToken : {}", refreshTokenDTO);

        return refreshTokenRepository
            .findById(refreshTokenDTO.getId())
            .map(existingRefreshToken -> {
                refreshTokenMapper.partialUpdate(existingRefreshToken, refreshTokenDTO);

                return existingRefreshToken;
            })
            .map(refreshTokenRepository::save)
            .map(refreshTokenMapper::toDto);
    }

    public List<RefreshTokenDTO> findAllWithEagerRelationships() {
        return refreshTokenRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(refreshTokenMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RefreshTokenDTO> findOne(Long id) {
        LOG.debug("Request to get RefreshToken : {}", id);
        return refreshTokenRepository.findOneWithEagerRelationships(id).map(refreshTokenMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete RefreshToken : {}", id);
        refreshTokenRepository.deleteById(id);
    }
}
