package vn.edu.uit.loyalty.web.rest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.uit.loyalty.security.AuthoritiesConstants;
import vn.edu.uit.loyalty.service.ProductCategoryService;
import vn.edu.uit.loyalty.service.dto.response.CategoryResponseDTO;
import vn.edu.uit.loyalty.service.dto.response.DataResponseDTO;

@RestController
@RequestMapping({ "/api/v1/categories", "/api/categories" })
@PreAuthorize("hasAuthority(\"" + AuthoritiesConstants.ADMIN + "\")")
public class ProductCategoryController {

    private static final Logger LOG = LoggerFactory.getLogger(ProductCategoryController.class);

    @Autowired
    private ProductCategoryService productCategoryService;

    @GetMapping({ "", "/" })
    public ResponseEntity<DataResponseDTO<CategoryResponseDTO>> getAllCategories(@RequestParam(required = false) String status) {
        LOG.debug("REST request to get ProductCategories - status: {}", status);
        return ResponseEntity.ok(productCategoryService.getAllCategories(status));
    }
}
