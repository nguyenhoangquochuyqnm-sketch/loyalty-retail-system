package vn.edu.uit.loyalty.web.rest;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.ProductService;
import vn.edu.uit.loyalty.service.dto.request.ProductRequestDTO;
import vn.edu.uit.loyalty.service.dto.request.UpdateProductStatusRequestDTO;
import vn.edu.uit.loyalty.service.dto.response.ProductResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.ProductStatusResponseDTO;

@RestController
@RequestMapping({ "/api/v1/products", "/api/products" })
@PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
public class ProductController {

    private static final Logger LOG = LoggerFactory.getLogger(ProductController.class);

    @Autowired
    private ProductService productService;

    @PostMapping({ "", "/" })
    public ResponseEntity<ProductResponseDTO> createProduct(@Valid @RequestBody ProductRequestDTO request) {
        LOG.debug("REST request to create Product : {}", request);
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> updateProduct(@PathVariable("id") Long id, @Valid @RequestBody ProductRequestDTO request) {
        LOG.debug("REST request to update Product : {}, {}", id, request);
        return ResponseEntity.ok(productService.updateProduct(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ProductStatusResponseDTO> updateProductStatus(
        @PathVariable("id") Long id,
        @Valid @RequestBody UpdateProductStatusRequestDTO request
    ) {
        LOG.debug("REST request to update Product status : {}, {}", id, request);
        return ResponseEntity.ok(productService.updateProductStatus(id, request));
    }
}
