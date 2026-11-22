import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Alert, Badge, Button, Card, Col, Form, Row, Spinner } from 'react-bootstrap';

import { faEye, faFilter, faSync } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ApiPagination from 'app/shared/components/api-pagination';
import NativeModalDialog from 'app/shared/components/modal-dialog';
import ResponsiveTable, { ResponsiveColumn } from 'app/shared/components/responsive-table';
import {
  CustomerInvoiceDetailResponseDTO,
  CustomerInvoiceItemDTO,
  CustomerInvoiceSummaryResponseDTO,
  PaginationDTO,
} from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatBusinessDateTime, formatDiscountLabel, formatPoints, formatVnd, isValidDateRange } from 'app/shared/util/format-utils';

import { getCustomerInvoiceDetail, getCustomerInvoices } from './customer-api';

export const CustomerInvoices = () => {
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [invoices, setInvoices] = useState<CustomerInvoiceSummaryResponseDTO[]>([]);
  const [pagination, setPagination] = useState<PaginationDTO>({ page: 1, size: 20, totalElements: 0, totalPages: 1 });
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const [detailLoading, setDetailLoading] = useState(false);
  const [detailError, setDetailError] = useState<string | null>(null);
  const [selectedInvoice, setSelectedInvoice] = useState<CustomerInvoiceDetailResponseDTO | null>(null);
  const [detailOpen, setDetailOpen] = useState(false);

  const dateRangeValid = isValidDateRange(fromDate, toDate);

  const loadInvoices = useCallback(
    async (page: number, size: number, fromVal = fromDate, toVal = toDate) => {
      if (!isValidDateRange(fromVal, toVal)) {
        setErrorMessage('Start date must not be after end date.');
        return;
      }
      setLoading(true);
      setErrorMessage(null);
      try {
        const res = await getCustomerInvoices({
          from: fromVal || undefined,
          to: toVal || undefined,
          page,
          size,
        });
        setInvoices(res.data);
        setPagination(res.pagination);
      } catch (err) {
        setErrorMessage(parseBackendError(err, 'Unable to load purchase history.').message);
      } finally {
        setLoading(false);
      }
    },
    [fromDate, toDate],
  );

  useEffect(() => {
    void loadInvoices(1, 20, '', '');
  }, []);

  const openInvoiceDetail = async (id: number) => {
    setDetailOpen(true);
    setDetailLoading(true);
    setDetailError(null);
    setSelectedInvoice(null);
    try {
      const detail = await getCustomerInvoiceDetail(id);
      setSelectedInvoice(detail);
    } catch (err) {
      setDetailError(parseBackendError(err, 'Unable to load invoice details.').message);
    } finally {
      setDetailLoading(false);
    }
  };

  const handleFilterSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    void loadInvoices(1, pagination.size, fromDate, toDate);
  };

  const handleResetFilters = () => {
    setFromDate('');
    setToDate('');
    void loadInvoices(1, pagination.size, '', '');
  };

  const columns: ResponsiveColumn<CustomerInvoiceSummaryResponseDTO>[] = useMemo(
    () => [
      {
        key: 'invoiceNo',
        header: 'Invoice No',
        render: row => <span className="font-monospace">{row.invoiceNo}</span>,
      },
      {
        key: 'paidAt',
        header: 'Paid At',
        render: row => formatBusinessDateTime(row.paidAt),
      },
      {
        key: 'storeName',
        header: 'Store',
        render: row => row.storeName,
      },
      {
        key: 'total',
        header: 'Total Paid',
        align: 'end',
        render: row => <strong>{formatVnd(row.total)}</strong>,
      },
      {
        key: 'pointsEarned',
        header: 'Points Earned',
        align: 'end',
        render: row => <Badge bg={row.pointsEarned > 0 ? 'success' : 'secondary'}>+{formatPoints(row.pointsEarned)} pts</Badge>,
      },
      {
        key: 'actions',
        header: 'Receipt',
        align: 'end',
        render: row => (
          <Button
            variant="outline-primary"
            size="sm"
            onClick={e => {
              e.stopPropagation();
              void openInvoiceDetail(row.id);
            }}
            data-cy={`invoice-detail-btn-${row.id}`}
          >
            <FontAwesomeIcon icon={faEye} className="me-1" aria-hidden="true" />
            View
          </Button>
        ),
      },
    ],
    [],
  );

  const itemColumns: ResponsiveColumn<CustomerInvoiceItemDTO>[] = useMemo(
    () => [
      {
        key: 'productName',
        header: 'Item',
        render: item => item.productName,
      },
      {
        key: 'categoryName',
        header: 'Category',
        render: item => item.categoryName || '—',
      },
      {
        key: 'unitPrice',
        header: 'Unit Price',
        align: 'end',
        render: item => formatVnd(item.unitPrice),
      },
      {
        key: 'quantity',
        header: 'Qty',
        align: 'center',
        render: item => item.quantity,
      },
      {
        key: 'lineTotal',
        header: 'Subtotal',
        align: 'end',
        render: item => <strong>{formatVnd(item.lineTotal)}</strong>,
      },
    ],
    [],
  );

  return (
    <div className="d-flex flex-column gap-3" data-cy="customerInvoicesPage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">Purchase History</h1>
          <p className="text-muted mb-0">Paid invoices and earned reward points across all branches.</p>
        </div>
        <Button
          variant="outline-secondary"
          size="sm"
          onClick={() => void loadInvoices(pagination.page, pagination.size)}
          disabled={loading}
        >
          <FontAwesomeIcon icon={faSync} aria-hidden="true" /> Refresh
        </Button>
      </div>

      <Card className="shadow-sm">
        <Card.Body>
          <Form onSubmit={handleFilterSubmit}>
            <Row className="g-3 align-items-end">
              <Col sm={6} md={4}>
                <Form.Group controlId="invoices-from">
                  <Form.Label className="small fw-semibold">From Date</Form.Label>
                  <Form.Control
                    type="date"
                    value={fromDate}
                    isInvalid={!dateRangeValid}
                    onChange={e => setFromDate((e.target as HTMLInputElement).value)}
                  />
                </Form.Group>
              </Col>
              <Col sm={6} md={4}>
                <Form.Group controlId="invoices-to">
                  <Form.Label className="small fw-semibold">To Date</Form.Label>
                  <Form.Control
                    type="date"
                    value={toDate}
                    isInvalid={!dateRangeValid}
                    onChange={e => setToDate((e.target as HTMLInputElement).value)}
                  />
                </Form.Group>
              </Col>
              <Col md={4} className="d-flex gap-2">
                <Button type="submit" variant="primary" className="flex-fill" disabled={loading || !dateRangeValid}>
                  <FontAwesomeIcon icon={faFilter} className="me-1" aria-hidden="true" />
                  Apply
                </Button>
                <Button type="button" variant="outline-secondary" className="flex-fill" onClick={handleResetFilters} disabled={loading}>
                  Reset
                </Button>
              </Col>
            </Row>
            {!dateRangeValid && <div className="text-danger small mt-2">Start date must not be after end date.</div>}
          </Form>
        </Card.Body>
      </Card>

      {errorMessage && <Alert variant="danger">{errorMessage}</Alert>}

      {loading ? (
        <div className="d-flex align-items-center justify-content-center py-5 gap-2">
          <Spinner animation="border" size="sm" role="status" />
          <span>Loading purchase history...</span>
        </div>
      ) : (
        <>
          <ResponsiveTable
            caption="Paid purchase invoices"
            columns={columns}
            rows={invoices}
            getRowKey={row => row.id}
            onRowClick={row => void openInvoiceDetail(row.id)}
            emptyMessage="No paid invoices found for the selected date range."
            dataCy="invoicesTable"
          />
          <ApiPagination
            pagination={pagination}
            disabled={loading}
            onPageChange={nextPage => void loadInvoices(nextPage, pagination.size)}
            onSizeChange={nextSize => void loadInvoices(1, nextSize)}
          />
        </>
      )}

      <NativeModalDialog
        open={detailOpen}
        title={selectedInvoice ? `Invoice ${selectedInvoice.invoiceNo}` : 'Invoice Details'}
        onClose={() => setDetailOpen(false)}
        closedBy="any"
        size="lg"
        dataCy="invoiceDetailDialog"
        footer={
          <Button variant="primary" type="button" onClick={() => setDetailOpen(false)} autoFocus>
            Close
          </Button>
        }
      >
        {detailLoading ? (
          <div className="d-flex align-items-center justify-content-center py-4 gap-2">
            <Spinner animation="border" size="sm" role="status" />
            <span>Loading invoice breakdown...</span>
          </div>
        ) : detailError ? (
          <Alert variant="danger" className="mb-0">
            {detailError}
          </Alert>
        ) : (
          selectedInvoice && (
            <div className="d-flex flex-column gap-3">
              <div className="d-flex flex-wrap justify-content-between gap-2 text-muted small border-bottom pb-2">
                <span>
                  Store: <strong className="text-dark">{selectedInvoice.storeName}</strong>
                </span>
                <span>
                  Paid At: <strong className="text-dark">{formatBusinessDateTime(selectedInvoice.paidAt)}</strong>
                </span>
              </div>

              <ResponsiveTable
                caption="Invoice line items"
                columns={itemColumns}
                rows={selectedInvoice.items}
                getRowKey={item => `${item.productName}-${item.unitPrice}-${item.quantity}`}
              />

              <div className="p-3 bg-light rounded border d-flex flex-column gap-1">
                <div className="d-flex justify-content-between">
                  <span>Gross Subtotal</span>
                  <span>{formatVnd(selectedInvoice.grossTotal)}</span>
                </div>
                {selectedInvoice.voucher && (
                  <div className="d-flex justify-content-between text-success">
                    <span>
                      Voucher (<span className="font-monospace">{selectedInvoice.voucher.code}</span> &middot;{' '}
                      {formatDiscountLabel(selectedInvoice.voucher.discountType, selectedInvoice.voucher.discountValue)})
                    </span>
                    <span>-{formatVnd(selectedInvoice.discountAmount)}</span>
                  </div>
                )}
                <div className="d-flex justify-content-between fs-5 fw-bold border-top pt-2 mt-1">
                  <span>Total Paid</span>
                  <span>{formatVnd(selectedInvoice.total)}</span>
                </div>
                <div className="d-flex justify-content-between text-success small fw-semibold pt-1">
                  <span>Points Earned</span>
                  <span>+{formatPoints(selectedInvoice.pointsEarned)} pts</span>
                </div>
              </div>
            </div>
          )
        )}
      </NativeModalDialog>
    </div>
  );
};

export default CustomerInvoices;
