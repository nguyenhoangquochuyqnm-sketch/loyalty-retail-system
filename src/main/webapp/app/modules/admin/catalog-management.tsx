import React, { useCallback, useEffect, useId, useRef, useState } from 'react';
import { Alert, Badge, Button, Card, Col, Form, InputGroup, Row, Spinner } from 'react-bootstrap';

import { faCheckCircle, faPencilAlt, faPlus, faPowerOff, faSearch, faSync } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ApiPagination from 'app/shared/components/api-pagination';
import NativeModalDialog from 'app/shared/components/modal-dialog';
import ResponsiveTable, { ResponsiveColumn } from 'app/shared/components/responsive-table';
import TwoStepConfirmModal from 'app/shared/components/two-step-confirm-modal';
import { CategoryStatus } from 'app/shared/model/enumerations/category-status.model';
import { ProductStatus } from 'app/shared/model/enumerations/product-status.model';
import { CategoryResponseDTO, PaginationDTO, ProductResponseDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatVnd } from 'app/shared/util/format-utils';

import {
  createCategory,
  createProduct,
  getCategories,
  getProducts,
  updateCategory,
  updateCategoryStatus,
  updateProduct,
  updateProductStatus,
} from './admin-api';

type CatalogTab = 'PRODUCTS' | 'CATEGORIES';

interface ProductFieldErrors {
  code?: string;
  name?: string;
  price?: string;
  categoryId?: string;
}

const validateProductFields = (code: string, name: string, price: string, categoryId: string): ProductFieldErrors => {
  const errors: ProductFieldErrors = {};
  if (!code.trim()) {
    errors.code = 'Product code is required.';
  } else if (code.trim().length > 255) {
    errors.code = 'Product code must not exceed 255 characters.';
  }
  if (!name.trim()) {
    errors.name = 'Product name is required.';
  } else if (name.trim().length > 255) {
    errors.name = 'Product name must not exceed 255 characters.';
  }
  const parsedPrice = Number(price);
  if (!price.trim() || Number.isNaN(parsedPrice) || parsedPrice <= 0) {
    errors.price = 'Price must be greater than 0.';
  }
  if (!categoryId) {
    errors.categoryId = 'Please select an active category.';
  }
  return errors;
};

interface ProductFormDialogProps {
  open: boolean;
  editingProduct: ProductResponseDTO | null;
  activeCategories: CategoryResponseDTO[];
  onClose: () => void;
  onSaved: (message: string) => Promise<void>;
}

