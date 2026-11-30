import { useEffect, useMemo, useState } from 'react'

/**
 * Compact table with client-side pagination. Reused for the metric list and the
 * filesystem breakdown so long lists never push the page into a wall of rows.
 */
export default function PaginatedTable({
  columns,
  rows,
  rowsPerPage = 8,
  emptyLabel = 'Nothing to show',
  pageSizeOptions = [5, 8, 10, 25],
}) {
  const [page, setPage] = useState(1)
  const [size, setSize] = useState(rowsPerPage)

  const pageCount = Math.max(1, Math.ceil(rows.length / size))

  // Clamp the page when the data or page size changes underneath us.
  useEffect(() => {
    setPage((p) => Math.min(p, pageCount))
  }, [pageCount])

  useEffect(() => {
    setPage(1)
  }, [size])

  const start = (page - 1) * size
  const visible = useMemo(() => rows.slice(start, start + size), [rows, start, size])

  if (rows.length === 0) {
    return <p className="muted small">{emptyLabel}</p>
  }

  return (
    <div className="paged">
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              {columns.map((col) => (
                <th key={col.key} style={col.width ? { width: col.width } : undefined}>{col.label}</th>
              ))}
            </tr>
          </thead>
          <tbody>
            {visible.map((row, i) => (
              <tr key={row.key ?? start + i}>
                {columns.map((col) => (
                  <td key={col.key} className={col.className}>{col.render(row, start + i)}</td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="pager">
        <span className="muted small">
          {start + 1}–{Math.min(start + size, rows.length)} of {rows.length}
        </span>

        <div className="pager-controls">
          <label className="pager-size">
            <span className="muted small">Rows</span>
            <select value={size} onChange={(e) => setSize(Number(e.target.value))} aria-label="Rows per page">
              {pageSizeOptions.map((n) => <option key={n} value={n}>{n}</option>)}
            </select>
          </label>

          <div className="pager-buttons">
            <button className="btn btn-ghost btn-xs" onClick={() => setPage(1)} disabled={page === 1} aria-label="First page">«</button>
            <button className="btn btn-ghost btn-xs" onClick={() => setPage((p) => p - 1)} disabled={page === 1}>Prev</button>
            <span className="pager-page mono small">{page} / {pageCount}</span>
            <button className="btn btn-ghost btn-xs" onClick={() => setPage((p) => p + 1)} disabled={page === pageCount}>Next</button>
            <button className="btn btn-ghost btn-xs" onClick={() => setPage(pageCount)} disabled={page === pageCount} aria-label="Last page">»</button>
          </div>
        </div>
      </div>
    </div>
  )
}
