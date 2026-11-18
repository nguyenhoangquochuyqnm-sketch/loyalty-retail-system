import React, { useId } from 'react';

import CopyButton from './copy-button';

export interface QrCodeCardProps {
  value: string;
  title?: string;
  subtitle?: string;
  size?: number;
  dataCy?: string;
}

const GRID_SIZE = 21;

const isFinderModule = (row: number, col: number): boolean | null => {
  const inCorner = (r: number, c: number) => {
    if (r < 7 && c < 7) {
      if (r === 0 || r === 6 || c === 0 || c === 6) {
        return true;
      }
      return r >= 2 && r <= 4 && c >= 2 && c <= 4;
    }
    return null;
  };
  return inCorner(row, col) ?? inCorner(row, GRID_SIZE - 1 - col) ?? inCorner(GRID_SIZE - 1 - row, col);
};

const isModuleFilled = (value: string, row: number, col: number): boolean => {
  const finder = isFinderModule(row, col);
  if (finder !== null) {
    return finder;
  }
  if (row === 7 || col === 7) {
    return false;
  }
  // Deterministic arithmetic pseudo-QR pattern (no bitwise operators per ESLint rules)
  let seed = 17 + row * 31 + col * 13;
  for (let i = 0; i < value.length; i++) {
    seed = (seed * 33 + value.charCodeAt(i) * (i + 1)) % 9973;
  }
  return seed % 2 === 0;
};

export const QrCodeCard = ({ value, title, subtitle, size = 148, dataCy }: QrCodeCardProps) => {
  const codeId = useId();
  const cells: { x: number; y: number }[] = [];

  for (let row = 0; row < GRID_SIZE; row++) {
    for (let col = 0; col < GRID_SIZE; col++) {
      if (isModuleFilled(value, row, col)) {
        cells.push({ x: col, y: row });
      }
    }
  }

  return (
    <div className="d-flex flex-column align-items-center text-center gap-2 p-3 border rounded-3 bg-white" data-cy={dataCy}>
      {title && <div className="fw-semibold text-dark">{title}</div>}
      <div className="p-2 bg-white border rounded-2 shadow-sm">
        <svg
          width={size}
          height={size}
          viewBox={`-1 -1 ${GRID_SIZE + 2} ${GRID_SIZE + 2}`}
          role="img"
          aria-label={`QR code for ${value}`}
          shapeRendering="crispEdges"
        >
          <rect x="-1" y="-1" width={GRID_SIZE + 2} height={GRID_SIZE + 2} fill="#ffffff" />
          {cells.map(cell => (
            <rect key={`${cell.x}-${cell.y}`} x={cell.x} y={cell.y} width="1" height="1" fill="#0f172a" />
          ))}
        </svg>
      </div>
      <div className="d-flex flex-wrap align-items-center justify-content-center gap-2">
        <code id={codeId} className="px-2 py-1 rounded bg-light border text-dark small user-select-all" data-cy="qrCodeValue">
          {value}
        </code>
        <CopyButton targetId={codeId} label="Copy" />
      </div>
      {subtitle && <div className="text-muted small">{subtitle}</div>}
    </div>
  );
};

export default QrCodeCard;
