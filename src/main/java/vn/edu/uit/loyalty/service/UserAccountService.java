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
import vn.edu.uit.loyalty.domain.UserAccount;
import vn.edu.uit.loyalty.repository.UserAccountRepository;
import vn.edu.uit.loyalty.service.dto.UserAccountDTO;
import vn.edu.uit.loyalty.service.mapper.UserAccountMapper;

/**
 * Service Implementation for managing
 * {@link vn.edu.uit.loyalty.domain.UserAccount}.
 */
@Service
@Transactional
public class UserAccountService {

    private static final Logger LOG = LoggerFactory.getLogger(UserAccountService.class);

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private UserAccountMapper userAccountMapper;

    public UserAccountDTO save(UserAccountDTO userAccountDTO) {
        LOG.debug("Request to save UserAccount : {}", userAccountDTO);
        UserAccount userAccount = userAccountMapper.toEntity(userAccountDTO);
        userAccount = userAccountRepository.save(userAccount);
        return userAccountMapper.toDto(userAccount);
    }

    public UserAccountDTO update(UserAccountDTO userAccountDTO) {
        LOG.debug("Request to update UserAccount : {}", userAccountDTO);
        UserAccount userAccount = userAccountMapper.toEntity(userAccountDTO);
        userAccount = userAccountRepository.save(userAccount);
        return userAccountMapper.toDto(userAccount);
    }

    public Optional<UserAccountDTO> partialUpdate(UserAccountDTO userAccountDTO) {
        LOG.debug("Request to partially update UserAccount : {}", userAccountDTO);

        return userAccountRepository
            .findById(userAccountDTO.getId())
            .map(existingUserAccount -> {
                userAccountMapper.partialUpdate(existingUserAccount, userAccountDTO);

                return existingUserAccount;
            })
            .map(userAccountRepository::save)
            .map(userAccountMapper::toDto);
    }

    public List<UserAccountDTO> findAllWithEagerRelationships() {
        return userAccountRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(userAccountMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get all the userAccounts where Member is {@code null}.
     *
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public List<UserAccountDTO> findAllWhereMemberIsNull() {
        LOG.debug("Request to get all userAccounts where Member is null");
        return StreamSupport.stream(userAccountRepository.findAll().spliterator(), false)
            .filter(userAccount -> userAccount.getMember() == null)
            .map(userAccountMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    @Transactional(readOnly = true)
    public Optional<UserAccountDTO> findOne(Long id) {
        LOG.debug("Request to get UserAccount : {}", id);
        return userAccountRepository.findOneWithEagerRelationships(id).map(userAccountMapper::toDto);
    }

    public void delete(Long id) {
        LOG.debug("Request to delete UserAccount : {}", id);
        userAccountRepository.deleteById(id);
    }
}
