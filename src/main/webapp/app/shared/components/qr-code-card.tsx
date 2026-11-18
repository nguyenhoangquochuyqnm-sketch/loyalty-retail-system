import React, { useId, useMemo } from 'react';

import { create as createQrCode } from 'qrcode';

import CopyButton from './copy-button';

export interface QrCodeCardProps {
  value: string;
  title?: string;
  subtitle?: string;
  size?: number;
  dataCy?: string;
}

const QUIET_ZONE_MODULES = 4;

export const QrCodeCard = ({ value, title, subtitle, size = 148, dataCy }: QrCodeCardProps) => {
  const codeId = useId();

  const qrSvg = useMemo(() => {
    const trimmed = value.trim();
    if (!trimmed) {
      return null;
    }
    const matrix = createQrCode(trimmed, { errorCorrectionLevel: 'M' }).modules;
    const gridSize = matrix.size;
    const commands: string[] = [];

    for (let row = 0; row < gridSize; row++) {
      for (let col = 0; col < gridSize; col++) {
        if (matrix.get(row, col)) {
          commands.push(`M${col},${row}h1v1h-1z`);
        }
      }
    }

    return {
      gridSize,
      pathD: commands.join(''),
    };
  }, [value]);

  const totalUnits = (qrSvg?.gridSize ?? 21) + QUIET_ZONE_MODULES * 2;

  return (
    <div className="d-flex flex-column align-items-center text-center gap-2 p-3 border rounded-3 bg-white" data-cy={dataCy}>
      {title ? <div className="fw-semibold text-dark">{title}</div> : null}
      <div className="p-2 bg-white border rounded-2 shadow-sm">
        {qrSvg ? (
          <svg
            width={size}
            height={size}
            viewBox={`-${QUIET_ZONE_MODULES} -${QUIET_ZONE_MODULES} ${totalUnits} ${totalUnits}`}
            role="img"
            aria-label={`QR code for ${value}`}
            shapeRendering="crispEdges"
          >
            <rect x={-QUIET_ZONE_MODULES} y={-QUIET_ZONE_MODULES} width={totalUnits} height={totalUnits} fill="#ffffff" />
            <path d={qrSvg.pathD} fill="#0f172a" />
          </svg>
        ) : null}
      </div>
      <div className="d-flex flex-wrap align-items-center justify-content-center gap-2">
        <code id={codeId} className="px-2 py-1 rounded bg-light border text-dark small user-select-all" data-cy="qrCodeValue">
          {value}
        </code>
        <CopyButton targetId={codeId} label="Copy" />
      </div>
      {subtitle ? <div className="text-muted small">{subtitle}</div> : null}
    </div>
  );
};

export default QrCodeCard;
