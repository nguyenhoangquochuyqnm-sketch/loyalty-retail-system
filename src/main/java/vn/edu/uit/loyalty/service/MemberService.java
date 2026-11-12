package vn.edu.uit.loyalty.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.security.UserNotActivatedException;
import vn.edu.uit.loyalty.service.dto.request.IdentifyMemberRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.CustomerProfileResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.IdentifyMemberResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ErrorConstants;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
@Transactional
public class MemberService {

    private static final Logger LOG = LoggerFactory.getLogger(MemberService.class);

    @Autowired
    private MemberRepository memberRepository;

    @Transactional(readOnly = true)
    public CustomerProfileResponseDTO getCustomerProfile() {
        LOG.debug("Request to get logged-in Customer profile");

        Long memberId = SecurityUtils.getCurrentUserMemberId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, ErrorConstants.UNAUTHORIZED)
        );

        Member member = memberRepository
            .findWithRelationshipsById(memberId)
            .orElseThrow(() -> new ResourceNotFoundException("Member", memberId));

        return CustomerProfileResponseDTO.fromEntity(member);
    }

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

        long availablePoints = member.getWallet() != null ? member.getWallet().getBalanceCache() : 0L;

        return new IdentifyMemberResponseDTO(member.getId(), member.getUser().getName(), member.getTier().getName(), availablePoints);
    }
}
