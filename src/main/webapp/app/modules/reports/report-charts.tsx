import React, { useId, useState } from 'react';

import { formatPoints, formatVnd } from 'app/shared/util/format-utils';

const MONTH_ABBR = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];

const formatCompactNumber = (value: number): string => {
  if (value >= 1_000_000_000) {
    return `${(value / 1_000_000_000).toFixed(1).replace(/\.0$/, '')}B`;
  }
  if (value >= 1_000_000) {
    return `${(value / 1_000_000).toFixed(1).replace(/\.0$/, '')}M`;
  }
  if (value >= 1_000) {
    return `${(value / 1_000).toFixed(1).replace(/\.0$/, '')}K`;
  }
  return String(Math.round(value));
};

const formatPeriodLabel = (period: string): string => {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(period.trim());
  if (!match) {
    return period;
  }
  const monthIdx = Number.parseInt(match[2], 10) - 1;
  const day = Number.parseInt(match[3], 10);
  const monthName = MONTH_ABBR[monthIdx];
  return monthName ? `${day} ${monthName}` : period;
};

const getNiceCeiling = (maxValue: number): number => {
  if (maxValue <= 0) {
    return 4;
  }
  const rawStep = maxValue / 4;
  const magnitude = 10 ** Math.floor(Math.log10(rawStep));
  const residual = rawStep / magnitude;
  const niceMultipliers = [1, 1.25, 1.5, 2, 2.5, 3, 4, 5, 7.5, 10];
  const multiplier = niceMultipliers.find(m => m >= residual) ?? 10;
  return multiplier * magnitude * 4;
};

const buildTopRoundedBarPath = (x: number, y: number, w: number, h: number, radius: number): string => {
  const r = Math.min(radius, w / 2, h);
  if (h <= 0 || w <= 0) {
    return '';
  }
  const bottom = y + h;
  return [
    `M ${x},${bottom}`,
    `L ${x},${y + r}`,
    `Q ${x},${y} ${x + r},${y}`,
    `L ${x + w - r},${y}`,
    `Q ${x + w},${y} ${x + w},${y + r}`,
    `L ${x + w},${bottom}`,
    'Z',
  ].join(' ');
};

const shouldShowLabel = (index: number, total: number): boolean => {
  if (total <= 12) {
    return true;
  }
  const step = Math.ceil(total / 8);
  return index % step === 0 || index === total - 1;
};

export interface RevenueBarChartProps {
  series: { period: string; revenue: number; invoiceCount: number }[];
}

