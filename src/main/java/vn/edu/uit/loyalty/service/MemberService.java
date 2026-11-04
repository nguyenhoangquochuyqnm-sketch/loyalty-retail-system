package vn.edu.uit.loyalty.service;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.security.UserNotActivatedException;
import vn.edu.uit.loyalty.service.dto.MemberDTO;
import vn.edu.uit.loyalty.service.dto.request.IdentifyMemberRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.IdentifyMemberResponseDTO;
import vn.edu.uit.loyalty.service.mapper.MemberMapper;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
public class MemberService {

    private static final Logger LOG = LoggerFactory.getLogger(MemberService.class);

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private MemberMapper memberMapper;

    @Transactional(readOnly = true)
    public IdentifyMemberResponseDTO identifyMember(IdentifyMemberRequestDTO request) {
        LOG.debug("Request to identify Member : {}", request);

        String identifier = request.qrCode() != null ? request.qrCode().trim() : "";

        Member member = memberRepository
            .findByQrCodeWithUserAndTier(identifier)
            .orElseThrow(() -> new ResourceNotFoundException("Member", "qrCode", identifier));

        if (!member.getUser().isActivated() || !member.getUser().isEmailVerified()) {
            throw new UserNotActivatedException("Member with " + identifier + " is not activated");
        }

        long availablePoints =
            member.getWallet() != null && member.getWallet().getBalanceCache() != null ? member.getWallet().getBalanceCache() : 0L;

        String tierName = member.getTier() != null && member.getTier().getName() != null ? member.getTier().getName() : "Silver";

        String userName = member.getUser() != null ? member.getUser().getName() : "";

        return new IdentifyMemberResponseDTO(member.getId(), userName, tierName, availablePoints);
    }

    @Transactional(readOnly = true)
    public Optional<MemberDTO> findOne(Long id) {
        LOG.debug("Request to get Member : {}", id);
        return memberRepository.findWithRelationshipsById(id).map(memberMapper::toDto);
    }

    public MemberDTO save(MemberDTO memberDTO) {
        LOG.debug("Request to save Member : {}", memberDTO);
        Member member = memberMapper.toEntity(memberDTO);
        member = memberRepository.save(member);
        return memberMapper.toDto(member);
    }

    public MemberDTO update(MemberDTO memberDTO) {
        LOG.debug("Request to update Member : {}", memberDTO);
        Member member = memberMapper.toEntity(memberDTO);
        member = memberRepository.save(member);
        return memberMapper.toDto(member);
    }

    public Optional<MemberDTO> partialUpdate(MemberDTO memberDTO) {
        LOG.debug("Request to partially update Member : {}", memberDTO);

        return memberRepository
            .findById(memberDTO.getId())
            .map(existingMember -> {
                memberMapper.partialUpdate(existingMember, memberDTO);

                return existingMember;
            })
            .map(memberRepository::save)
            .map(memberMapper::toDto);
    }

    /**
     * Get all the members where Wallet is {@code null}.
     *
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public List<MemberDTO> findAllWhereWalletIsNull() {
        LOG.debug("Request to get all members where Wallet is null");
        return StreamSupport.stream(memberRepository.findAll().spliterator(), false)
            .filter(member -> member.getWallet() == null)
            .map(memberMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    public void delete(Long id) {
        LOG.debug("Request to delete Member : {}", id);
        memberRepository.deleteById(id);
    }
}
