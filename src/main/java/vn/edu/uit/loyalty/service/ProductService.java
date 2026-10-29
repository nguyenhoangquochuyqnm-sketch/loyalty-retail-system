package vn.edu.uit.loyalty.service;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import vn.edu.uit.loyalty.domain.Product;
import vn.edu.uit.loyalty.domain.enumeration.ProductStatus;
import vn.edu.uit.loyalty.repository.ProductRepository;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.security.SecurityUtils;
import vn.edu.uit.loyalty.service.dto.response.PageResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.ProductResponseDTO;

@Service
@Transactional
public class ProductService {

    private static final Logger LOG = LoggerFactory.getLogger(ProductService.class);

    @Autowired
    private ProductRepository productRepository;

    @Transactional(readOnly = true)
    public PageResponseDTO<ProductResponseDTO> getProducts(String search, Long categoryId, String status, int page, int size) {
        LOG.debug(
            "Request to get products - search: {}, categoryId: {}, status: {}, page: {}, size: {}",
            search,
            categoryId,
            status,
            page,
            size
        );

        int pageNumber = Math.max(1, page);
        int pageSize = Math.min(Math.max(1, size), 100);

        ProductStatus productStatus = ProductStatus.ACTIVE;
        if (status != null && !status.isBlank()) {
            String statusUpper = status.trim().toUpperCase();
            if ("ACTIVE".equals(statusUpper)) {
                productStatus = ProductStatus.ACTIVE;
            } else if ("INACTIVE".equals(statusUpper)) {
                if (!SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "FORBIDDEN");
                }
                productStatus = ProductStatus.INACTIVE;
            } else {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_STATUS");
            }
        }

        final ProductStatus finalStatus = productStatus;

        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Status filter
            predicates.add(cb.equal(root.get("status"), finalStatus));

            // Category filter
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }

            // Search filter: name or code, case-insensitive
            if (search != null && !search.isBlank()) {
                String searchPattern = "%" + search.trim().toLowerCase() + "%";
                Predicate nameMatch = cb.like(cb.lower(root.get("name")), searchPattern);
                Predicate codeMatch = cb.like(cb.lower(root.get("code")), searchPattern);
                predicates.add(cb.or(nameMatch, codeMatch));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Pageable pageable = PageRequest.of(pageNumber - 1, pageSize, Sort.by(Sort.Direction.ASC, "id"));
        Page<Product> productPage = productRepository.findAll(spec, pageable);

        List<ProductResponseDTO> dtoList = productPage.getContent().stream().map(ProductResponseDTO::fromEntity).toList();

        return PageResponseDTO.of(dtoList, pageNumber, pageSize, productPage.getTotalElements(), productPage.getTotalPages());
    }

    public void delete(Long id) {
        LOG.debug("Request to delete Product : {}", id);
        productRepository.deleteById(id);
    }
}
