import React, { useCallback, useEffect, useId, useRef, useState } from 'react';
import { Alert, Badge, Button, Card, Col, Form, Row, Spinner } from 'react-bootstrap';

import {
  faChartBar,
  faChartLine,
  faCoins,
  faExclamationTriangle,
  faPlay,
  faReceipt,
  faStore,
  faSync,
} from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import ResponsiveTable, { ResponsiveColumn } from 'app/shared/components/responsive-table';
import {
  PointsReportResponseDTO,
  ReportGroupBy,
  ReportOptionsResponseDTO,
  ReportType,
  RevenueReportResponseDTO,
  TiersReportResponseDTO,
} from 'app/shared/model/loyalty-api.model';
import { parseBackendError } from 'app/shared/reducers/reducer.utils';
import { BUSINESS_TIME_ZONE, formatPoints, formatVnd, isValidDateRange } from 'app/shared/util/format-utils';

import { PointsGroupedBarChart, RevenueBarChart, TiersDistributionChart } from './report-charts';
import { getPointsReport, getReportOptions, getRevenueReport, getTiersReport } from './reports-api';
import './reports.scss';

interface TemporalNowLike {
  Now?: {
    plainDateISO?: (timeZone?: string) => {
      toString: () => string;
      subtract: (duration: { days: number }) => { toString: () => string };
    };
  };
}

const getDefaultDateRange = (): { from: string; to: string } => {
  const temporal = (globalThis as { Temporal?: TemporalNowLike }).Temporal;
  if (temporal?.Now?.plainDateISO) {
    try {
      const today = temporal.Now.plainDateISO(BUSINESS_TIME_ZONE);
      const start = today.subtract({ days: 29 });
      return { from: start.toString(), to: today.toString() };
    } catch {
      // Fallback to Intl business timezone formatting
    }
  }
  const formatter = new Intl.DateTimeFormat('en-CA', {
    timeZone: BUSINESS_TIME_ZONE,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  });
  const nowMs = Date.now();
  const startMs = nowMs - 29 * 86_400_000;
  return {
    from: formatter.format(new Date(startMs)),
    to: formatter.format(new Date(nowMs)),
  };
};

const REPORT_TYPE_LABELS: Record<ReportType, string> = {
  REVENUE: 'Revenue Report',
  POINTS: 'Points Report',
  TIERS: 'Membership Tiers Report',
};

