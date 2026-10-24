package vn.edu.uit.loyalty.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.Member;
import vn.edu.uit.loyalty.domain.Store;
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.domain.enumeration.InvoiceStatus;
import vn.edu.uit.loyalty.domain.enumeration.StoreStatus;
import vn.edu.uit.loyalty.repository.InvoiceRepository;
import vn.edu.uit.loyalty.repository.MemberRepository;
import vn.edu.uit.loyalty.repository.StoreRepository;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.security.UserNotActivatedException;
import vn.edu.uit.loyalty.service.dto.request.DraftInvoiceRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.DraftInvoiceResponseDTO;
import vn.edu.uit.loyalty.web.rest.errors.ResourceNotFoundException;

@Service
@Transactional
public class InvoiceService {

    private static final Logger LOG = LoggerFactory.getLogger(InvoiceService.class);

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    public DraftInvoiceResponseDTO createDraftInvoice(DraftInvoiceRequestDTO request) {
        LOG.debug("Request to create draft Invoice for member : {}", request.memberId());

        Member member = memberRepository
            .findWithRelationshipsById(request.memberId())
            .orElseThrow(() -> new ResourceNotFoundException("Member", request.memberId()));

        if (member.getUser() == null || !member.getUser().isActivated() || !Boolean.TRUE.equals(member.getUser().getEmailVerified())) {
            throw new UserNotActivatedException("Member with id " + request.memberId() + " is not activated");
        }

        Long cashierId = SecurityUtils.getCurrentUserId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED")
        );

        Long storeId = SecurityUtils.getCurrentUserStoreId().orElseThrow(() ->
            new ResponseStatusException(HttpStatus.FORBIDDEN, "MISSING_STORE_ID")
        );

        Store store = storeRepository
            .findById(storeId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "INVALID_STORE_ID"));

        if (store.getStatus() != StoreStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "STORE_INACTIVE");
        }

        UserAccount cashier = userAccountRepository
            .findById(cashierId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "CASHIER_NOT_FOUND"));

        Invoice invoice = Invoice.builder()
            .status(InvoiceStatus.DRAFT)
            .grossTotal(BigDecimal.ZERO)
            .discountAmount(BigDecimal.ZERO)
            .total(BigDecimal.ZERO)
            .member(member)
            .store(store)
            .cashier(cashier)
            .createdAt(Instant.now())
            .invoiceNo(null)
            .build();

        Invoice saved = invoiceRepository.save(invoice);

        return new DraftInvoiceResponseDTO(
            saved.getId(),
            saved.getStatus(),
            saved.getMember().getId(),
            saved.getStore().getId(),
            Collections.emptyList(),
            saved.getGrossTotal(),
            saved.getDiscountAmount(),
            saved.getTotal(),
            null
        );
    }
}