export const RevenueBarChart = ({ series }: RevenueBarChartProps) => {
  const gradId = useId();
  const [activeIndex, setActiveIndex] = useState<number | null>(null);

  if (series.length === 0) {
    return null;
  }

  const width = 920;
  const height = 310;
  const pad = { top: 28, right: 24, bottom: 44, left: 64 };
  const plotW = width - pad.left - pad.right;
  const plotH = height - pad.top - pad.bottom;

  const rawMax = Math.max(...series.map(item => item.revenue), 1);
  const niceMax = getNiceCeiling(rawMax);
  const avgRevenue = series.reduce((sum, item) => sum + item.revenue, 0) / series.length;
  const peakIndex = series.reduce((bestIdx, item, idx, arr) => (item.revenue > arr[bestIdx].revenue ? idx : bestIdx), 0);

  const slotW = plotW / series.length;
  const barW = Math.min(56, Math.max(12, slotW * 0.56));
  const yTicks = [0, 0.25, 0.5, 0.75, 1];

  const focusedIndex = activeIndex !== null && activeIndex < series.length ? activeIndex : peakIndex;
  const focusedItem = series[focusedIndex];
  const isUserFocused = activeIndex !== null && activeIndex < series.length;

  const avgY = pad.top + plotH - (avgRevenue / niceMax) * plotH;
  const showBarValues = series.length <= 12;

  return (
    <figure className="mb-0" data-cy="revenueChartFigure">
      <div className="report-chart-card__header">
        <div>
          <h2 className="h5 mb-1">Revenue Over Time</h2>
          <p className="text-muted small mb-0">Paid invoice revenue (VND) across {series.length} period(s).</p>
        </div>
        <div className="report-chart-readout" aria-live="polite" data-cy="revenueChartReadout">
          <span className="report-chart-readout__badge">{isUserFocused ? 'Selected' : 'Peak'}</span>
          <span className="fw-semibold">{focusedItem.period}</span>
          <span className="text-muted">&middot;</span>
          <strong className="text-primary">{formatVnd(focusedItem.revenue)}</strong>
          <span className="text-muted">({formatPoints(focusedItem.invoiceCount)} inv)</span>
        </div>
      </div>

      <div className="report-chart-scroll">
        <svg
          viewBox={`0 0 ${width} ${height}`}
          className="report-chart-svg"
          role="img"
          aria-label={`Revenue trend across ${series.length} period(s). Peak ${series[peakIndex].period}: ${formatVnd(series[peakIndex].revenue)}.`}
          data-cy="revenueChartSvg"
        >
          <title>Revenue and invoice trend across selected periods</title>
          <defs>
            <linearGradient id={`${gradId}-bar`} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor="#818cf8" />
              <stop offset="100%" stopColor="#4f46e5" />
            </linearGradient>
            <linearGradient id={`${gradId}-peak`} x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor="#0ea5e9" />
              <stop offset="100%" stopColor="#4338ca" />
            </linearGradient>
          </defs>

          {yTicks.map(ratio => {
            const y = pad.top + plotH * (1 - ratio);
            return (
              <g key={ratio}>
                <line
                  x1={pad.left}
                  y1={y}
                  x2={width - pad.right}
                  y2={y}
                  stroke={ratio === 0 ? '#cbd5e1' : '#e2e8f0'}
                  strokeDasharray={ratio > 0 ? '4 4' : undefined}
                />
                <text x={pad.left - 10} y={y + 4} textAnchor="end" fontSize="12" fill="#64748b">
                  {formatCompactNumber(niceMax * ratio)}
                </text>
              </g>
            );
          })}

          {series.map((item, idx) => {
            const barH = Math.max((item.revenue / niceMax) * plotH, item.revenue > 0 ? 4 : 1);
            const x = pad.left + idx * slotW + (slotW - barW) / 2;
            const y = pad.top + plotH - barH;
            const cx = pad.left + idx * slotW + slotW / 2;
            const isPeak = idx === peakIndex;
            const isActive = idx === activeIndex;
            const dimmed = activeIndex !== null && !isActive;

            return (
              <g
                key={item.period}
                className="report-chart-bar"
                tabIndex={0}
                opacity={dimmed ? 0.52 : 1}
                onMouseEnter={() => setActiveIndex(idx)}
                onMouseLeave={() => setActiveIndex(null)}
                onFocus={() => setActiveIndex(idx)}
                onBlur={() => setActiveIndex(null)}
                aria-label={`${item.period}: ${formatVnd(item.revenue)}, ${item.invoiceCount} paid invoices`}
              >
                <rect x={pad.left + idx * slotW} y={pad.top} width={slotW} height={plotH} fill="transparent" />
                <path
                  d={buildTopRoundedBarPath(x, y, barW, barH, 6)}
                  fill={isPeak || isActive ? `url(#${gradId}-peak)` : `url(#${gradId}-bar)`}
                >
                  <title>{`${item.period}: ${formatVnd(item.revenue)} (${item.invoiceCount} invoices)`}</title>
                </path>
                {(showBarValues || isActive || isPeak) && (
                  <text
                    x={cx}
                    y={Math.max(14, y - 7)}
                    textAnchor="middle"
                    fontSize={isPeak || isActive ? '12' : '11'}
                    fontWeight={isPeak || isActive ? '700' : '600'}
                    fill={isPeak || isActive ? '#312e81' : '#475569'}
                  >
                    {formatCompactNumber(item.revenue)}
                  </text>
                )}
                {shouldShowLabel(idx, series.length) && (
                  <text
                    x={cx}
                    y={height - 14}
                    textAnchor="middle"
                    fontSize="12"
                    fontWeight={isPeak || isActive ? '700' : '500'}
                    fill={isPeak || isActive ? '#0f172a' : '#475569'}
                  >
                    {formatPeriodLabel(item.period)}
                  </text>
                )}
              </g>
            );
          })}

          {series.length > 1 && (
            <g aria-hidden="true">
              <line x1={pad.left} y1={avgY} x2={width - pad.right} y2={avgY} stroke="#0284c7" strokeWidth={1.5} strokeDasharray="6 4" />
              <rect x={width - pad.right - 58} y={avgY - 10} width={58} height={20} rx={10} fill="#e0f2fe" stroke="#7dd3fc" />
              <text x={width - pad.right - 29} y={avgY + 4} textAnchor="middle" fontSize="11" fontWeight="700" fill="#0369a1">
                {`Avg ${formatCompactNumber(avgRevenue)}`}
              </text>
            </g>
          )}
        </svg>
      </div>

      <figcaption className="d-flex flex-wrap justify-content-between align-items-center gap-2 text-muted small mt-2 pt-2 border-top">
        <span>Hover or focus a bar to inspect period totals.</span>
        {series.length > 1 && (
          <span>
            Period average: <strong className="text-dark tabular-nums">{formatVnd(avgRevenue)}</strong>
          </span>
        )}
      </figcaption>
    </figure>
  );
};