const ProductFormDialog = ({ open, editingProduct, activeCategories, onClose, onSaved }: ProductFormDialogProps) => {
  const baseId = useId();
  const [code, setCode] = useState('');
  const [name, setName] = useState('');
  const [price, setPrice] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [touched, setTouched] = useState<{ code?: boolean; name?: boolean; price?: boolean; categoryId?: boolean }>({});
  const [fieldErrors, setFieldErrors] = useState<ProductFieldErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (open) {
      if (editingProduct) {
        setCode(editingProduct.code);
        setName(editingProduct.name);
        setPrice(String(editingProduct.price));
        setCategoryId(editingProduct.categoryId != null ? String(editingProduct.categoryId) : '');
      } else {
        setCode('');
        setName('');
        setPrice('');
        setCategoryId(activeCategories[0] ? String(activeCategories[0].id) : '');
      }
      setTouched({});
      setFieldErrors({});
      setFormError(null);
    }
  }, [open, editingProduct, activeCategories]);

  const handleClose = () => {
    if (!saving) {
      onClose();
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const errs = validateProductFields(code, name, price, categoryId);
    setTouched({ code: true, name: true, price: true, categoryId: true });
    setFieldErrors(errs);
    if (Object.keys(errs).length > 0) {
      return;
    }

    setSaving(true);
    setFormError(null);
    const payload = {
      code: code.trim(),
      name: name.trim(),
      price: Number(price),
      categoryId: Number.parseInt(categoryId, 10),
    };
    try {
      if (editingProduct) {
        const updated = await updateProduct(editingProduct.id, payload);
        await onSaved(`Updated product "${updated.name}" (${updated.code}).`);
      } else {
        const created = await createProduct(payload);
        await onSaved(`Created product "${created.name}" (${created.code}).`);
      }
    } catch (err) {
      setFormError(parseBackendError(err, 'Unable to save product.').message);
    } finally {
      setSaving(false);
    }
  };

  const formId = `${baseId}-product-form`;

  return (
    <NativeModalDialog
      open={open}
      title={editingProduct ? `Edit Product: ${editingProduct.name}` : 'Add New Product'}
      onClose={handleClose}
      closedBy={saving ? 'none' : 'closerequest'}
      size="sm"
      dataCy="productFormDialog"
      footer={
        <>
          <Button variant="outline-secondary" type="button" onClick={handleClose} disabled={saving}>
            Cancel
          </Button>
          <Button variant="primary" type="submit" form={formId} disabled={saving} data-cy="productFormSubmitBtn">
            {saving ? 'Saving...' : editingProduct ? 'Save Changes' : 'Create Product'}
          </Button>
        </>
      }
    >
      <Form id={formId} onSubmit={e => void handleSubmit(e)} noValidate className="d-flex flex-column gap-3">
        {formError && (
          <Alert variant="danger" className="mb-0" role="alert" data-cy="productFormErrorAlert">
            {formError}
          </Alert>
        )}
        <div>
          <Form.Label htmlFor={`${baseId}-pf-code`}>
            SKU / Product Code <span aria-hidden="true">*</span>
          </Form.Label>
          <Form.Control
            id={`${baseId}-pf-code`}
            name="code"
            type="text"
            autoCorrect="off"
            autoCapitalize="none"
            spellCheck={false}
            required
            maxLength={255}
            value={code}
            autoFocus
            aria-invalid={Boolean(touched.code && fieldErrors.code)}
            aria-describedby={touched.code && fieldErrors.code ? `${baseId}-pf-code-err` : undefined}
            onChange={e => {
              const next = e.target.value;
              setCode(next);
              if (fieldErrors.code && next.trim()) {
                setFieldErrors(prev => ({ ...prev, code: undefined }));
              }
            }}
            onBlur={() => {
              setTouched(prev => ({ ...prev, code: true }));
              const errs = validateProductFields(code, name, price, categoryId);
              setFieldErrors(prev => ({ ...prev, code: errs.code }));
            }}
            data-cy="productCodeInput"
          />
          {touched.code && fieldErrors.code && (
            <div id={`${baseId}-pf-code-err`} className="text-danger small mt-1">
              {fieldErrors.code}
            </div>
          )}
        </div>

        <div>
          <Form.Label htmlFor={`${baseId}-pf-name`}>
            Product Name <span aria-hidden="true">*</span>
          </Form.Label>
          <Form.Control
            id={`${baseId}-pf-name`}
            name="name"
            type="text"
            required
            maxLength={255}
            value={name}
            aria-invalid={Boolean(touched.name && fieldErrors.name)}
            aria-describedby={touched.name && fieldErrors.name ? `${baseId}-pf-name-err` : undefined}
            onChange={e => {
              const next = e.target.value;
              setName(next);
              if (fieldErrors.name && next.trim()) {
                setFieldErrors(prev => ({ ...prev, name: undefined }));
              }
            }}
            onBlur={() => {
              setTouched(prev => ({ ...prev, name: true }));
              const errs = validateProductFields(code, name, price, categoryId);
              setFieldErrors(prev => ({ ...prev, name: errs.name }));
            }}
            data-cy="productNameInput"
          />
          {touched.name && fieldErrors.name && (
            <div id={`${baseId}-pf-name-err`} className="text-danger small mt-1">
              {fieldErrors.name}
            </div>
          )}
        </div>

        <div>
          <Form.Label htmlFor={`${baseId}-pf-price`}>
            Price (VND) <span aria-hidden="true">*</span>
          </Form.Label>
          <Form.Control
            id={`${baseId}-pf-price`}
            name="price"
            type="number"
            min={1}
            step="any"
            required
            value={price}
            aria-invalid={Boolean(touched.price && fieldErrors.price)}
            aria-describedby={touched.price && fieldErrors.price ? `${baseId}-pf-price-err` : undefined}
            onChange={e => {
              const next = e.target.value;
              setPrice(next);
              if (fieldErrors.price && Number(next) > 0) {
                setFieldErrors(prev => ({ ...prev, price: undefined }));
              }
            }}
            onBlur={() => {
              setTouched(prev => ({ ...prev, price: true }));
              const errs = validateProductFields(code, name, price, categoryId);
              setFieldErrors(prev => ({ ...prev, price: errs.price }));
            }}
            data-cy="productPriceInput"
          />
          {touched.price && fieldErrors.price && (
            <div id={`${baseId}-pf-price-err`} className="text-danger small mt-1">
              {fieldErrors.price}
            </div>
          )}
        </div>

        <div>
          <Form.Label htmlFor={`${baseId}-pf-cat`}>
            Category <span aria-hidden="true">*</span>
          </Form.Label>
          <Form.Select
            id={`${baseId}-pf-cat`}
            name="categoryId"
            required
            value={categoryId}
            aria-invalid={Boolean(touched.categoryId && fieldErrors.categoryId)}
            aria-describedby={touched.categoryId && fieldErrors.categoryId ? `${baseId}-pf-cat-err` : undefined}
            onChange={e => {
              const next = e.target.value;
              setCategoryId(next);
              if (fieldErrors.categoryId && next) {
                setFieldErrors(prev => ({ ...prev, categoryId: undefined }));
              }
            }}
            onBlur={() => {
              setTouched(prev => ({ ...prev, categoryId: true }));
              const errs = validateProductFields(code, name, price, categoryId);
              setFieldErrors(prev => ({ ...prev, categoryId: errs.categoryId }));
            }}
            data-cy="productCategorySelect"
          >
            <option value="">Select category...</option>
            {activeCategories.map(cat => (
              <option key={cat.id} value={cat.id}>
                {cat.name}
              </option>
            ))}
          </Form.Select>
          {touched.categoryId && fieldErrors.categoryId && (
            <div id={`${baseId}-pf-cat-err`} className="text-danger small mt-1">
              {fieldErrors.categoryId}
            </div>
          )}
        </div>
      </Form>
    </NativeModalDialog>
  );
};