const RevenueReportView = ({ report }: { report: RevenueReportResponseDTO }) => {
  const seriesColumns: ResponsiveColumn<{ period: string; revenue: number; invoiceCount: number }>[] = [
    { key: 'period', header: 'Period', render: row => <span className="fw-semibold tabular-nums">{row.period}</span> },
    {
      key: 'invoiceCount',
      header: 'Paid Invoices',
      align: 'end',
      render: row => <span className="tabular-nums">{formatPoints(row.invoiceCount)}</span>,
    },
    {
      key: 'revenue',
      header: 'Revenue',
      align: 'end',
      render: row => <span className="tabular-nums fw-semibold">{formatVnd(row.revenue)}</span>,
    },
  ];

  const totalStoreRevenue = report.summary.totalRevenue > 0 ? report.summary.totalRevenue : 1;
  const peakPeriod =
    report.series.length > 0 ? report.series.reduce((best, item) => (item.revenue > best.revenue ? item : best), report.series[0]) : null;

  const storeColumns: ResponsiveColumn<{ storeId: number; storeName: string; revenue: number; invoiceCount: number }>[] = [
    { key: 'storeName', header: 'Store', render: row => <span className="fw-semibold">{row.storeName}</span> },
    {
      key: 'invoiceCount',
      header: 'Paid Invoices',
      align: 'end',
      render: row => <span className="tabular-nums">{formatPoints(row.invoiceCount)}</span>,
    },
    {
      key: 'share',
      header: 'Share',
      align: 'end',
      render(row) {
        const pct = Math.min(100, Math.round((row.revenue / totalStoreRevenue) * 100));
        return (
          <div className="report-store-share">
            <span className="report-store-share__track" aria-hidden="true">
              <span className="report-store-share__fill" style={{ width: `${pct}%` }} />
            </span>
            <span className="tabular-nums small fw-semibold">{pct}%</span>
          </div>
        );
      },
    },
    {
      key: 'revenue',
      header: 'Revenue',
      align: 'end',
      render: row => <span className="tabular-nums fw-semibold">{formatVnd(row.revenue)}</span>,
    },
  ];

  return (
    <div className="d-flex flex-column gap-3" data-cy="revenueReportSection">
      {report.excludedStores.length > 0 && (
        <Alert variant="warning" className="d-flex align-items-center gap-2 mb-0" data-cy="excludedStoresNotice">
          <FontAwesomeIcon icon={faExclamationTriangle} aria-hidden="true" />
          <span>
            Some selected store IDs were inactive or not found and were excluded: <strong>{report.excludedStores.join(', ')}</strong>
          </span>
        </Alert>
      )}

      <Row className="g-3">
        <Col md={4}>
          <Card className="h-100 report-kpi-card report-kpi-card--indigo">
            <Card.Body>
              <div className="report-kpi-card__top">
                <span className="report-kpi-card__label">Total Revenue</span>
                <span className="report-kpi-card__icon" aria-hidden="true">
                  <FontAwesomeIcon icon={faCoins} />
                </span>
              </div>
              <div className="report-kpi-card__value" data-cy="kpiTotalRevenue">
                {formatVnd(report.summary.totalRevenue)}
              </div>
              <div className="report-kpi-card__sub">
                {peakPeriod ? `Peak: ${peakPeriod.period} (${formatVnd(peakPeriod.revenue)})` : 'No period activity'}
              </div>
            </Card.Body>
          </Card>
        </Col>
        <Col md={4}>
          <Card className="h-100 report-kpi-card report-kpi-card--emerald">
            <Card.Body>
              <div className="report-kpi-card__top">
                <span className="report-kpi-card__label">Paid Invoices</span>
                <span className="report-kpi-card__icon" aria-hidden="true">
                  <FontAwesomeIcon icon={faReceipt} />
                </span>
              </div>
              <div className="report-kpi-card__value" data-cy="kpiTotalInvoices">
                {formatPoints(report.summary.totalInvoices)}
              </div>
              <div className="report-kpi-card__sub">
                {report.series.length > 0 ? `Across ${report.series.length} period bucket(s)` : 'No paid transactions'}
              </div>
            </Card.Body>
          </Card>
        </Col>
        <Col md={4}>
          <Card className="h-100 report-kpi-card report-kpi-card--amber">
            <Card.Body>
              <div className="report-kpi-card__top">
                <span className="report-kpi-card__label">Average Order Value</span>
                <span className="report-kpi-card__icon" aria-hidden="true">
                  <FontAwesomeIcon icon={faChartLine} />
                </span>
              </div>
              <div className="report-kpi-card__value" data-cy="kpiAverageOrderValue">
                {formatVnd(report.summary.averageOrderValue)}
              </div>
              <div className="report-kpi-card__sub">
                {report.byStore && report.byStore.length > 1
                  ? `Across ${report.byStore.length} active stores`
                  : 'Mean paid invoice net total'}
              </div>
            </Card.Body>
          </Card>
        </Col>
      </Row>

      {report.empty ? (
        <Alert variant="info" className="mb-0" data-cy="reportEmptyState">
          No paid invoices matched the selected date range and store filter.
        </Alert>
      ) : (
        <>
          <Card className="shadow-sm">
            <Card.Body>
              <RevenueBarChart series={report.series} />
            </Card.Body>
          </Card>

          {report.byStore && report.byStore.length > 0 && (
            <Card className="shadow-sm">
              <Card.Body>
                <h2 className="h5 mb-3">Breakdown by Store</h2>
                <ResponsiveTable
                  caption="Revenue Breakdown by Store"
                  columns={storeColumns}
                  rows={report.byStore}
                  getRowKey={row => row.storeId}
                  dataCy="revenueByStoreTable"
                />
              </Card.Body>
            </Card>
          )}

          <Card className="shadow-sm">
            <Card.Body>
              <h2 className="h5 mb-3">Period Data Table</h2>
              <ResponsiveTable
                caption="Revenue Period Breakdown"
                columns={seriesColumns}
                rows={report.series}
                getRowKey={row => row.period}
                dataCy="revenueSeriesTable"
              />
            </Card.Body>
          </Card>
        </>
      )}
    </div>
  );
};

