package vn.edu.uit.loyalty.web.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static vn.edu.uit.loyalty.domain.InvoiceItemAsserts.*;
import static vn.edu.uit.loyalty.web.rest.TestUtil.createUpdateProxyForBean;
import static vn.edu.uit.loyalty.web.rest.TestUtil.sameNumber;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import vn.edu.uit.loyalty.IntegrationTest;
import vn.edu.uit.loyalty.domain.Invoice;
import vn.edu.uit.loyalty.domain.InvoiceItem;
import vn.edu.uit.loyalty.domain.Product;
import vn.edu.uit.loyalty.repository.InvoiceItemRepository;
import vn.edu.uit.loyalty.service.InvoiceItemService;
import vn.edu.uit.loyalty.service.dto.InvoiceItemDTO;
import vn.edu.uit.loyalty.service.mapper.InvoiceItemMapper;

/**
 * Integration tests for the {@link InvoiceItemResource} REST controller.
 */
@IntegrationTest
@ExtendWith(MockitoExtension.class)
@AutoConfigureMockMvc
@WithMockUser
class InvoiceItemResourceIT {

    private static final String DEFAULT_PRODUCT_NAME = "AAAAAAAAAA";
    private static final String UPDATED_PRODUCT_NAME = "BBBBBBBBBB";

    private static final String DEFAULT_CATEGORY_NAME = "AAAAAAAAAA";
    private static final String UPDATED_CATEGORY_NAME = "BBBBBBBBBB";

    private static final BigDecimal DEFAULT_UNIT_PRICE = new BigDecimal(1);
    private static final BigDecimal UPDATED_UNIT_PRICE = new BigDecimal(2);
    private static final BigDecimal SMALLER_UNIT_PRICE = new BigDecimal(1 - 1);

    private static final Integer DEFAULT_QUANTITY = 1;
    private static final Integer UPDATED_QUANTITY = 2;
    private static final Integer SMALLER_QUANTITY = 1 - 1;

    private static final BigDecimal DEFAULT_LINE_TOTAL = new BigDecimal(1);
    private static final BigDecimal UPDATED_LINE_TOTAL = new BigDecimal(2);
    private static final BigDecimal SMALLER_LINE_TOTAL = new BigDecimal(1 - 1);

    private static final String ENTITY_API_URL = "/api/invoice-items";
    private static final String ENTITY_API_URL_ID = ENTITY_API_URL + "/{id}";

    private static final Random random = new Random();
    private static final AtomicLong longCount = new AtomicLong(random.nextInt() + 2L * Integer.MAX_VALUE);

    @Autowired
    private ObjectMapper om;

    @Autowired
    private InvoiceItemRepository invoiceItemRepository;

    @Mock
    private InvoiceItemRepository invoiceItemRepositoryMock;

    @Autowired
    private InvoiceItemMapper invoiceItemMapper;

    @Mock
    private InvoiceItemService invoiceItemServiceMock;

    @Autowired
    private EntityManager em;

    @Autowired
    private MockMvc restInvoiceItemMockMvc;

    private InvoiceItem invoiceItem;

    private InvoiceItem insertedInvoiceItem;

