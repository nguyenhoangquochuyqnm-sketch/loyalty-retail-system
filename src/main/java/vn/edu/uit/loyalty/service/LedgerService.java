package vn.edu.uit.loyalty.service;

import java.time.Instant;
import java.time.ZoneId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.Ledger;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.domain.enumeration.LedgerEntryType;
import vn.edu.uit.loyalty.repository.LedgerRepository;
import vn.edu.uit.loyalty.repository.WalletRepository;

@Service
@Transactional
public class LedgerService {

    private static final Logger LOG = LoggerFactory.getLogger(LedgerService.class);

    @Autowired
    private LedgerRepository ledgerRepository;

    @Autowired
    private WalletRepository walletRepository;

    @Transactional
    public Ledger createEarnEntry(Wallet wallet, Invoice invoice, int points) {
        if (points <= 0) {
            LOG.debug("Points to earn is <= 0 for invoice {}, skipping ledger entry", invoice.getId());
            return null;
        }

        // Check if the invoice has already been awarded points
        if (invoice.getId() != null && ledgerRepository.existsByInvoiceId(invoice.getId())) {
            LOG.warn("Invoice {} has already been awarded points", invoice.getId());
            return null;
        }

        Instant now = Instant.now();
        Instant expiresAt = now.atZone(ZoneId.of("Asia/Ho_Chi_Minh")).plusMonths(12).toInstant();

        Ledger ledger = Ledger.builder()
            .wallet(wallet)
            .invoice(invoice)
            .entryType(LedgerEntryType.EARN)
            .pointsDelta(points)
            .createdAt(now)
            .expiresAt(expiresAt)
            .build();

        wallet.addPoints(points);
        walletRepository.save(wallet);

        LOG.info("Created ledger EARN entry: {} points for wallet: {} - {}", points, wallet.getId(), now);

        return ledgerRepository.save(ledger);
    }
}
