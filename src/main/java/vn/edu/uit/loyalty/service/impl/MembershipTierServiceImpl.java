package vn.edu.uit.loyalty.service.impl;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.MembershipTier;
import vn.edu.uit.loyalty.repository.MembershipTierRepository;
import vn.edu.uit.loyalty.service.MembershipTierService;
import vn.edu.uit.loyalty.service.dto.MembershipTierDTO;
import vn.edu.uit.loyalty.service.mapper.MembershipTierMapper;

/**
 * Service Implementation for managing {@link vn.edu.uit.loyalty.domain.MembershipTier}.
 */
@Service
@Transactional
public class MembershipTierServiceImpl implements MembershipTierService {

    private static final Logger LOG = LoggerFactory.getLogger(MembershipTierServiceImpl.class);

    private final MembershipTierRepository membershipTierRepository;

    private final MembershipTierMapper membershipTierMapper;

    public MembershipTierServiceImpl(MembershipTierRepository membershipTierRepository, MembershipTierMapper membershipTierMapper) {
        this.membershipTierRepository = membershipTierRepository;
        this.membershipTierMapper = membershipTierMapper;
    }

    @Override
    public MembershipTierDTO save(MembershipTierDTO membershipTierDTO) {
        LOG.debug("Request to save MembershipTier : {}", membershipTierDTO);
        MembershipTier membershipTier = membershipTierMapper.toEntity(membershipTierDTO);
        membershipTier = membershipTierRepository.save(membershipTier);
        return membershipTierMapper.toDto(membershipTier);
    }

    @Override
    public MembershipTierDTO update(MembershipTierDTO membershipTierDTO) {
        LOG.debug("Request to update MembershipTier : {}", membershipTierDTO);
        MembershipTier membershipTier = membershipTierMapper.toEntity(membershipTierDTO);
        membershipTier = membershipTierRepository.save(membershipTier);
        return membershipTierMapper.toDto(membershipTier);
    }

    @Override
    public Optional<MembershipTierDTO> partialUpdate(MembershipTierDTO membershipTierDTO) {
        LOG.debug("Request to partially update MembershipTier : {}", membershipTierDTO);

        return membershipTierRepository
            .findById(membershipTierDTO.getId())
            .map(existingMembershipTier -> {
                membershipTierMapper.partialUpdate(existingMembershipTier, membershipTierDTO);

                return existingMembershipTier;
            })
            .map(membershipTierRepository::save)
            .map(membershipTierMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MembershipTierDTO> findOne(Long id) {
        LOG.debug("Request to get MembershipTier : {}", id);
        return membershipTierRepository.findById(id).map(membershipTierMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete MembershipTier : {}", id);
        membershipTierRepository.deleteById(id);
    }
}
