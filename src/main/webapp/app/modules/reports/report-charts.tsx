import React from 'react';

import { formatPoints, formatVnd } from 'app/shared/util/format-utils';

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

const shouldShowLabel = (index: number, total: number): boolean => {
  if (total <= 10) {
    return true;
  }
  const step = Math.ceil(total / 8);
  return index % step === 0 || index === total - 1;
};

export interface RevenueBarChartProps {
  series: { period: string; revenue: number; invoiceCount: number }[];
}

export const RevenueBarChart = ({ series }: RevenueBarChartProps) => {
  if (series.length === 0) {
    return null;
  }

  const width = 760;
  const height = 280;
  const pad = { top: 20, right: 20, bottom: 48, left: 68 };
  const plotW = width - pad.left - pad.right;
  const plotH = height - pad.top - pad.bottom;

  const maxRevenue = Math.max(...series.map(item => item.revenue), 1);
  const slotW = plotW / series.length;
  const barW = Math.min(44, Math.max(8, slotW * 0.56));
  const yTicks = [0, 0.25, 0.5, 0.75, 1];

  const linePoints = series
    .map((item, idx) => {
      const cx = pad.left + idx * slotW + slotW / 2;
      const cy = pad.top + plotH - (item.revenue / maxRevenue) * plotH;
      return `${cx.toFixed(1)},${cy.toFixed(1)}`;
    })
    .join(' ');

  return (
    <figure className="mb-0" data-cy="revenueChartFigure">
      <svg
        viewBox={`0 0 ${width} ${height}`}
        className="w-100"
        style={{ maxHeight: '300px' }}
        role="img"
        aria-label={`Revenue trend across ${series.length} period(s)`}
        data-cy="revenueChartSvg"
      >
        <title>Revenue and invoice trend across selected periods</title>
        {yTicks.map(ratio => {
          const y = pad.top + plotH * (1 - ratio);
          return (
            <g key={ratio}>
              <line x1={pad.left} y1={y} x2={width - pad.right} y2={y} stroke="#e2e8f0" strokeDasharray={ratio > 0 ? '4 4' : undefined} />
              <text x={pad.left - 8} y={y + 4} textAnchor="end" fontSize="11" fill="#64748b">
                {formatCompactNumber(maxRevenue * ratio)}
              </text>
            </g>
          );
        })}

        {series.map((item, idx) => {
          const barH = (item.revenue / maxRevenue) * plotH;
          const x = pad.left + idx * slotW + (slotW - barW) / 2;
          const y = pad.top + plotH - barH;
          const cx = pad.left + idx * slotW + slotW / 2;
          return (
            <g key={item.period}>
              <rect x={x} y={y} width={barW} height={Math.max(barH, 1)} rx={4} fill="#4f46e5" opacity={0.85}>
                <title>{`${item.period}: ${formatVnd(item.revenue)} (${item.invoiceCount} invoices)`}</title>
              </rect>
              {shouldShowLabel(idx, series.length) && (
                <text x={cx} y={height - 16} textAnchor="middle" fontSize="11" fill="#475569">
                  {item.period}
                </text>
              )}
            </g>
          );
        })}

        {series.length > 1 && <polyline fill="none" stroke="#1e1b4b" strokeWidth={2} points={linePoints} />}
        {series.map((item, idx) => {
          const cx = pad.left + idx * slotW + slotW / 2;
          const cy = pad.top + plotH - (item.revenue / maxRevenue) * plotH;
          return <circle key={`pt-${item.period}`} cx={cx} cy={cy} r={3.5} fill="#1e1b4b" />;
        })}
      </svg>
      <figcaption className="text-muted small text-center mt-2">
        Paid invoice revenue (VND) grouped by period across {series.length} bucket(s).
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

  const width = 760;
  const height = 280;
  const pad = { top: 20, right: 20, bottom: 48, left: 64 };
  const plotW = width - pad.left - pad.right;
  const plotH = height - pad.top - pad.bottom;

  const maxPts = Math.max(...series.flatMap(item => [item.earned, item.redeemed]), 1);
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
      <svg
        viewBox={`0 0 ${width} ${height}`}
        className="w-100"
        style={{ maxHeight: '300px' }}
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
                  {item.period}
                </text>
              )}
            </g>
          );
        })}
      </svg>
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
  const width = 720;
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
