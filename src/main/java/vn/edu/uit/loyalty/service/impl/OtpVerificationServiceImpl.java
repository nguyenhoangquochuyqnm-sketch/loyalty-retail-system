package vn.edu.uit.loyalty.service.impl;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.OtpVerification;
import vn.edu.uit.loyalty.repository.OtpVerificationRepository;
import vn.edu.uit.loyalty.service.OtpVerificationService;
import vn.edu.uit.loyalty.service.dto.OtpVerificationDTO;
import vn.edu.uit.loyalty.service.mapper.OtpVerificationMapper;

/**
 * Service Implementation for managing {@link vn.edu.uit.loyalty.domain.OtpVerification}.
 */
@Service
@Transactional
public class OtpVerificationServiceImpl implements OtpVerificationService {

    private static final Logger LOG = LoggerFactory.getLogger(OtpVerificationServiceImpl.class);

    private final OtpVerificationRepository otpVerificationRepository;

    private final OtpVerificationMapper otpVerificationMapper;

    public OtpVerificationServiceImpl(OtpVerificationRepository otpVerificationRepository, OtpVerificationMapper otpVerificationMapper) {
        this.otpVerificationRepository = otpVerificationRepository;
        this.otpVerificationMapper = otpVerificationMapper;
    }

    @Override
    public OtpVerificationDTO save(OtpVerificationDTO otpVerificationDTO) {
        LOG.debug("Request to save OtpVerification : {}", otpVerificationDTO);
        OtpVerification otpVerification = otpVerificationMapper.toEntity(otpVerificationDTO);
        otpVerification = otpVerificationRepository.save(otpVerification);
        return otpVerificationMapper.toDto(otpVerification);
    }

    @Override
    public OtpVerificationDTO update(OtpVerificationDTO otpVerificationDTO) {
        LOG.debug("Request to update OtpVerification : {}", otpVerificationDTO);
        OtpVerification otpVerification = otpVerificationMapper.toEntity(otpVerificationDTO);
        otpVerification = otpVerificationRepository.save(otpVerification);
        return otpVerificationMapper.toDto(otpVerification);
    }

    @Override
    public Optional<OtpVerificationDTO> partialUpdate(OtpVerificationDTO otpVerificationDTO) {
        LOG.debug("Request to partially update OtpVerification : {}", otpVerificationDTO);

        return otpVerificationRepository
            .findById(otpVerificationDTO.getId())
            .map(existingOtpVerification -> {
                otpVerificationMapper.partialUpdate(existingOtpVerification, otpVerificationDTO);

                return existingOtpVerification;
            })
            .map(otpVerificationRepository::save)
            .map(otpVerificationMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OtpVerificationDTO> findOne(Long id) {
        LOG.debug("Request to get OtpVerification : {}", id);
        return otpVerificationRepository.findById(id).map(otpVerificationMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete OtpVerification : {}", id);
        otpVerificationRepository.deleteById(id);
    }
}