export interface PointsGroupedBarChartProps {
  series: { period: string; earned: number; redeemed: number }[];
}

export const PointsGroupedBarChart = ({ series }: PointsGroupedBarChartProps) => {
  if (series.length === 0) {
    return null;
  }

  const width = 920;
  const height = 300;
  const pad = { top: 20, right: 20, bottom: 48, left: 64 };
  const plotW = width - pad.left - pad.right;
  const plotH = height - pad.top - pad.bottom;

  const maxPts = getNiceCeiling(Math.max(...series.flatMap(item => [item.earned, item.redeemed]), 1));
  const slotW = plotW / series.length;
  const pairW = Math.min(54, Math.max(12, slotW * 0.68));
  const barW = Math.max(5, (pairW - 4) / 2);
  const yTicks = [0, 0.25, 0.5, 0.75, 1];

  return (
    <figure className="mb-0" data-cy="pointsChartFigure">
      <div className="d-flex justify-content-end gap-3 small mb-1" aria-hidden="true">
        <span className="d-inline-flex align-items-center gap-1">
          <span className="rounded-1 d-inline-block" style={{ width: '12px', height: '12px', backgroundColor: '#16a34a' }} />
          Earned
        </span>
        <span className="d-inline-flex align-items-center gap-1">
          <span className="rounded-1 d-inline-block" style={{ width: '12px', height: '12px', backgroundColor: '#ea580c' }} />
          Redeemed
        </span>
      </div>
      <div className="report-chart-scroll">
        <svg
          viewBox={`0 0 ${width} ${height}`}
          className="report-chart-svg"
          role="img"
          aria-label={`Points earned versus redeemed across ${series.length} period(s)`}
          data-cy="pointsChartSvg"
        >
          <title>Points earned versus redeemed by period</title>
          {yTicks.map(ratio => {
            const y = pad.top + plotH * (1 - ratio);
            return (
              <g key={ratio}>
                <line x1={pad.left} y1={y} x2={width - pad.right} y2={y} stroke="#e2e8f0" strokeDasharray={ratio > 0 ? '4 4' : undefined} />
                <text x={pad.left - 8} y={y + 4} textAnchor="end" fontSize="11" fill="#64748b">
                  {formatCompactNumber(maxPts * ratio)}
                </text>
              </g>
            );
          })}

          {series.map((item, idx) => {
            const slotLeft = pad.left + idx * slotW + (slotW - pairW) / 2;
            const earnedH = (item.earned / maxPts) * plotH;
            const redeemedH = (item.redeemed / maxPts) * plotH;
            const cx = pad.left + idx * slotW + slotW / 2;
            return (
              <g key={item.period}>
                <rect x={slotLeft} y={pad.top + plotH - earnedH} width={barW} height={Math.max(earnedH, 1)} rx={3} fill="#16a34a">
                  <title>{`${item.period} Earned: ${formatPoints(item.earned)} pts`}</title>
                </rect>
                <rect
                  x={slotLeft + barW + 4}
                  y={pad.top + plotH - redeemedH}
                  width={barW}
                  height={Math.max(redeemedH, 1)}
                  rx={3}
                  fill="#ea580c"
                >
                  <title>{`${item.period} Redeemed: ${formatPoints(item.redeemed)} pts`}</title>
                </rect>
                {shouldShowLabel(idx, series.length) && (
                  <text x={cx} y={height - 16} textAnchor="middle" fontSize="11" fill="#475569">
                    {formatPeriodLabel(item.period)}
                  </text>
                )}
              </g>
            );
          })}
        </svg>
      </div>
      <figcaption className="text-muted small text-center mt-2">
        Comparison of earned points (green) vs. redeemed points (orange) across {series.length} period(s).
      </figcaption>
    </figure>
  );
};