    /**
     * Create an entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static InvoiceItem createEntity(EntityManager em) {
        InvoiceItem invoiceItem = new InvoiceItem()
            .productName(DEFAULT_PRODUCT_NAME)
            .categoryName(DEFAULT_CATEGORY_NAME)
            .unitPrice(DEFAULT_UNIT_PRICE)
            .quantity(DEFAULT_QUANTITY)
            .lineTotal(DEFAULT_LINE_TOTAL);
        // Add required entity
        Invoice invoice;
        if (TestUtil.findAll(em, Invoice.class).isEmpty()) {
            invoice = InvoiceResourceIT.createEntity(em);
            em.persist(invoice);
            em.flush();
        } else {
            invoice = TestUtil.findAll(em, Invoice.class).getFirst();
        }
        invoiceItem.setInvoice(invoice);
        // Add required entity
        Product product;
        if (TestUtil.findAll(em, Product.class).isEmpty()) {
            product = ProductResourceIT.createEntity(em);
            em.persist(product);
            em.flush();
        } else {
            product = TestUtil.findAll(em, Product.class).getFirst();
        }
        invoiceItem.setProduct(product);
        return invoiceItem;
    }

    /**
     * Create an updated entity for this test.
     *
     * This is a static method, as tests for other entities might also need it,
     * if they test an entity which requires the current entity.
     */
    public static InvoiceItem createUpdatedEntity(EntityManager em) {
        InvoiceItem updatedInvoiceItem = new InvoiceItem()
            .productName(UPDATED_PRODUCT_NAME)
            .categoryName(UPDATED_CATEGORY_NAME)
            .unitPrice(UPDATED_UNIT_PRICE)
            .quantity(UPDATED_QUANTITY)
            .lineTotal(UPDATED_LINE_TOTAL);
        // Add required entity
        Invoice invoice;
        if (TestUtil.findAll(em, Invoice.class).isEmpty()) {
            invoice = InvoiceResourceIT.createUpdatedEntity(em);
            em.persist(invoice);
            em.flush();
        } else {
            invoice = TestUtil.findAll(em, Invoice.class).getFirst();
        }
        updatedInvoiceItem.setInvoice(invoice);
        // Add required entity
        Product product;
        if (TestUtil.findAll(em, Product.class).isEmpty()) {
            product = ProductResourceIT.createUpdatedEntity(em);
            em.persist(product);
            em.flush();
        } else {
            product = TestUtil.findAll(em, Product.class).getFirst();
        }
        updatedInvoiceItem.setProduct(product);
        return updatedInvoiceItem;
    }

    @BeforeEach
    void initTest() {
        invoiceItem = createEntity(em);
    }

    @AfterEach
    void cleanup() {
        if (insertedInvoiceItem != null) {
            invoiceItemRepository.delete(insertedInvoiceItem);
            insertedInvoiceItem = null;
        }
    }

    @Test
    @Transactional
    void createInvoiceItem() throws Exception {
        long databaseSizeBeforeCreate = getRepositoryCount();
        // Create the InvoiceItem
        InvoiceItemDTO invoiceItemDTO = invoiceItemMapper.toDto(invoiceItem);
        var returnedInvoiceItemDTO = om.readValue(
            restInvoiceItemMockMvc
                .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(invoiceItemDTO)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(),
            InvoiceItemDTO.class
        );

        // Validate the InvoiceItem in the database
        assertIncrementedRepositoryCount(databaseSizeBeforeCreate);
        var returnedInvoiceItem = invoiceItemMapper.toEntity(returnedInvoiceItemDTO);
        assertInvoiceItemUpdatableFieldsEquals(returnedInvoiceItem, getPersistedInvoiceItem(returnedInvoiceItem));

        insertedInvoiceItem = returnedInvoiceItem;
    }