const PointsReportView = ({ report }: { report: PointsReportResponseDTO }) => {
  const seriesColumns: ResponsiveColumn<{ period: string; earned: number; redeemed: number }>[] = [
    { key: 'period', header: 'Period', render: row => <span className="fw-semibold tabular-nums">{row.period}</span> },
    {
      key: 'earned',
      header: 'Earned Points',
      align: 'end',
      render: row => <span className="tabular-nums text-success fw-semibold">+{formatPoints(row.earned)}</span>,
    },
    {
      key: 'redeemed',
      header: 'Redeemed Points',
      align: 'end',
      render: row => <span className="tabular-nums text-primary fw-semibold">-{formatPoints(row.redeemed)}</span>,
    },
  ];

  const redemptionPct = `${Math.round(report.summary.redemptionRate * 100)}%`;

  return (
    <div className="d-flex flex-column gap-3" data-cy="pointsReportSection">
      <Row className="g-3">
        <Col md={4}>
          <Card className="h-100 shadow-sm">
            <Card.Body>
              <div className="text-muted small text-uppercase fw-semibold">Total Points Earned</div>
              <div className="h3 mb-0 mt-1 tabular-nums text-success" data-cy="kpiTotalEarned">
                {formatPoints(report.summary.totalEarned)}
              </div>
            </Card.Body>
          </Card>
        </Col>
        <Col md={4}>
          <Card className="h-100 shadow-sm">
            <Card.Body>
              <div className="text-muted small text-uppercase fw-semibold">Total Points Redeemed</div>
              <div className="h3 mb-0 mt-1 tabular-nums text-primary" data-cy="kpiTotalRedeemed">
                {formatPoints(report.summary.totalRedeemed)}
              </div>
            </Card.Body>
          </Card>
        </Col>
        <Col md={4}>
          <Card className="h-100 shadow-sm">
            <Card.Body>
              <div className="text-muted small text-uppercase fw-semibold">Redemption Rate</div>
              <div className="h3 mb-0 mt-1 tabular-nums" data-cy="kpiRedemptionRate">
                {redemptionPct}
              </div>
            </Card.Body>
          </Card>
        </Col>
      </Row>

      {report.empty ? (
        <Alert variant="info" className="mb-0" data-cy="reportEmptyState">
          No points ledger activity occurred during the selected date range.
        </Alert>
      ) : (
        <>
          <Card className="shadow-sm">
            <Card.Body>
              <h2 className="h5 mb-3">Earned vs. Redeemed Points</h2>
              <PointsGroupedBarChart series={report.series} />
            </Card.Body>
          </Card>

          <Card className="shadow-sm">
            <Card.Body>
              <h2 className="h5 mb-3">Period Data Table</h2>
              <ResponsiveTable
                caption="Points Activity by Period"
                columns={seriesColumns}
                rows={report.series}
                getRowKey={row => row.period}
                dataCy="pointsSeriesTable"
              />
            </Card.Body>
          </Card>
        </>
      )}
    </div>
  );
};

const TiersReportView = ({ report }: { report: TiersReportResponseDTO }) => {
  const columns: ResponsiveColumn<{ tier: string; count: number; percentage: number }>[] = [
    { key: 'tier', header: 'Membership Tier', render: row => <span className="fw-semibold">{row.tier}</span> },
    { key: 'count', header: 'Members', align: 'end', render: row => <span className="tabular-nums">{formatPoints(row.count)}</span> },
    { key: 'percentage', header: 'Share', align: 'end', render: row => <span className="tabular-nums">{row.percentage}%</span> },
  ];

  const upgradePct = `${Math.round(report.summary.upgradeRate * 100)}%`;

  return (
    <div className="d-flex flex-column gap-3" data-cy="tiersReportSection">
      <Row className="g-3">
        <Col md={6}>
          <Card className="h-100 shadow-sm">
            <Card.Body>
              <div className="text-muted small text-uppercase fw-semibold">Total Loyalty Members</div>
              <div className="h3 mb-0 mt-1 tabular-nums text-primary" data-cy="kpiTotalMembers">
                {formatPoints(report.summary.totalMembers)}
              </div>
            </Card.Body>
          </Card>
        </Col>
        <Col md={6}>
          <Card className="h-100 shadow-sm">
            <Card.Body>
              <div className="text-muted small text-uppercase fw-semibold">Upgrade Rate (Period)</div>
              <div className="h3 mb-0 mt-1 tabular-nums text-success" data-cy="kpiUpgradeRate">
                {upgradePct}
              </div>
            </Card.Body>
          </Card>
        </Col>
      </Row>

      {report.empty ? (
        <Alert variant="info" className="mb-0" data-cy="reportEmptyState">
          No loyalty members found for tier distribution reporting.
        </Alert>
      ) : (
        <>
          <Card className="shadow-sm">
            <Card.Body>
              <h2 className="h5 mb-3">Tier Distribution</h2>
              <TiersDistributionChart distribution={report.distribution} />
            </Card.Body>
          </Card>

          <Card className="shadow-sm">
            <Card.Body>
              <h2 className="h5 mb-3">Tier Breakdown Table</h2>
              <ResponsiveTable
                caption="Membership Tier Distribution"
                columns={columns}
                rows={report.distribution}
                getRowKey={row => row.tier}
                dataCy="tiersDistributionTable"
              />
            </Card.Body>
          </Card>
        </>
      )}
    </div>
  );
};