interface CategoryFormDialogProps {
  open: boolean;
  editingCategory: CategoryResponseDTO | null;
  onClose: () => void;
  onSaved: (message: string, isEdit: boolean) => Promise<void>;
}

const CategoryFormDialog = ({ open, editingCategory, onClose, onSaved }: CategoryFormDialogProps) => {
  const baseId = useId();
  const [name, setName] = useState('');
  const [nameError, setNameError] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (open) {
      setName(editingCategory ? editingCategory.name : '');
      setNameError(null);
      setFormError(null);
    }
  }, [open, editingCategory]);

  const handleClose = () => {
    if (!saving) {
      onClose();
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = name.trim();
    if (!trimmed) {
      setNameError('Category name is required.');
      return;
    }

    setSaving(true);
    setFormError(null);
    try {
      if (editingCategory) {
        const updated = await updateCategory(editingCategory.id, { name: trimmed });
        await onSaved(`Updated category to "${updated.name}".`, true);
      } else {
        const created = await createCategory({ name: trimmed });
        await onSaved(`Created category "${created.name}".`, false);
      }
    } catch (err) {
      setFormError(parseBackendError(err, 'Unable to save category.').message);
    } finally {
      setSaving(false);
    }
  };

  const formId = `${baseId}-category-form`;

  return (
    <NativeModalDialog
      open={open}
      title={editingCategory ? `Edit Category: ${editingCategory.name}` : 'Add New Category'}
      onClose={handleClose}
      closedBy={saving ? 'none' : 'closerequest'}
      size="sm"
      dataCy="categoryFormDialog"
      footer={
        <>
          <Button variant="outline-secondary" type="button" onClick={handleClose} disabled={saving}>
            Cancel
          </Button>
          <Button variant="primary" type="submit" form={formId} disabled={saving} data-cy="categoryFormSubmitBtn">
            {saving ? 'Saving...' : editingCategory ? 'Save Changes' : 'Create Category'}
          </Button>
        </>
      }
    >
      <Form id={formId} onSubmit={e => void handleSubmit(e)} noValidate className="d-flex flex-column gap-3">
        {formError && (
          <Alert variant="danger" className="mb-0" role="alert" data-cy="categoryFormErrorAlert">
            {formError}
          </Alert>
        )}
        <div>
          <Form.Label htmlFor={`${baseId}-cf-name`}>
            Category Name <span aria-hidden="true">*</span>
          </Form.Label>
          <Form.Control
            id={`${baseId}-cf-name`}
            name="name"
            type="text"
            required
            maxLength={255}
            value={name}
            autoFocus
            aria-invalid={Boolean(nameError)}
            aria-describedby={nameError ? `${baseId}-cf-name-err` : undefined}
            onChange={e => {
              const next = e.target.value;
              setName(next);
              if (nameError && next.trim()) {
                setNameError(null);
              }
            }}
            data-cy="categoryNameInput"
          />
          {nameError && (
            <div id={`${baseId}-cf-name-err`} className="text-danger small mt-1">
              {nameError}
            </div>
          )}
        </div>
      </Form>
    </NativeModalDialog>
  );
};