    @Test
    @Transactional
    void createInvoiceItemWithExistingId() throws Exception {
        // Create the InvoiceItem with an existing ID
        invoiceItem.setId(1L);
        InvoiceItemDTO invoiceItemDTO = invoiceItemMapper.toDto(invoiceItem);

        long databaseSizeBeforeCreate = getRepositoryCount();

        // An entity with an existing ID cannot be created, so this API call must fail
        restInvoiceItemMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(invoiceItemDTO)))
            .andExpect(status().isBadRequest());

        // Validate the InvoiceItem in the database
        assertSameRepositoryCount(databaseSizeBeforeCreate);
    }

    @Test
    @Transactional
    void checkProductNameIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        invoiceItem.setProductName(null);

        // Create the InvoiceItem, which fails.
        InvoiceItemDTO invoiceItemDTO = invoiceItemMapper.toDto(invoiceItem);

        restInvoiceItemMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(invoiceItemDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkCategoryNameIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        invoiceItem.setCategoryName(null);

        // Create the InvoiceItem, which fails.
        InvoiceItemDTO invoiceItemDTO = invoiceItemMapper.toDto(invoiceItem);

        restInvoiceItemMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(invoiceItemDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkUnitPriceIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        invoiceItem.setUnitPrice(null);

        // Create the InvoiceItem, which fails.
        InvoiceItemDTO invoiceItemDTO = invoiceItemMapper.toDto(invoiceItem);

        restInvoiceItemMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(invoiceItemDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkQuantityIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        invoiceItem.setQuantity(null);

        // Create the InvoiceItem, which fails.
        InvoiceItemDTO invoiceItemDTO = invoiceItemMapper.toDto(invoiceItem);

        restInvoiceItemMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(invoiceItemDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void checkLineTotalIsRequired() throws Exception {
        long databaseSizeBeforeTest = getRepositoryCount();
        // set the field null
        invoiceItem.setLineTotal(null);

        // Create the InvoiceItem, which fails.
        InvoiceItemDTO invoiceItemDTO = invoiceItemMapper.toDto(invoiceItem);

        restInvoiceItemMockMvc
            .perform(post(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(invoiceItemDTO)))
            .andExpect(status().isBadRequest());

        assertSameRepositoryCount(databaseSizeBeforeTest);
    }

    @Test
    @Transactional
    void getAllInvoiceItems() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList
        restInvoiceItemMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(invoiceItem.getId().intValue())))
            .andExpect(jsonPath("$.[*].productName").value(hasItem(DEFAULT_PRODUCT_NAME)))
            .andExpect(jsonPath("$.[*].categoryName").value(hasItem(DEFAULT_CATEGORY_NAME)))
            .andExpect(jsonPath("$.[*].unitPrice").value(hasItem(sameNumber(DEFAULT_UNIT_PRICE))))
            .andExpect(jsonPath("$.[*].quantity").value(hasItem(DEFAULT_QUANTITY)))
            .andExpect(jsonPath("$.[*].lineTotal").value(hasItem(sameNumber(DEFAULT_LINE_TOTAL))));
    }

    @SuppressWarnings({ "unchecked" })
    void getAllInvoiceItemsWithEagerRelationshipsIsEnabled() throws Exception {
        when(invoiceItemServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restInvoiceItemMockMvc.perform(get(ENTITY_API_URL + "?eagerload=true")).andExpect(status().isOk());

        verify(invoiceItemServiceMock, times(1)).findAllWithEagerRelationships();
    }

    @SuppressWarnings({ "unchecked" })
    void getAllInvoiceItemsWithEagerRelationshipsIsNotEnabled() throws Exception {
        when(invoiceItemServiceMock.findAllWithEagerRelationships()).thenReturn(new ArrayList<>());

        restInvoiceItemMockMvc.perform(get(ENTITY_API_URL + "?eagerload=false")).andExpect(status().isOk());
        verify(invoiceItemRepositoryMock, times(1)).findAll(any(Pageable.class));
    }

    @Test
    @Transactional
    void getInvoiceItem() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get the invoiceItem
        restInvoiceItemMockMvc
            .perform(get(ENTITY_API_URL_ID, invoiceItem.getId()))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.id").value(invoiceItem.getId().intValue()))
            .andExpect(jsonPath("$.productName").value(DEFAULT_PRODUCT_NAME))
            .andExpect(jsonPath("$.categoryName").value(DEFAULT_CATEGORY_NAME))
            .andExpect(jsonPath("$.unitPrice").value(sameNumber(DEFAULT_UNIT_PRICE)))
            .andExpect(jsonPath("$.quantity").value(DEFAULT_QUANTITY))
            .andExpect(jsonPath("$.lineTotal").value(sameNumber(DEFAULT_LINE_TOTAL)));
    }

    @Test
    @Transactional
    void getInvoiceItemsByIdFiltering() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        Long id = invoiceItem.getId();

        defaultInvoiceItemFiltering("id.equals=" + id, "id.notEquals=" + id);

        defaultInvoiceItemFiltering("id.greaterThanOrEqual=" + id, "id.greaterThan=" + id);

        defaultInvoiceItemFiltering("id.lessThanOrEqual=" + id, "id.lessThan=" + id);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByProductNameIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where productName equals to
        defaultInvoiceItemFiltering("productName.equals=" + DEFAULT_PRODUCT_NAME, "productName.equals=" + UPDATED_PRODUCT_NAME);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByProductNameIsInShouldWork() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where productName in
        defaultInvoiceItemFiltering(
            "productName.in=" + DEFAULT_PRODUCT_NAME + "," + UPDATED_PRODUCT_NAME,
            "productName.in=" + UPDATED_PRODUCT_NAME
        );
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByProductNameIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where productName is not null
        defaultInvoiceItemFiltering("productName.specified=true", "productName.specified=false");
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByProductNameContainsSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where productName contains
        defaultInvoiceItemFiltering("productName.contains=" + DEFAULT_PRODUCT_NAME, "productName.contains=" + UPDATED_PRODUCT_NAME);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByProductNameNotContainsSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where productName does not contain
        defaultInvoiceItemFiltering(
            "productName.doesNotContain=" + UPDATED_PRODUCT_NAME,
            "productName.doesNotContain=" + DEFAULT_PRODUCT_NAME
        );
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByCategoryNameIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where categoryName equals to
        defaultInvoiceItemFiltering("categoryName.equals=" + DEFAULT_CATEGORY_NAME, "categoryName.equals=" + UPDATED_CATEGORY_NAME);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByCategoryNameIsInShouldWork() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where categoryName in
        defaultInvoiceItemFiltering(
            "categoryName.in=" + DEFAULT_CATEGORY_NAME + "," + UPDATED_CATEGORY_NAME,
            "categoryName.in=" + UPDATED_CATEGORY_NAME
        );
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByCategoryNameIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where categoryName is not null
        defaultInvoiceItemFiltering("categoryName.specified=true", "categoryName.specified=false");
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByCategoryNameContainsSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where categoryName contains
        defaultInvoiceItemFiltering("categoryName.contains=" + DEFAULT_CATEGORY_NAME, "categoryName.contains=" + UPDATED_CATEGORY_NAME);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByCategoryNameNotContainsSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where categoryName does not contain
        defaultInvoiceItemFiltering(
            "categoryName.doesNotContain=" + UPDATED_CATEGORY_NAME,
            "categoryName.doesNotContain=" + DEFAULT_CATEGORY_NAME
        );
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByUnitPriceIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where unitPrice equals to
        defaultInvoiceItemFiltering("unitPrice.equals=" + DEFAULT_UNIT_PRICE, "unitPrice.equals=" + UPDATED_UNIT_PRICE);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByUnitPriceIsInShouldWork() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where unitPrice in
        defaultInvoiceItemFiltering("unitPrice.in=" + DEFAULT_UNIT_PRICE + "," + UPDATED_UNIT_PRICE, "unitPrice.in=" + UPDATED_UNIT_PRICE);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByUnitPriceIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where unitPrice is not null
        defaultInvoiceItemFiltering("unitPrice.specified=true", "unitPrice.specified=false");
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByUnitPriceIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where unitPrice is greater than or equal to
        defaultInvoiceItemFiltering(
            "unitPrice.greaterThanOrEqual=" + DEFAULT_UNIT_PRICE,
            "unitPrice.greaterThanOrEqual=" + UPDATED_UNIT_PRICE
        );
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByUnitPriceIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where unitPrice is less than or equal to
        defaultInvoiceItemFiltering("unitPrice.lessThanOrEqual=" + DEFAULT_UNIT_PRICE, "unitPrice.lessThanOrEqual=" + SMALLER_UNIT_PRICE);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByUnitPriceIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where unitPrice is less than
        defaultInvoiceItemFiltering("unitPrice.lessThan=" + UPDATED_UNIT_PRICE, "unitPrice.lessThan=" + DEFAULT_UNIT_PRICE);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByUnitPriceIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where unitPrice is greater than
        defaultInvoiceItemFiltering("unitPrice.greaterThan=" + SMALLER_UNIT_PRICE, "unitPrice.greaterThan=" + DEFAULT_UNIT_PRICE);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByQuantityIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where quantity equals to
        defaultInvoiceItemFiltering("quantity.equals=" + DEFAULT_QUANTITY, "quantity.equals=" + UPDATED_QUANTITY);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByQuantityIsInShouldWork() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where quantity in
        defaultInvoiceItemFiltering("quantity.in=" + DEFAULT_QUANTITY + "," + UPDATED_QUANTITY, "quantity.in=" + UPDATED_QUANTITY);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByQuantityIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where quantity is not null
        defaultInvoiceItemFiltering("quantity.specified=true", "quantity.specified=false");
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByQuantityIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where quantity is greater than or equal to
        defaultInvoiceItemFiltering("quantity.greaterThanOrEqual=" + DEFAULT_QUANTITY, "quantity.greaterThanOrEqual=" + UPDATED_QUANTITY);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByQuantityIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where quantity is less than or equal to
        defaultInvoiceItemFiltering("quantity.lessThanOrEqual=" + DEFAULT_QUANTITY, "quantity.lessThanOrEqual=" + SMALLER_QUANTITY);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByQuantityIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where quantity is less than
        defaultInvoiceItemFiltering("quantity.lessThan=" + UPDATED_QUANTITY, "quantity.lessThan=" + DEFAULT_QUANTITY);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByQuantityIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where quantity is greater than
        defaultInvoiceItemFiltering("quantity.greaterThan=" + SMALLER_QUANTITY, "quantity.greaterThan=" + DEFAULT_QUANTITY);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByLineTotalIsEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where lineTotal equals to
        defaultInvoiceItemFiltering("lineTotal.equals=" + DEFAULT_LINE_TOTAL, "lineTotal.equals=" + UPDATED_LINE_TOTAL);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByLineTotalIsInShouldWork() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where lineTotal in
        defaultInvoiceItemFiltering("lineTotal.in=" + DEFAULT_LINE_TOTAL + "," + UPDATED_LINE_TOTAL, "lineTotal.in=" + UPDATED_LINE_TOTAL);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByLineTotalIsNullOrNotNull() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where lineTotal is not null
        defaultInvoiceItemFiltering("lineTotal.specified=true", "lineTotal.specified=false");
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByLineTotalIsGreaterThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where lineTotal is greater than or equal to
        defaultInvoiceItemFiltering(
            "lineTotal.greaterThanOrEqual=" + DEFAULT_LINE_TOTAL,
            "lineTotal.greaterThanOrEqual=" + UPDATED_LINE_TOTAL
        );
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByLineTotalIsLessThanOrEqualToSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where lineTotal is less than or equal to
        defaultInvoiceItemFiltering("lineTotal.lessThanOrEqual=" + DEFAULT_LINE_TOTAL, "lineTotal.lessThanOrEqual=" + SMALLER_LINE_TOTAL);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByLineTotalIsLessThanSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where lineTotal is less than
        defaultInvoiceItemFiltering("lineTotal.lessThan=" + UPDATED_LINE_TOTAL, "lineTotal.lessThan=" + DEFAULT_LINE_TOTAL);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByLineTotalIsGreaterThanSomething() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        // Get all the invoiceItemList where lineTotal is greater than
        defaultInvoiceItemFiltering("lineTotal.greaterThan=" + SMALLER_LINE_TOTAL, "lineTotal.greaterThan=" + DEFAULT_LINE_TOTAL);
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByInvoiceIsEqualToSomething() throws Exception {
        Invoice invoice;
        if (TestUtil.findAll(em, Invoice.class).isEmpty()) {
            invoiceItemRepository.saveAndFlush(invoiceItem);
            invoice = InvoiceResourceIT.createEntity(em);
        } else {
            invoice = TestUtil.findAll(em, Invoice.class).getFirst();
        }
        em.persist(invoice);
        em.flush();
        invoiceItem.setInvoice(invoice);
        invoiceItemRepository.saveAndFlush(invoiceItem);
        Long invoiceId = invoice.getId();
        // Get all the invoiceItemList where invoice equals to invoiceId
        defaultInvoiceItemShouldBeFound("invoiceId.equals=" + invoiceId);

        // Get all the invoiceItemList where invoice equals to (invoiceId + 1)
        defaultInvoiceItemShouldNotBeFound("invoiceId.equals=" + (invoiceId + 1));
    }

    @Test
    @Transactional
    void getAllInvoiceItemsByProductIsEqualToSomething() throws Exception {
        Product product;
        if (TestUtil.findAll(em, Product.class).isEmpty()) {
            invoiceItemRepository.saveAndFlush(invoiceItem);
            product = ProductResourceIT.createEntity(em);
        } else {
            product = TestUtil.findAll(em, Product.class).getFirst();
        }
        em.persist(product);
        em.flush();
        invoiceItem.setProduct(product);
        invoiceItemRepository.saveAndFlush(invoiceItem);
        Long productId = product.getId();
        // Get all the invoiceItemList where product equals to productId
        defaultInvoiceItemShouldBeFound("productId.equals=" + productId);

        // Get all the invoiceItemList where product equals to (productId + 1)
        defaultInvoiceItemShouldNotBeFound("productId.equals=" + (productId + 1));
    }

    private void defaultInvoiceItemFiltering(String shouldBeFound, String shouldNotBeFound) throws Exception {
        defaultInvoiceItemShouldBeFound(shouldBeFound);
        defaultInvoiceItemShouldNotBeFound(shouldNotBeFound);
    }

    /**
     * Executes the search, and checks that the default entity is returned.
     */
    private void defaultInvoiceItemShouldBeFound(String filter) throws Exception {
        restInvoiceItemMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$.[*].id").value(hasItem(invoiceItem.getId().intValue())))
            .andExpect(jsonPath("$.[*].productName").value(hasItem(DEFAULT_PRODUCT_NAME)))
            .andExpect(jsonPath("$.[*].categoryName").value(hasItem(DEFAULT_CATEGORY_NAME)))
            .andExpect(jsonPath("$.[*].unitPrice").value(hasItem(sameNumber(DEFAULT_UNIT_PRICE))))
            .andExpect(jsonPath("$.[*].quantity").value(hasItem(DEFAULT_QUANTITY)))
            .andExpect(jsonPath("$.[*].lineTotal").value(hasItem(sameNumber(DEFAULT_LINE_TOTAL))));

        // Check, that the count call also returns 1
        restInvoiceItemMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("1"));
    }

    /**
     * Executes the search, and checks that the default entity is not returned.
     */
    private void defaultInvoiceItemShouldNotBeFound(String filter) throws Exception {
        restInvoiceItemMockMvc
            .perform(get(ENTITY_API_URL + "?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());

        // Check, that the count call also returns 0
        restInvoiceItemMockMvc
            .perform(get(ENTITY_API_URL + "/count?sort=id,desc&" + filter))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON_VALUE))
            .andExpect(content().string("0"));
    }

    @Test
    @Transactional
    void getNonExistingInvoiceItem() throws Exception {
        // Get the invoiceItem
        restInvoiceItemMockMvc.perform(get(ENTITY_API_URL_ID, Long.MAX_VALUE)).andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void putExistingInvoiceItem() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the invoiceItem
        InvoiceItem updatedInvoiceItem = invoiceItemRepository.findById(invoiceItem.getId()).orElseThrow();
        // Disconnect from session so that the updates on updatedInvoiceItem are not directly saved in db
        em.detach(updatedInvoiceItem);
        updatedInvoiceItem
            .productName(UPDATED_PRODUCT_NAME)
            .categoryName(UPDATED_CATEGORY_NAME)
            .unitPrice(UPDATED_UNIT_PRICE)
            .quantity(UPDATED_QUANTITY)
            .lineTotal(UPDATED_LINE_TOTAL);
        InvoiceItemDTO invoiceItemDTO = invoiceItemMapper.toDto(updatedInvoiceItem);

        restInvoiceItemMockMvc
            .perform(
                put(ENTITY_API_URL_ID, invoiceItemDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(invoiceItemDTO))
            )
            .andExpect(status().isOk());

        // Validate the InvoiceItem in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertPersistedInvoiceItemToMatchAllProperties(updatedInvoiceItem);
    }

    @Test
    @Transactional
    void putNonExistingInvoiceItem() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        invoiceItem.setId(longCount.incrementAndGet());

        // Create the InvoiceItem
        InvoiceItemDTO invoiceItemDTO = invoiceItemMapper.toDto(invoiceItem);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restInvoiceItemMockMvc
            .perform(
                put(ENTITY_API_URL_ID, invoiceItemDTO.getId())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(invoiceItemDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the InvoiceItem in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithIdMismatchInvoiceItem() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        invoiceItem.setId(longCount.incrementAndGet());

        // Create the InvoiceItem
        InvoiceItemDTO invoiceItemDTO = invoiceItemMapper.toDto(invoiceItem);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restInvoiceItemMockMvc
            .perform(
                put(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(om.writeValueAsBytes(invoiceItemDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the InvoiceItem in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void putWithMissingIdPathParamInvoiceItem() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        invoiceItem.setId(longCount.incrementAndGet());

        // Create the InvoiceItem
        InvoiceItemDTO invoiceItemDTO = invoiceItemMapper.toDto(invoiceItem);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restInvoiceItemMockMvc
            .perform(put(ENTITY_API_URL).contentType(MediaType.APPLICATION_JSON).content(om.writeValueAsBytes(invoiceItemDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the InvoiceItem in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void partialUpdateInvoiceItemWithPatch() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the invoiceItem using partial update
        InvoiceItem partialUpdatedInvoiceItem = new InvoiceItem();
        partialUpdatedInvoiceItem.setId(invoiceItem.getId());

        partialUpdatedInvoiceItem.categoryName(UPDATED_CATEGORY_NAME).quantity(UPDATED_QUANTITY);

        restInvoiceItemMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedInvoiceItem.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedInvoiceItem))
            )
            .andExpect(status().isOk());

        // Validate the InvoiceItem in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertInvoiceItemUpdatableFieldsEquals(
            createUpdateProxyForBean(partialUpdatedInvoiceItem, invoiceItem),
            getPersistedInvoiceItem(invoiceItem)
        );
    }

    @Test
    @Transactional
    void fullUpdateInvoiceItemWithPatch() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        long databaseSizeBeforeUpdate = getRepositoryCount();

        // Update the invoiceItem using partial update
        InvoiceItem partialUpdatedInvoiceItem = new InvoiceItem();
        partialUpdatedInvoiceItem.setId(invoiceItem.getId());

        partialUpdatedInvoiceItem
            .productName(UPDATED_PRODUCT_NAME)
            .categoryName(UPDATED_CATEGORY_NAME)
            .unitPrice(UPDATED_UNIT_PRICE)
            .quantity(UPDATED_QUANTITY)
            .lineTotal(UPDATED_LINE_TOTAL);

        restInvoiceItemMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, partialUpdatedInvoiceItem.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(partialUpdatedInvoiceItem))
            )
            .andExpect(status().isOk());

        // Validate the InvoiceItem in the database

        assertSameRepositoryCount(databaseSizeBeforeUpdate);
        assertInvoiceItemUpdatableFieldsEquals(partialUpdatedInvoiceItem, getPersistedInvoiceItem(partialUpdatedInvoiceItem));
    }

    @Test
    @Transactional
    void patchNonExistingInvoiceItem() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        invoiceItem.setId(longCount.incrementAndGet());

        // Create the InvoiceItem
        InvoiceItemDTO invoiceItemDTO = invoiceItemMapper.toDto(invoiceItem);

        // If the entity doesn't have an ID, it will throw BadRequestAlertException
        restInvoiceItemMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, invoiceItemDTO.getId())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(invoiceItemDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the InvoiceItem in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithIdMismatchInvoiceItem() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        invoiceItem.setId(longCount.incrementAndGet());

        // Create the InvoiceItem
        InvoiceItemDTO invoiceItemDTO = invoiceItemMapper.toDto(invoiceItem);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restInvoiceItemMockMvc
            .perform(
                patch(ENTITY_API_URL_ID, longCount.incrementAndGet())
                    .contentType("application/merge-patch+json")
                    .content(om.writeValueAsBytes(invoiceItemDTO))
            )
            .andExpect(status().isBadRequest());

        // Validate the InvoiceItem in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void patchWithMissingIdPathParamInvoiceItem() throws Exception {
        long databaseSizeBeforeUpdate = getRepositoryCount();
        invoiceItem.setId(longCount.incrementAndGet());

        // Create the InvoiceItem
        InvoiceItemDTO invoiceItemDTO = invoiceItemMapper.toDto(invoiceItem);

        // If url ID doesn't match entity ID, it will throw BadRequestAlertException
        restInvoiceItemMockMvc
            .perform(patch(ENTITY_API_URL).contentType("application/merge-patch+json").content(om.writeValueAsBytes(invoiceItemDTO)))
            .andExpect(status().isMethodNotAllowed());

        // Validate the InvoiceItem in the database
        assertSameRepositoryCount(databaseSizeBeforeUpdate);
    }

    @Test
    @Transactional
    void deleteInvoiceItem() throws Exception {
        // Initialize the database
        insertedInvoiceItem = invoiceItemRepository.saveAndFlush(invoiceItem);

        long databaseSizeBeforeDelete = getRepositoryCount();

        // Delete the invoiceItem
        restInvoiceItemMockMvc
            .perform(delete(ENTITY_API_URL_ID, invoiceItem.getId()).accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNoContent());

        // Validate the database contains one less item
        assertDecrementedRepositoryCount(databaseSizeBeforeDelete);
    }

    protected long getRepositoryCount() {
        return invoiceItemRepository.count();
    }

    protected void assertIncrementedRepositoryCount(long countBefore) {
        assertThat(countBefore + 1).isEqualTo(getRepositoryCount());
    }

    protected void assertDecrementedRepositoryCount(long countBefore) {
        assertThat(countBefore - 1).isEqualTo(getRepositoryCount());
    }

    protected void assertSameRepositoryCount(long countBefore) {
        assertThat(countBefore).isEqualTo(getRepositoryCount());
    }

    protected InvoiceItem getPersistedInvoiceItem(InvoiceItem invoiceItem) {
        return invoiceItemRepository.findById(invoiceItem.getId()).orElseThrow();
    }

    protected void assertPersistedInvoiceItemToMatchAllProperties(InvoiceItem expectedInvoiceItem) {
        assertInvoiceItemAllPropertiesEquals(expectedInvoiceItem, getPersistedInvoiceItem(expectedInvoiceItem));
    }

    protected void assertPersistedInvoiceItemToMatchUpdatableProperties(InvoiceItem expectedInvoiceItem) {
        assertInvoiceItemAllUpdatablePropertiesEquals(expectedInvoiceItem, getPersistedInvoiceItem(expectedInvoiceItem));
    }
}
