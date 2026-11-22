import React from 'react';
import { Button, Form } from 'react-bootstrap';

import { PaginationDTO } from 'app/shared/model/loyalty-api.model';

export interface ApiPaginationProps {
  pagination: PaginationDTO;
  onPageChange: (nextPage: number) => void;
  onSizeChange?: (nextSize: number) => void;
  disabled?: boolean;
}

export const ApiPagination = ({ pagination, onPageChange, onSizeChange, disabled = false }: ApiPaginationProps) => {
  const { page, size, totalElements, totalPages } = pagination;
  const safeTotalPages = Math.max(totalPages, 1);

  const firstItem = totalElements === 0 ? 0 : (page - 1) * size + 1;
  const lastItem = Math.min(page * size, totalElements);

  return (
    <div className="loyalty-pagination" data-cy="apiPagination">
      <div className="loyalty-pagination__meta text-muted small">
        Showing {firstItem}–{lastItem} of {totalElements} items
      </div>
      <div className="loyalty-pagination__controls">
        {onSizeChange && (
          <Form.Select
            size="sm"
            className="loyalty-select"
            aria-label="Items per page"
            value={size}
            disabled={disabled}
            onChange={e => onSizeChange(Number.parseInt(e.target.value, 10))}
          >
            <option value={10}>10 / page</option>
            <option value={20}>20 / page</option>
            <option value={50}>50 / page</option>
          </Form.Select>
        )}
        <div className="btn-group btn-group-sm loyalty-pagination__pager" role="group" aria-label="Pagination controls">
          <Button variant="outline-secondary" disabled={disabled || page <= 1} onClick={() => onPageChange(1)}>
            First
          </Button>
          <Button variant="outline-secondary" disabled={disabled || page <= 1} onClick={() => onPageChange(page - 1)}>
            Prev
          </Button>
          <span className="btn btn-outline-secondary disabled text-dark">
            Page {page} / {safeTotalPages}
          </span>
          <Button variant="outline-secondary" disabled={disabled || page >= safeTotalPages} onClick={() => onPageChange(page + 1)}>
            Next
          </Button>
          <Button variant="outline-secondary" disabled={disabled || page >= safeTotalPages} onClick={() => onPageChange(safeTotalPages)}>
            Last
          </Button>
        </div>
      </div>
    </div>
  );
};

export default ApiPagination;