export const CatalogManagement = () => {
  const baseId = useId();
  const productsTabRef = useRef<HTMLButtonElement>(null);
  const categoriesTabRef = useRef<HTMLButtonElement>(null);

  const [activeTab, setActiveTab] = useState<CatalogTab>('PRODUCTS');

  const [allCategories, setAllCategories] = useState<CategoryResponseDTO[]>([]);
  const [catStatusFilter, setCatStatusFilter] = useState<CategoryStatus | ''>('');
  const [loadingCategories, setLoadingCategories] = useState(true);

  const [searchInput, setSearchInput] = useState('');
  const [appliedSearch, setAppliedSearch] = useState('');
  const [productCategoryFilter, setProductCategoryFilter] = useState<string>('');
  const [productStatusFilter, setProductStatusFilter] = useState<ProductStatus | ''>('');
  const [products, setProducts] = useState<ProductResponseDTO[]>([]);
  const [productPagination, setProductPagination] = useState<PaginationDTO>({ page: 1, size: 20, totalElements: 0, totalPages: 1 });
  const [loadingProducts, setLoadingProducts] = useState(true);

  const [pageError, setPageError] = useState<string | null>(null);
  const [successNotice, setSuccessNotice] = useState<string | null>(null);

  const [productModalOpen, setProductModalOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState<ProductResponseDTO | null>(null);
  const [togglingProductId, setTogglingProductId] = useState<number | null>(null);

  const [categoryModalOpen, setCategoryModalOpen] = useState(false);
  const [editingCategory, setEditingCategory] = useState<CategoryResponseDTO | null>(null);
  const [togglingCategoryId, setTogglingCategoryId] = useState<number | null>(null);

  const [confirmDeactivateCat, setConfirmDeactivateCat] = useState<{
    category: CategoryResponseDTO;
    activeRules: string[];
  } | null>(null);
  const [confirmingDeactivateCat, setConfirmingDeactivateCat] = useState(false);

  const loadCategoriesList = useCallback(async () => {
    setLoadingCategories(true);
    try {
      const res = await getCategories();
      setAllCategories(res.data);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to load product categories.').message);
    } finally {
      setLoadingCategories(false);
    }
  }, []);

  const loadProductsList = useCallback(
    async (search: string, categoryIdStr: string, status: ProductStatus | '', page: number, size: number) => {
      setLoadingProducts(true);
      setPageError(null);
      try {
        const res = await getProducts({
          search,
          categoryId: categoryIdStr ? Number.parseInt(categoryIdStr, 10) : undefined,
          status,
          page,
          size,
        });
        setProducts(res.data);
        setProductPagination(res.pagination);
      } catch (err) {
        setPageError(parseBackendError(err, 'Unable to load products.').message);
      } finally {
        setLoadingProducts(false);
      }
    },
    [],
  );

  useEffect(() => {
    void loadCategoriesList();
  }, [loadCategoriesList]);

  useEffect(() => {
    void loadProductsList(appliedSearch, productCategoryFilter, productStatusFilter, 1, productPagination.size);
  }, [loadProductsList, appliedSearch, productCategoryFilter, productStatusFilter]);

  const activeCategories = allCategories.filter(c => c.status === CategoryStatus.ACTIVE);
  const displayedCategories = catStatusFilter ? allCategories.filter(c => c.status === catStatusFilter) : allCategories;

  const handleTabKeyDown = (e: React.KeyboardEvent<HTMLButtonElement>) => {
    if (e.key === 'ArrowRight' || e.key === 'ArrowLeft' || e.key === 'Home' || e.key === 'End') {
      e.preventDefault();
      const nextTab: CatalogTab =
        e.key === 'Home' ? 'PRODUCTS' : e.key === 'End' ? 'CATEGORIES' : activeTab === 'PRODUCTS' ? 'CATEGORIES' : 'PRODUCTS';
      setActiveTab(nextTab);
      if (nextTab === 'PRODUCTS') {
        productsTabRef.current?.focus();
      } else {
        categoriesTabRef.current?.focus();
      }
    }
  };

  const handleToggleProductStatus = async (product: ProductResponseDTO) => {
    const nextStatus = product.status === ProductStatus.ACTIVE ? ProductStatus.INACTIVE : ProductStatus.ACTIVE;
    setTogglingProductId(product.id);
    setPageError(null);
    try {
      await updateProductStatus(product.id, { status: nextStatus });
      setSuccessNotice(`Product "${product.name}" is now ${nextStatus}.`);
      await loadProductsList(appliedSearch, productCategoryFilter, productStatusFilter, productPagination.page, productPagination.size);
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to update product status.').message);
    } finally {
      setTogglingProductId(null);
    }
  };

  const handleToggleCategoryStatus = async (category: CategoryResponseDTO) => {
    const nextStatus = category.status === CategoryStatus.ACTIVE ? CategoryStatus.INACTIVE : CategoryStatus.ACTIVE;
    setTogglingCategoryId(category.id);
    setPageError(null);
    try {
      await updateCategoryStatus(category.id, { status: nextStatus, confirm: false });
      setSuccessNotice(`Category "${category.name}" is now ${nextStatus}.`);
      await loadCategoriesList();
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to update category status.');
      if (parsed.status === 409 && parsed.code === 'CONFIRMATION_REQUIRED') {
        const rawRules = parsed.details[0]?.activeRules;
        const activeRules = Array.isArray(rawRules) ? rawRules.map(item => String(item)) : [];
        setConfirmDeactivateCat({ category, activeRules });
      } else {
        setPageError(parsed.message);
      }
    } finally {
      setTogglingCategoryId(null);
    }
  };

  const handleConfirmDeactivateCategory = async () => {
    if (!confirmDeactivateCat) {
      return;
    }
    const { category } = confirmDeactivateCat;
    setConfirmingDeactivateCat(true);
    try {
      await updateCategoryStatus(category.id, { status: CategoryStatus.INACTIVE, confirm: true });
      setConfirmDeactivateCat(null);
      setSuccessNotice(`Category "${category.name}" has been deactivated.`);
      await loadCategoriesList();
    } catch (err) {
      setPageError(parseBackendError(err, 'Unable to deactivate category.').message);
      setConfirmDeactivateCat(null);
    } finally {
      setConfirmingDeactivateCat(false);
    }
  };

  const productColumns: ResponsiveColumn<ProductResponseDTO>[] = [
    {
      key: 'name',
      header: 'Product',
      render: row => (
        <div>
          <div className="fw-semibold">{row.name}</div>
          <code className="small text-muted">{row.code}</code>
        </div>
      ),
    },
    {
      key: 'category',
      header: 'Category',
      render: row => <span>{row.categoryName || '—'}</span>,
    },
    {
      key: 'price',
      header: 'Unit Price',
      align: 'end',
      render: row => <span className="tabular-nums fw-semibold">{formatVnd(row.price)}</span>,
    },
    {
      key: 'status',
      header: 'Status',
      render: row => (
        <Badge bg={row.status === ProductStatus.ACTIVE ? 'success' : 'secondary'} data-cy={`productStatus-${row.id}`}>
          {row.status}
        </Badge>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'end',
      render(row) {
        const isActive = row.status === ProductStatus.ACTIVE;
        const isBusy = togglingProductId === row.id;
        return (
          <div className="d-inline-flex flex-wrap justify-content-end gap-1">
            <Button
              variant="outline-secondary"
              size="sm"
              onClick={() => {
                setEditingProduct(row);
                setProductModalOpen(true);
              }}
              data-cy={`editProductBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={faPencilAlt} className="me-1" aria-hidden="true" />
              Edit
            </Button>
            <Button
              variant={isActive ? 'outline-danger' : 'outline-success'}
              size="sm"
              disabled={isBusy}
              onClick={() => void handleToggleProductStatus(row)}
              data-cy={`toggleProductStatusBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={isActive ? faPowerOff : faCheckCircle} className="me-1" aria-hidden="true" />
              {isBusy ? 'Updating...' : isActive ? 'Deactivate' : 'Activate'}
            </Button>
          </div>
        );
      },
    },
  ];

  const categoryColumns: ResponsiveColumn<CategoryResponseDTO>[] = [
    {
      key: 'name',
      header: 'Category',
      render: row => (
        <div>
          <div className="fw-semibold">{row.name}</div>
          <div className="text-muted small">#{row.id}</div>
        </div>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      render: row => (
        <Badge bg={row.status === CategoryStatus.ACTIVE ? 'success' : 'secondary'} data-cy={`categoryStatus-${row.id}`}>
          {row.status}
        </Badge>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'end',
      render(row) {
        const isActive = row.status === CategoryStatus.ACTIVE;
        const isBusy = togglingCategoryId === row.id;
        return (
          <div className="d-inline-flex flex-wrap justify-content-end gap-1">
            <Button
              variant="outline-secondary"
              size="sm"
              onClick={() => {
                setEditingCategory(row);
                setCategoryModalOpen(true);
              }}
              data-cy={`editCategoryBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={faPencilAlt} className="me-1" aria-hidden="true" />
              Edit
            </Button>
            <Button
              variant={isActive ? 'outline-danger' : 'outline-success'}
              size="sm"
              disabled={isBusy}
              onClick={() => void handleToggleCategoryStatus(row)}
              data-cy={`toggleCategoryStatusBtn-${row.id}`}
            >
              <FontAwesomeIcon icon={isActive ? faPowerOff : faCheckCircle} className="me-1" aria-hidden="true" />
              {isBusy ? 'Updating...' : isActive ? 'Deactivate' : 'Activate'}
            </Button>
          </div>
        );
      },
    },
  ];

  const productsTabId = `${baseId}-tab-products`;
  const categoriesTabId = `${baseId}-tab-categories`;

  return (
    <div className="d-flex flex-column gap-3" data-cy="catalogManagementPage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">Products &amp; Categories</h1>
          <p className="text-muted mb-0">Manage retail product SKUs, pricing, and category organization.</p>
        </div>
        <div className="d-flex gap-2">
          <Button
            variant="outline-secondary"
            size="sm"
            onClick={() => {
              void loadCategoriesList();
              void loadProductsList(
                appliedSearch,
                productCategoryFilter,
                productStatusFilter,
                productPagination.page,
                productPagination.size,
              );
            }}
            disabled={loadingProducts || loadingCategories}
          >
            <FontAwesomeIcon icon={faSync} className="me-1" aria-hidden="true" />
            Refresh
          </Button>
          {activeTab === 'PRODUCTS' ? (
            <Button
              variant="primary"
              size="sm"
              onClick={() => {
                setEditingProduct(null);
                setProductModalOpen(true);
              }}
              data-cy="addProductBtn"
            >
              <FontAwesomeIcon icon={faPlus} className="me-1" aria-hidden="true" />
              Add Product
            </Button>
          ) : (
            <Button
              variant="primary"
              size="sm"
              onClick={() => {
                setEditingCategory(null);
                setCategoryModalOpen(true);
              }}
              data-cy="addCategoryBtn"
            >
              <FontAwesomeIcon icon={faPlus} className="me-1" aria-hidden="true" />
              Add Category
            </Button>
          )}
        </div>
      </div>

      {successNotice && (
        <Alert variant="success" dismissible onClose={() => setSuccessNotice(null)} role="status" data-cy="catalogSuccessAlert">
          {successNotice}
        </Alert>
      )}

      {pageError && (
        <Alert variant="danger" role="alert" data-cy="catalogErrorAlert">
          {pageError}
        </Alert>
      )}

      <div role="tablist" aria-label="Catalog sections" className="loyalty-tablist">
        <button
          ref={productsTabRef}
          type="button"
          role="tab"
          id={productsTabId}
          aria-selected={activeTab === 'PRODUCTS'}
          tabIndex={activeTab === 'PRODUCTS' ? 0 : -1}
          className="loyalty-tab"
          onClick={() => setActiveTab('PRODUCTS')}
          onKeyDown={handleTabKeyDown}
          data-cy="catalogProductsTab"
        >
          Products
        </button>
        <button
          ref={categoriesTabRef}
          type="button"
          role="tab"
          id={categoriesTabId}
          aria-selected={activeTab === 'CATEGORIES'}
          tabIndex={activeTab === 'CATEGORIES' ? 0 : -1}
          className="loyalty-tab"
          onClick={() => setActiveTab('CATEGORIES')}
          onKeyDown={handleTabKeyDown}
          data-cy="catalogCategoriesTab"
        >
          Categories
        </button>
      </div>

      <div role="tabpanel" aria-labelledby={productsTabId} hidden={activeTab !== 'PRODUCTS'}>
        <Card className="shadow-sm">
          <Card.Body>
            <search>
              <Form
                onSubmit={e => {
                  e.preventDefault();
                  setAppliedSearch(searchInput.trim());
                }}
              >
                <Row className="g-2 mb-3 align-items-end">
                  <Col md={4}>
                    <Form.Label htmlFor={`${baseId}-p-search`}>Search Code or Name</Form.Label>
                    <InputGroup size="sm">
                      <Form.Control
                        id={`${baseId}-p-search`}
                        name="search"
                        type="search"
                        placeholder="Search products..."
                        autoCorrect="off"
                        autoCapitalize="none"
                        spellCheck={false}
                        value={searchInput}
                        onChange={e => setSearchInput(e.target.value)}
                        data-cy="productSearchInput"
                      />
                      <Button variant="outline-primary" type="submit" data-cy="productSearchSubmitBtn">
                        <FontAwesomeIcon icon={faSearch} aria-hidden="true" />
                        <span className="visually-hidden">Search</span>
                      </Button>
                    </InputGroup>
                  </Col>
                  <Col sm={6} md={4}>
                    <Form.Label htmlFor={`${baseId}-p-cat`}>Category</Form.Label>
                    <Form.Select
                      id={`${baseId}-p-cat`}
                      size="sm"
                      value={productCategoryFilter}
                      onChange={e => setProductCategoryFilter(e.target.value)}
                      data-cy="productCategoryFilter"
                    >
                      <option value="">All categories</option>
                      {allCategories.map(c => (
                        <option key={c.id} value={c.id}>
                          {c.name}
                          {c.status === CategoryStatus.INACTIVE ? ' (Inactive)' : ''}
                        </option>
                      ))}
                    </Form.Select>
                  </Col>
                  <Col sm={6} md={3}>
                    <Form.Label htmlFor={`${baseId}-p-status`}>Status</Form.Label>
                    <Form.Select
                      id={`${baseId}-p-status`}
                      size="sm"
                      value={productStatusFilter}
                      onChange={e => setProductStatusFilter(e.target.value as ProductStatus | '')}
                      data-cy="productStatusFilter"
                    >
                      <option value="">All statuses</option>
                      <option value={ProductStatus.ACTIVE}>ACTIVE</option>
                      <option value={ProductStatus.INACTIVE}>INACTIVE</option>
                    </Form.Select>
                  </Col>
                </Row>
              </Form>
            </search>

            {loadingProducts ? (
              <div className="d-flex align-items-center justify-content-center py-5 gap-2">
                <Spinner animation="border" size="sm" role="status" />
                <span>Loading products...</span>
              </div>
            ) : (
              <>
                <ResponsiveTable
                  caption="Retail Product Catalog"
                  columns={productColumns}
                  rows={products}
                  getRowKey={row => row.id}
                  emptyMessage="No products match the selected filters."
                  dataCy="productsTable"
                />
                <ApiPagination
                  pagination={productPagination}
                  disabled={loadingProducts}
                  onPageChange={nextPage =>
                    void loadProductsList(appliedSearch, productCategoryFilter, productStatusFilter, nextPage, productPagination.size)
                  }
                  onSizeChange={nextSize => void loadProductsList(appliedSearch, productCategoryFilter, productStatusFilter, 1, nextSize)}
                />
              </>
            )}
          </Card.Body>
        </Card>
      </div>

      <div role="tabpanel" aria-labelledby={categoriesTabId} hidden={activeTab !== 'CATEGORIES'}>
        <Card className="shadow-sm">
          <Card.Body>
            <search>
              <Row className="g-2 mb-3 align-items-end">
                <Col sm={6} md={3}>
                  <Form.Label htmlFor={`${baseId}-c-status`}>Status</Form.Label>
                  <Form.Select
                    id={`${baseId}-c-status`}
                    size="sm"
                    value={catStatusFilter}
                    onChange={e => setCatStatusFilter(e.target.value as CategoryStatus | '')}
                    data-cy="categoryStatusFilter"
                  >
                    <option value="">All statuses</option>
                    <option value={CategoryStatus.ACTIVE}>ACTIVE</option>
                    <option value={CategoryStatus.INACTIVE}>INACTIVE</option>
                  </Form.Select>
                </Col>
              </Row>
            </search>

            {loadingCategories ? (
              <div className="d-flex align-items-center justify-content-center py-5 gap-2">
                <Spinner animation="border" size="sm" role="status" />
                <span>Loading categories...</span>
              </div>
            ) : (
              <ResponsiveTable
                caption="Product Categories"
                columns={categoryColumns}
                rows={displayedCategories}
                getRowKey={row => row.id}
                emptyMessage="No categories found."
                dataCy="categoriesTable"
              />
            )}
          </Card.Body>
        </Card>
      </div>

      <ProductFormDialog
        open={productModalOpen}
        editingProduct={editingProduct}
        activeCategories={activeCategories}
        onClose={() => setProductModalOpen(false)}
        onSaved={async msg => {
          setProductModalOpen(false);
          setSuccessNotice(msg);
          await loadProductsList(appliedSearch, productCategoryFilter, productStatusFilter, productPagination.page, productPagination.size);
        }}
      />

      <CategoryFormDialog
        open={categoryModalOpen}
        editingCategory={editingCategory}
        onClose={() => setCategoryModalOpen(false)}
        onSaved={async (msg, isEdit) => {
          setCategoryModalOpen(false);
          setSuccessNotice(msg);
          if (isEdit) {
            await Promise.all([
              loadCategoriesList(),
              loadProductsList(appliedSearch, productCategoryFilter, productStatusFilter, productPagination.page, productPagination.size),
            ]);
          } else {
            await loadCategoriesList();
          }
        }}
      />

      <TwoStepConfirmModal
        open={confirmDeactivateCat !== null}
        title="Confirm Category Deactivation"
        confirmLabel="Deactivate Category"
        confirmVariant="danger"
        destructive
        loading={confirmingDeactivateCat}
        dataCy="confirmDeactivateCategoryDialog"
        message={
          confirmDeactivateCat && (
            <div className="d-flex flex-column gap-2">
              <p className="mb-0">
                Category <strong>{confirmDeactivateCat.category.name}</strong> is referenced by active earning rule(s):
              </p>
              {confirmDeactivateCat.activeRules.length > 0 && (
                <ul className="mb-0 ps-3">
                  {confirmDeactivateCat.activeRules.map(ruleName => (
                    <li key={ruleName}>
                      <strong>{ruleName}</strong>
                    </li>
                  ))}
                </ul>
              )}
              <p className="text-muted small mb-0">
                Deactivating this category does not delete existing products or rules, but new products cannot be placed into it.
              </p>
            </div>
          )
        }
        onCancel={() => {
          if (!confirmingDeactivateCat) {
            setConfirmDeactivateCat(null);
          }
        }}
        onConfirm={() => void handleConfirmDeactivateCategory()}
      />
    </div>
  );
};

export default CatalogManagement;