export interface TiersDistributionChartProps {
  distribution: { tier: string; count: number; percentage: number }[];
}

const TIER_COLORS = ['#64748b', '#eab308', '#0284c7', '#4f46e5', '#0d9488'];

export const TiersDistributionChart = ({ distribution }: TiersDistributionChartProps) => {
  if (distribution.length === 0) {
    return null;
  }

  const rowHeight = 44;
  const padTop = 12;
  const padLeft = 110;
  const padRight = 130;
  const width = 760;
  const barAreaW = width - padLeft - padRight;
  const height = padTop + distribution.length * rowHeight + 12;
  const maxCount = Math.max(...distribution.map(item => item.count), 1);

  return (
    <figure className="mb-0" data-cy="tiersChartFigure">
      <svg
        viewBox={`0 0 ${width} ${height}`}
        className="w-100"
        style={{ maxHeight: `${Math.max(160, height)}px` }}
        role="img"
        aria-label={`Membership tier distribution across ${distribution.length} tier(s)`}
        data-cy="tiersChartSvg"
      >
        <title>Active member distribution across membership tiers</title>
        {distribution.map((item, idx) => {
          const y = padTop + idx * rowHeight;
          const barW = Math.max(4, (item.count / maxCount) * barAreaW);
          const color = TIER_COLORS[idx % TIER_COLORS.length];
          return (
            <g key={item.tier}>
              <text x={padLeft - 10} y={y + 22} textAnchor="end" fontSize="13" fontWeight="600" fill="#0f172a">
                {item.tier}
              </text>
              <rect x={padLeft} y={y + 7} width={barAreaW} height={22} rx={6} fill="#f1f5f9" />
              <rect x={padLeft} y={y + 7} width={barW} height={22} rx={6} fill={color}>
                <title>{`${item.tier}: ${formatPoints(item.count)} members (${item.percentage}%)`}</title>
              </rect>
              <text x={padLeft + barAreaW + 10} y={y + 22} fontSize="12" fill="#334155">
                {`${formatPoints(item.count)} (${item.percentage}%)`}
              </text>
            </g>
          );
        })}
      </svg>
      <figcaption className="text-muted small text-center mt-2">
        Member distribution count and share percentage across {distribution.length} tier(s).
      </figcaption>
    </figure>
  );
};
