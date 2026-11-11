package vn.edu.uit.loyalty.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.security.UserNotActivatedException;
import vn.edu.uit.loyalty.service.dto.request.IdentifyMemberRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.IdentifyMemberResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
public class MemberService {

    private static final Logger LOG = LoggerFactory.getLogger(MemberService.class);

    @Autowired
    private MemberRepository memberRepository;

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
}