export const ReportsPage = () => {
  const baseId = useId();
  const initialRange = getDefaultDateRange();
  const tabButtonsRef = useRef<Record<string, HTMLButtonElement | null>>({});

  const [options, setOptions] = useState<ReportOptionsResponseDTO | null>(null);
  const [loadingOptions, setLoadingOptions] = useState(true);
  const [noStoreAssigned, setNoStoreAssigned] = useState(false);
  const [optionsError, setOptionsError] = useState<string | null>(null);

  const [activeType, setActiveType] = useState<ReportType>('REVENUE');
  const [fromDate, setFromDate] = useState(initialRange.from);
  const [toDate, setToDate] = useState(initialRange.to);
  const [groupBy, setGroupBy] = useState<ReportGroupBy>('DAY');
  const [selectedStoreIds, setSelectedStoreIds] = useState<number[]>([]);
  const [dateRangeError, setDateRangeError] = useState<string | null>(null);

  const [loadingReport, setLoadingReport] = useState(false);
  const [reportError, setReportError] = useState<string | null>(null);
  const [revenueReport, setRevenueReport] = useState<RevenueReportResponseDTO | null>(null);
  const [pointsReport, setPointsReport] = useState<PointsReportResponseDTO | null>(null);
  const [tiersReport, setTiersReport] = useState<TiersReportResponseDTO | null>(null);

  const fetchReport = useCallback(async (type: ReportType, from: string, to: string, grouping: ReportGroupBy, storeIds: number[]) => {
    if (!from || !to || !isValidDateRange(from, to)) {
      setDateRangeError('Start date must be on or before end date.');
      return;
    }
    setDateRangeError(null);
    setLoadingReport(true);
    setReportError(null);
    try {
      if (type === 'REVENUE') {
        const res = await getRevenueReport({ from, to, groupBy: grouping, storeIds });
        setRevenueReport(res);
      } else if (type === 'POINTS') {
        const res = await getPointsReport({ from, to, groupBy: grouping });
        setPointsReport(res);
      } else {
        const res = await getTiersReport({ from, to });
        setTiersReport(res);
      }
    } catch (err) {
      setReportError(parseBackendError(err, 'Unable to load report data.').message);
    } finally {
      setLoadingReport(false);
    }
  }, []);

  const loadOptionsAndInitialReport = useCallback(async () => {
    setLoadingOptions(true);
    setNoStoreAssigned(false);
    setOptionsError(null);
    try {
      const opts = await getReportOptions();
      setOptions(opts);
      const firstType = opts.reportTypes[0] ?? 'REVENUE';
      setActiveType(firstType);
      setSelectedStoreIds([]);
      await fetchReport(firstType, initialRange.from, initialRange.to, 'DAY', []);
    } catch (err) {
      const parsed = parseBackendError(err, 'Unable to load report options.');
      if (parsed.status === 400 && parsed.code === 'NO_STORE_ASSIGNED') {
        setNoStoreAssigned(true);
      } else {
        setOptionsError(parsed.message);
      }
    } finally {
      setLoadingOptions(false);
    }
  }, [fetchReport, initialRange.from, initialRange.to]);

  useEffect(() => {
    void loadOptionsAndInitialReport();
  }, [loadOptionsAndInitialReport]);

  const handleSelectReportType = (nextType: ReportType) => {
    setActiveType(nextType);
    void fetchReport(nextType, fromDate, toDate, groupBy, selectedStoreIds);
  };

  const handleTabKeyDown = (e: React.KeyboardEvent<HTMLButtonElement>) => {
    const types = options?.reportTypes ?? [];
    if (types.length <= 1) {
      return;
    }
    const currentIndex = types.indexOf(activeType);
    let nextIndex = -1;
    if (e.key === 'ArrowRight') {
      nextIndex = (currentIndex + 1) % types.length;
    } else if (e.key === 'ArrowLeft') {
      nextIndex = (currentIndex - 1 + types.length) % types.length;
    } else if (e.key === 'Home') {
      nextIndex = 0;
    } else if (e.key === 'End') {
      nextIndex = types.length - 1;
    }
    if (nextIndex >= 0) {
      e.preventDefault();
      const targetType = types[nextIndex];
      handleSelectReportType(targetType);
      tabButtonsRef.current[targetType]?.focus();
    }
  };

  const handleStoreToggle = (storeId: number) => {
    setSelectedStoreIds(prev => (prev.includes(storeId) ? prev.filter(id => id !== storeId) : [...prev, storeId]));
  };

  const handleFilterSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    void fetchReport(activeType, fromDate, toDate, groupBy, selectedStoreIds);
  };

  if (loadingOptions) {
    return (
      <div className="d-flex align-items-center justify-content-center py-5 gap-2" data-cy="reportsLoading">
        <Spinner animation="border" size="sm" role="status" />
        <span>Loading report options...</span>
      </div>
    );
  }

  if (noStoreAssigned) {
    return (
      <div className="d-flex flex-column gap-3" data-cy="reportsPage">
        <h1 className="h3 mb-0">Business Analytics &amp; Reports</h1>
        <Alert variant="warning" className="d-flex align-items-start gap-2 mb-0" role="alert" data-cy="noStoreAssignedBanner">
          <FontAwesomeIcon icon={faExclamationTriangle} className="mt-1 flex-shrink-0" aria-hidden="true" />
          <div>
            <strong>No Store Assigned:</strong> Your Store Manager account is not currently assigned to an active store. Please{' '}
            <strong>Contact Admin</strong> to assign your branch before viewing store revenue reports.
          </div>
        </Alert>
      </div>
    );
  }

  if (optionsError) {
    return (
      <div className="d-flex flex-column gap-3" data-cy="reportsPage">
        <h1 className="h3 mb-0">Business Analytics &amp; Reports</h1>
        <Alert variant="danger" className="d-flex justify-content-between align-items-center">
          <span>{optionsError}</span>
          <Button variant="outline-danger" size="sm" onClick={() => void loadOptionsAndInitialReport()}>
            Retry
          </Button>
        </Alert>
      </div>
    );
  }

  const availableTypes = options?.reportTypes ?? ['REVENUE'];
  const storeOptions = options?.storeFilter ?? [];

  return (
    <div className="d-flex flex-column gap-3" data-cy="reportsPage">
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2">
        <div>
          <h1 className="h3 mb-1">Business Analytics &amp; Reports</h1>
          <p className="text-muted mb-0">Inspect store revenue, loyalty point flows, and membership tier distributions.</p>
        </div>
        <Button
          variant="outline-secondary"
          size="sm"
          onClick={() => void fetchReport(activeType, fromDate, toDate, groupBy, selectedStoreIds)}
          disabled={loadingReport}
        >
          <FontAwesomeIcon icon={faSync} className="me-1" aria-hidden="true" />
          Refresh
        </Button>
      </div>

      <div role="tablist" aria-label="Report types" className="loyalty-tablist">
        {availableTypes.map(type => {
          const tabId = `${baseId}-tab-${type}`;
          const isSelected = activeType === type;
          return (
            <button
              key={type}
              ref={el => {
                tabButtonsRef.current[type] = el;
              }}
              type="button"
              role="tab"
              id={tabId}
              aria-selected={isSelected}
              tabIndex={isSelected ? 0 : -1}
              className="loyalty-tab"
              onClick={() => handleSelectReportType(type)}
              onKeyDown={handleTabKeyDown}
              data-cy={`reportTab-${type}`}
            >
              <FontAwesomeIcon icon={faChartBar} className="me-2" aria-hidden="true" />
              {REPORT_TYPE_LABELS[type]}
            </button>
          );
        })}
      </div>

      <div role="tabpanel" aria-labelledby={`${baseId}-tab-${activeType}`}>
        <Card className="shadow-sm mb-3">
          <Card.Body>
            <search>
              <Form onSubmit={handleFilterSubmit} noValidate className="d-flex flex-column gap-3">
                <Row className="g-2 align-items-end">
                  <Col sm={6} md={3}>
                    <Form.Label htmlFor={`${baseId}-from`}>From Date</Form.Label>
                    <Form.Control
                      id={`${baseId}-from`}
                      name="from"
                      type="date"
                      size="sm"
                      required
                      value={fromDate}
                      aria-invalid={Boolean(dateRangeError)}
                      onChange={e => {
                        setFromDate(e.target.value);
                        if (dateRangeError && isValidDateRange(e.target.value, toDate)) {
                          setDateRangeError(null);
                        }
                      }}
                      data-cy="reportFromInput"
                    />
                  </Col>
                  <Col sm={6} md={3}>
                    <Form.Label htmlFor={`${baseId}-to`}>To Date</Form.Label>
                    <Form.Control
                      id={`${baseId}-to`}
                      name="to"
                      type="date"
                      size="sm"
                      required
                      value={toDate}
                      aria-invalid={Boolean(dateRangeError)}
                      onChange={e => {
                        setToDate(e.target.value);
                        if (dateRangeError && isValidDateRange(fromDate, e.target.value)) {
                          setDateRangeError(null);
                        }
                      }}
                      data-cy="reportToInput"
                    />
                  </Col>
                  {activeType !== 'TIERS' && (
                    <Col sm={6} md={3}>
                      <Form.Label htmlFor={`${baseId}-groupby`}>Group By</Form.Label>
                      <Form.Select
                        id={`${baseId}-groupby`}
                        name="groupBy"
                        size="sm"
                        value={groupBy}
                        onChange={e => setGroupBy(e.target.value as ReportGroupBy)}
                        data-cy="reportGroupBySelect"
                      >
                        <option value="DAY">Day</option>
                        <option value="MONTH">Month</option>
                        <option value="QUARTER">Quarter</option>
                      </Form.Select>
                    </Col>
                  )}
                  <Col sm={6} md={3}>
                    <Button variant="primary" size="sm" type="submit" disabled={loadingReport} className="w-100" data-cy="runReportBtn">
                      <FontAwesomeIcon icon={faPlay} className="me-1" aria-hidden="true" />
                      {loadingReport ? 'Loading...' : 'Run Report'}
                    </Button>
                  </Col>
                </Row>

                {dateRangeError && (
                  <div className="text-danger small" role="alert" data-cy="reportDateRangeError">
                    {dateRangeError}
                  </div>
                )}

                {activeType === 'REVENUE' && storeOptions.length === 1 && (
                  <div className="d-flex align-items-center gap-2 small">
                    <span className="text-muted">Store Scope:</span>
                    <Badge bg="primary" data-cy="scopedStoreBadge">
                      <FontAwesomeIcon icon={faStore} className="me-1" aria-hidden="true" />
                      {storeOptions[0].name}
                    </Badge>
                  </div>
                )}

                {activeType === 'REVENUE' && storeOptions.length > 1 && (
                  <fieldset className="border rounded p-2">
                    <legend className="float-none w-auto px-2 fs-6 mb-1 text-muted">
                      Store Scope (leave unchecked for all active stores)
                    </legend>
                    <div className="d-flex flex-wrap gap-3 align-items-center">
                      {storeOptions.map(store => (
                        <Form.Check
                          key={store.id}
                          type="checkbox"
                          id={`${baseId}-store-${store.id}`}
                          name="storeIds"
                          label={store.name}
                          checked={selectedStoreIds.includes(store.id)}
                          onChange={() => handleStoreToggle(store.id)}
                          data-cy={`reportStoreCheckbox-${store.id}`}
                        />
                      ))}
                      {selectedStoreIds.length > 0 && (
                        <Button variant="link" size="sm" type="button" className="p-0" onClick={() => setSelectedStoreIds([])}>
                          Clear selection
                        </Button>
                      )}
                    </div>
                  </fieldset>
                )}
              </Form>
            </search>
          </Card.Body>
        </Card>

        {reportError && (
          <Alert variant="danger" role="alert" data-cy="reportErrorAlert">
            {reportError}
          </Alert>
        )}

        {loadingReport ? (
          <div className="d-flex align-items-center justify-content-center py-5 gap-2">
            <Spinner animation="border" size="sm" role="status" />
            <span>Generating {REPORT_TYPE_LABELS[activeType].toLowerCase()}...</span>
          </div>
        ) : (
          <>
            {activeType === 'REVENUE' && revenueReport && <RevenueReportView report={revenueReport} />}
            {activeType === 'POINTS' && pointsReport && <PointsReportView report={pointsReport} />}
            {activeType === 'TIERS' && tiersReport && <TiersReportView report={tiersReport} />}
          </>
        )}
      </div>
    </div>
  );
};

export default ReportsPage;
