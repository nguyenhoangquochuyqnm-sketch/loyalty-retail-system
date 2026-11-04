package vn.edu.uit.loyalty.service;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.Wallet;
import vn.edu.uit.loyalty.repository.WalletRepository;
import vn.edu.uit.loyalty.service.dto.WalletDTO;
import vn.edu.uit.loyalty.service.mapper.WalletMapper;

@Service
@Transactional
public class WalletService {

    private static final Logger LOG = LoggerFactory.getLogger(WalletService.class);

    private final WalletRepository walletRepository;

    private final WalletMapper walletMapper;

    public WalletService(WalletRepository walletRepository, WalletMapper walletMapper) {
        this.walletRepository = walletRepository;
        this.walletMapper = walletMapper;
    }

    public WalletDTO save(WalletDTO walletDTO) {
        LOG.debug("Request to save Wallet : {}", walletDTO);
        Wallet wallet = walletMapper.toEntity(walletDTO);
        wallet = walletRepository.save(wallet);
        return walletMapper.toDto(wallet);
    }

    public WalletDTO update(WalletDTO walletDTO) {
        LOG.debug("Request to update Wallet : {}", walletDTO);
        Wallet wallet = walletMapper.toEntity(walletDTO);
        wallet = walletRepository.save(wallet);
        return walletMapper.toDto(wallet);
    }

    public Optional<WalletDTO> partialUpdate(WalletDTO walletDTO) {
        LOG.debug("Request to partially update Wallet : {}", walletDTO);

        return walletRepository
            .findById(walletDTO.getId())
            .map(existingWallet -> {
                walletMapper.partialUpdate(existingWallet, walletDTO);

                return existingWallet;
            })
            .map(walletRepository::save)
            .map(walletMapper::toDto);
    }

    public void delete(Long id) {
        LOG.debug("Request to delete Wallet : {}", id);
        walletRepository.deleteById(id);
    }
}
