import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Alert, Badge, Button, Card, Col, Form, Row, Spinner } from 'react-bootstrap';

import { faFilter, faSync } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ApiPagination from 'app/shared/components/api-pagination';
import ResponsiveTable, { ResponsiveColumn } from 'app/shared/components/responsive-table';
import { LedgerEntryType } from 'app/shared/model/enumerations/ledger-entry-type.model';
import { CustomerLedgerEntryResponseDTO, PaginationDTO } from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { formatBusinessDateFromInstant, formatBusinessDateTime, formatSignedPoints, isValidDateRange } from 'app/shared/util/format-utils';

import { getCustomerLedger } from './customer-api';

const getEntryTypeBadge = (entryType: LedgerEntryType): { bg: string; label: string } => {
  switch (entryType) {
    case LedgerEntryType.EARN:
      return { bg: 'success', label: 'EARN' };
    case LedgerEntryType.REDEEM:
      return { bg: 'primary', label: 'REDEEM' };
    case LedgerEntryType.EXPIRE:
      return { bg: 'secondary', label: 'EXPIRE' };
    default:
      return { bg: 'secondary', label: entryType };
  }
};

export const CustomerLedger = () => {
  const [entryType, setEntryType] = useState('');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [entries, setEntries] = useState<CustomerLedgerEntryResponseDTO[]>([]);
  const [pagination, setPagination] = useState<PaginationDTO>({ page: 1, size: 20, totalElements: 0, totalPages: 1 });
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const dateRangeValid = isValidDateRange(fromDate, toDate);

  const loadLedger = useCallback(
    async (page: number, size: number, typeVal = entryType, fromVal = fromDate, toVal = toDate) => {
      if (!isValidDateRange(fromVal, toVal)) {
        setErrorMessage('Start date must not be after end date.');
        return;
      }
      setLoading(true);
      setErrorMessage(null);
      try {
        const res = await getCustomerLedger({
          type: typeVal || undefined,
          from: fromVal || undefined,
          to: toVal || undefined,
          page,
          size,
        });
        setEntries(res.data);
        setPagination(res.pagination);
      } catch (err) {
        setErrorMessage(parseBackendError(err, 'Unable to load point ledger history.').message);
      } finally {
        setLoading(false);
      }
    },
    [entryType, fromDate, toDate],
  );

  useEffect(() => {
    void loadLedger(1, 20, '', '', '');
  }, []);

  const handleFilterSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    void loadLedger(1, pagination.size, entryType, fromDate, toDate);
  };

  const handleResetFilters = () => {
    setEntryType('');
    setFromDate('');
    setToDate('');
    void loadLedger(1, pagination.size, '', '', '');
  };

  const columns: ResponsiveColumn<CustomerLedgerEntryResponseDTO>[] = useMemo(
    () => [
      {
        key: 'createdAt',
        header: 'Timestamp',
        render: row => formatBusinessDateTime(row.createdAt),
      },
      {
        key: 'entryType',
        header: 'Type',
        render(row) {
          const badge = getEntryTypeBadge(row.entryType);
          return <Badge bg={badge.bg}>{badge.label}</Badge>;
        },
      },
      {
        key: 'pointsDelta',
        header: 'Points',
        align: 'end',
        render: row => (
          <span className={row.pointsDelta >= 0 ? 'fw-semibold text-success' : 'fw-semibold text-danger'}>
            {formatSignedPoints(row.pointsDelta)}
          </span>
        ),
      },
      {
        key: 'reference',
        header: 'Reference',
        render(row) {
          if (row.invoiceNo) {
            return <span className="font-monospace small">Invoice {row.invoiceNo}</span>;
          }
          if (row.voucherCode) {
            return <span className="font-monospace small">Voucher {row.voucherCode}</span>;
          }
          return <span className="text-muted">—</span>;
        },
      },
      {
        key: 'expiresAt',
        header: 'Lot Expiry',
        render: row => (row.expiresAt ? formatBusinessDateFromInstant(row.expiresAt) : '—'),
      },
    ],
    [],
  );

  return (
    <div className="d-flex flex-column gap-3" data-cy="customerLedgerPage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">Point Ledger History</h1>
          <p className="text-muted mb-0">Immutable journal of earned, redeemed, and expired points.</p>
        </div>
        <Button variant="outline-secondary" size="sm" onClick={() => void loadLedger(pagination.page, pagination.size)} disabled={loading}>
          <FontAwesomeIcon icon={faSync} aria-hidden="true" /> Refresh
        </Button>
      </div>

      <Card className="shadow-sm">
        <Card.Body>
          <Form onSubmit={handleFilterSubmit}>
            <Row className="g-3 align-items-end">
              <Col sm={6} md={3}>
                <Form.Group controlId="ledger-type">
                  <Form.Label className="small fw-semibold">Entry Type</Form.Label>
                  <Form.Select value={entryType} onChange={e => setEntryType(e.target.value)}>
                    <option value="">All types</option>
                    <option value={LedgerEntryType.EARN}>EARN</option>
                    <option value={LedgerEntryType.REDEEM}>REDEEM</option>
                    <option value={LedgerEntryType.EXPIRE}>EXPIRE</option>
                  </Form.Select>
                </Form.Group>
              </Col>
              <Col sm={6} md={3}>
                <Form.Group controlId="ledger-from">
                  <Form.Label className="small fw-semibold">From Date</Form.Label>
                  <Form.Control
                    type="date"
                    value={fromDate}
                    isInvalid={!dateRangeValid}
                    onChange={e => setFromDate((e.target as HTMLInputElement).value)}
                  />
                </Form.Group>
              </Col>
              <Col sm={6} md={3}>
                <Form.Group controlId="ledger-to">
                  <Form.Label className="small fw-semibold">To Date</Form.Label>
                  <Form.Control
                    type="date"
                    value={toDate}
                    isInvalid={!dateRangeValid}
                    onChange={e => setToDate((e.target as HTMLInputElement).value)}
                  />
                </Form.Group>
              </Col>
              <Col sm={6} md={3} className="d-flex gap-2">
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
          <span>Loading ledger entries...</span>
        </div>
      ) : (
        <>
          <ResponsiveTable
            caption="Customer point ledger transactions"
            columns={columns}
            rows={entries}
            getRowKey={row => row.id}
            emptyMessage="No point transactions match the selected filters."
            dataCy="ledgerTable"
          />
          <ApiPagination
            pagination={pagination}
            disabled={loading}
            onPageChange={nextPage => void loadLedger(nextPage, pagination.size)}
            onSizeChange={nextSize => void loadLedger(1, nextSize)}
          />
        </>
      )}
    </div>
  );
};

export default CustomerLedger;
