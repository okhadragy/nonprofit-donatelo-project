import { useEffect, useState } from "react";
import { fetchAdminReports, fetchAdminReport, refreshAdminReport } from "../api.js";

const formatLabel = (key) =>
  key
    .replace(/([A-Z])/g, " $1")
    .replace(/^./, (c) => c.toUpperCase())
    .trim();

const formatValue = (key, value) => {
  if (value === null || value === undefined) return "—";
  if (key.toLowerCase().includes("amount")) {
    return `EGP ${Number(value).toLocaleString()}`;
  }
  return String(value);
};

export default function ReportsPage({ isAdmin }) {
  const [reports, setReports] = useState([]);
  const [activeReport, setActiveReport] = useState(null);
  const [loadingList, setLoadingList] = useState(true);
  const [workingId, setWorkingId] = useState(null);
  const [error, setError] = useState(null);

  const loadCatalog = async () => {
    setLoadingList(true);
    setError(null);
    try {
      const list = await fetchAdminReports();
      setReports(list);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoadingList(false);
    }
  };

  useEffect(() => {
    if (isAdmin) {
      loadCatalog();
    } else {
      setLoadingList(false);
    }
  }, [isAdmin]);

  const handleLoadReport = async (id, shouldRefresh = false) => {
    setWorkingId(id);
    setError(null);
    try {
      const data = shouldRefresh
        ? await refreshAdminReport(id)
        : await fetchAdminReport(id);
      setActiveReport(data);
      setReports((current) =>
        current.map((r) => (r.id === id ? { ...r, loaded: true } : r))
      );
    } catch (err) {
      setError(err.message);
    } finally {
      setWorkingId(null);
    }
  };

  if (!isAdmin) {
    return (
      <>
        <header className="page-head">
          <div>
            <h1>Admin Reports</h1>
            <p>Administrator access is required to view reports.</p>
          </div>
        </header>
        <section className="panel">
          <p className="empty">Only administrators can access lazy-loaded admin reports.</p>
        </section>
      </>
    );
  }

  const columns =
    activeReport && activeReport.rows && activeReport.rows.length > 0
      ? Object.keys(activeReport.rows[0])
      : [];

  return (
    <>
      <header className="page-head">
        <div>
          <h1>Admin Reports</h1>
          <p>Reports are lazy-loaded via Virtual Proxy only when requested.</p>
        </div>
      </header>

      {error && (
        <p className="donation-message error" role="alert">
          {error}
        </p>
      )}

      {loadingList ? (
        <section className="panel">
          <p className="empty">Loading report catalog…</p>
        </section>
      ) : (
        <section className="report-grid">
          {reports.map((report) => (
            <article className="panel report-card" key={report.id}>
              <div className="report-card-head">
                <h2>{report.title}</h2>
                <span className={report.loaded ? "pill good" : "pill warn"}>
                  {report.loaded ? "Loaded (Cached)" : "Not loaded (Proxy)"}
                </span>
              </div>
              <p className="report-card-desc">{report.description}</p>
              <div className="report-card-actions">
                <button
                  type="button"
                  className="btn primary"
                  disabled={workingId !== null}
                  onClick={() => handleLoadReport(report.id, false)}
                >
                  {workingId === report.id
                    ? "Loading…"
                    : report.loaded
                      ? "View Report"
                      : "Load Report"}
                </button>
                {report.loaded && (
                  <button
                    type="button"
                    className="btn"
                    disabled={workingId !== null}
                    onClick={() => handleLoadReport(report.id, true)}
                  >
                    Refresh
                  </button>
                )}
              </div>
            </article>
          ))}
        </section>
      )}

      {activeReport && (
        <section className="panel report-detail-panel">
          <div className="payment-table-head">
            <div>
              <h2>{activeReport.title}</h2>
              <p>
                Generated at{" "}
                {activeReport.generatedAt
                  ? new Date(activeReport.generatedAt).toLocaleString()
                  : "—"}
              </p>
            </div>
            <button
              type="button"
              className="btn"
              disabled={workingId !== null}
              onClick={() => handleLoadReport(activeReport.reportId, true)}
            >
              {workingId === activeReport.reportId ? "Refreshing…" : "Refresh Report"}
            </button>
          </div>

          {activeReport.summary && (
            <div className="report-summary-grid">
              {Object.entries(activeReport.summary).map(([key, value]) => (
                <div className="report-stat" key={key}>
                  <span>{formatLabel(key)}</span>
                  <strong>{formatValue(key, value)}</strong>
                </div>
              ))}
            </div>
          )}

          <div className="table-wrap">
            {columns.length === 0 ? (
              <p className="empty">No rows found for this report.</p>
            ) : (
              <table>
                <thead>
                  <tr>
                    {columns.map((col) => (
                      <th key={col}>{formatLabel(col)}</th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {activeReport.rows.map((row, idx) => (
                    <tr key={idx}>
                      {columns.map((col) => (
                        <td key={col}>{formatValue(col, row[col])}</td>
                      ))}
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        </section>
      )}
    </>
  );
}
