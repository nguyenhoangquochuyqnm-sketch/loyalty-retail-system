package vn.edu.uit.loyalty.service.impl;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.uit.loyalty.domain.Voucher;
import vn.edu.uit.loyalty.repository.VoucherRepository;
import vn.edu.uit.loyalty.service.VoucherService;
import vn.edu.uit.loyalty.service.dto.VoucherDTO;
import vn.edu.uit.loyalty.service.mapper.VoucherMapper;

/**
 * Service Implementation for managing {@link vn.edu.uit.loyalty.domain.Voucher}.
 */
@Service
@Transactional
public class VoucherServiceImpl implements VoucherService {

    private static final Logger LOG = LoggerFactory.getLogger(VoucherServiceImpl.class);

    private final VoucherRepository voucherRepository;

    private final VoucherMapper voucherMapper;

    public VoucherServiceImpl(VoucherRepository voucherRepository, VoucherMapper voucherMapper) {
        this.voucherRepository = voucherRepository;
        this.voucherMapper = voucherMapper;
    }

    @Override
    public VoucherDTO save(VoucherDTO voucherDTO) {
        LOG.debug("Request to save Voucher : {}", voucherDTO);
        Voucher voucher = voucherMapper.toEntity(voucherDTO);
        voucher = voucherRepository.save(voucher);
        return voucherMapper.toDto(voucher);
    }

    @Override
    public VoucherDTO update(VoucherDTO voucherDTO) {
        LOG.debug("Request to update Voucher : {}", voucherDTO);
        Voucher voucher = voucherMapper.toEntity(voucherDTO);
        voucher = voucherRepository.save(voucher);
        return voucherMapper.toDto(voucher);
    }

    @Override
    public Optional<VoucherDTO> partialUpdate(VoucherDTO voucherDTO) {
        LOG.debug("Request to partially update Voucher : {}", voucherDTO);

        return voucherRepository
            .findById(voucherDTO.getId())
            .map(existingVoucher -> {
                voucherMapper.partialUpdate(existingVoucher, voucherDTO);

                return existingVoucher;
            })
            .map(voucherRepository::save)
            .map(voucherMapper::toDto);
    }

    public Page<VoucherDTO> findAllWithEagerRelationships(Pageable pageable) {
        return voucherRepository.findAllWithEagerRelationships(pageable).map(voucherMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<VoucherDTO> findOne(Long id) {
        LOG.debug("Request to get Voucher : {}", id);
        return voucherRepository.findOneWithEagerRelationships(id).map(voucherMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        LOG.debug("Request to delete Voucher : {}", id);
        voucherRepository.deleteById(id);
    }
}
