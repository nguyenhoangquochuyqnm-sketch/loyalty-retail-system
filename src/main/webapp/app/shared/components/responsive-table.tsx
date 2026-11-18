import './responsive-table.scss';

import React, { useId } from 'react';

export interface ResponsiveColumn<T> {
  key: string;
  header: string;
  render: (row: T) => React.ReactNode;
  align?: 'start' | 'end' | 'center';
}

export interface ResponsiveTableProps<T> {
  caption: string;
  hideCaption?: boolean;
  columns: ResponsiveColumn<T>[];
  rows: T[];
  getRowKey: (row: T) => string | number;
  emptyMessage?: string;
  onRowClick?: (row: T) => void;
  dataCy?: string;
}

export function ResponsiveTable<T>({
  caption,
  hideCaption = true,
  columns,
  rows,
  getRowKey,
  emptyMessage = 'No records found.',
  onRowClick,
  dataCy,
}: ResponsiveTableProps<T>) {
  const captionId = useId();

  return (
    <div tabIndex={0} role="region" aria-labelledby={captionId} className="loyalty-table-wrapper" data-cy={dataCy}>
      <table className="loyalty-table">
        <caption id={captionId} className={hideCaption ? 'visually-hidden' : undefined}>
          {caption}
        </caption>
        <thead>
          <tr>
            {columns.map(col => (
              <th key={col.key} scope="col" className={col.align === 'end' ? 'text-end' : col.align === 'center' ? 'text-center' : ''}>
                {col.header}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.length === 0 ? (
            <tr>
              <td colSpan={columns.length} className="text-center text-muted py-4" style={{ '--col-label': '""' } as React.CSSProperties}>
                {emptyMessage}
              </td>
            </tr>
          ) : (
            rows.map(row => (
              <tr
                key={getRowKey(row)}
                className={onRowClick ? 'loyalty-table__row--clickable' : undefined}
                onClick={onRowClick ? () => onRowClick(row) : undefined}
              >
                {columns.map((col, colIndex) => {
                  const alignClass = col.align === 'end' ? 'text-end' : col.align === 'center' ? 'text-center' : '';
                  if (colIndex === 0) {
                    return (
                      <th key={col.key} scope="row" className={alignClass}>
                        {col.render(row)}
                      </th>
                    );
                  }
                  return (
                    <td key={col.key} className={alignClass} style={{ '--col-label': JSON.stringify(col.header) } as React.CSSProperties}>
                      {col.render(row)}
                    </td>
                  );
                })}
              </tr>
            ))
          )}
        </tbody>
      </table>
    </div>
  );
}

export default ResponsiveTable;
