import { useEffect, useState } from "react";
import {
  fetchDonations,
  createDonation,
  updateDonation,
  cancelDonation,
  deleteDonationPermanently,
  processDonationPayment,
  confirmDonationReceipt,
  generateDonationDocument,
} from "../api.js";
import ConfirmModal from "./ConfirmModal.jsx";

const money = (value) => `EGP ${Number(value).toLocaleString()}`;
const normalizeMethod = (method) => {
  const key = (method || "").trim().toUpperCase();
  return { CASH: "Cash", CARD: "Card", CHECK: "Check" }[key] || "Cash";
};
const statusClass = (status) => ({
  PENDING: "pill warn",
  COMPLETED: "pill good",
  SUCCEEDED: "pill good",
  FAILED: "pill bad",
  CANCELLED: "pill",
}[status] || "pill");
const displayStatus = (status) => (status || "PENDING").toLowerCase();

export default function DonationPage({ donors, donationTypes, currentUser, onDonationAdded, isAdmin, onOpenPayments }) {
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [feedback, setFeedback] = useState("");
  const [editing, setEditing] = useState(null);
  const [saving, setSaving] = useState(false);
  const [cancellingRow, setCancellingRow] = useState(null);
  const [cancelling, setCancelling] = useState(false);
  const [permanentDeleteRow, setPermanentDeleteRow] = useState(null);
  const [deletingPermanently, setDeletingPermanently] = useState(false);
  const [workingId, setWorkingId] = useState(null);
  const [query, setQuery] = useState("");
  const [documentResult, setDocumentResult] = useState(null);
  const [generatingDocument, setGeneratingDocument] = useState(null);

  const loadDonations = () => {
    setLoading(true);
    fetchDonations()
      .then(setRows)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    loadDonations();
  }, []);

  const blank = () => ({
    id: null,
    amount: "",
    date: new Date().toISOString().slice(0, 10),
    method: "Cash",
    donorId: isAdmin
      ? (donors.length ? String(donors[0].id) : "")
      : (currentUser?.id != null ? String(currentUser.id) : ""),
    donationTypeId: donationTypes.length ? String(donationTypes[0].id) : "",
  });

  const startEdit = (row) => setEditing({
    id: row.id,
    amount: row.amount,
    date: row.date,
    method: normalizeMethod(row.method),
    donorId: row.donorId != null ? String(row.donorId) : "",
    donationTypeId: row.donationTypeId != null ? String(row.donationTypeId) : "",
  });

  const save = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError(null);
    setFeedback("");
    const payload = {
      amount: Number(editing.amount),
      date: editing.date,
      method: editing.method,
      donorId: editing.donorId ? Number(editing.donorId) : null,
      donationTypeId: editing.donationTypeId ? Number(editing.donationTypeId) : null,
    };
    try {
      if (editing.id === null) {
        const donation = await createDonation(payload);
        onDonationAdded(donation);
        setFeedback("Donation recorded as pending until payment or receipt is confirmed.");
      } else {
        await updateDonation(editing.id, payload);
        setFeedback("Pending donation updated.");
      }
      setEditing(null);
      loadDonations();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  };

  const payByCard = async (row) => {
    setWorkingId(row.id);
    setError(null);
    setFeedback("");
    try {
      const payment = await processDonationPayment(row.id, { paymentToken: "frontend-demo-token" });
      setFeedback(payment.status === "SUCCEEDED"
        ? `Simulated card payment succeeded for donation #${row.id}.`
        : `Payment attempt failed: ${payment.failureReason || "Payment declined"}. The donation is still pending.`);
      loadDonations();
    } catch (err) {
      setError(err.message);
    } finally {
      setWorkingId(null);
    }
  };

  const confirmReceipt = async (row) => {
    setWorkingId(row.id);
    setError(null);
    setFeedback("");
    try {
      const payment = await confirmDonationReceipt(row.id);
      setFeedback(`Receipt confirmed for donation #${row.id} (${payment.method.toLowerCase()}).`);
      loadDonations();
    } catch (err) {
      setError(err.message);
    } finally {
      setWorkingId(null);
    }
  };

  const confirmCancellation = async () => {
    if (!cancellingRow) return;
    setCancelling(true);
    setError(null);
    try {
      await cancelDonation(cancellingRow.id);
      setCancellingRow(null);
      setFeedback(`Donation #${cancellingRow.id} cancelled.`);
      loadDonations();
    } catch (err) {
      setError(err.message);
    } finally {
      setCancelling(false);
    }
  };



  const permanentlyDelete = async () => {
    if (!permanentDeleteRow) return;
    setDeletingPermanently(true);
    setError(null);
    try {
      await deleteDonationPermanently(permanentDeleteRow.id);
      setFeedback(`Donation #${permanentDeleteRow.id} and its payment records were permanently deleted.`);
      setPermanentDeleteRow(null);
      loadDonations();
    } catch (err) {
      setError(err.message);
    } finally {
      setDeletingPermanently(false);
    }
  };

  const generateDocument = async (row, type) => {
    setGeneratingDocument(`${row.id}-${type}`);
    setError(null);
    try {
      const content = await generateDonationDocument(row.id, type);
      setDocumentResult({
        title: `${type === "tax" ? "Tax document" : "Receipt"} for ${row.donorName || "donation"}`,
        content,
      });
    } catch (err) {
      setError(err.message);
    } finally {
      setGeneratingDocument(null);
    }
  };

  const downloadDocument = () => {
    if (!documentResult) return;
    const blob = new Blob([documentResult.content], { type: "text/plain;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `${documentResult.title.toLowerCase().replace(/[^a-z0-9]+/g, "-")}.txt`;
    link.click();
    URL.revokeObjectURL(url);
  };

  const visible = rows.filter((row) =>
    Object.values(row).join(" ").toLowerCase().includes(query.toLowerCase())
  );

  return (
    <>
      <header className="page-head">
        <div>
          <h1>Donations</h1>
          <p>{rows.length} records · pending donations need payment or receipt confirmation</p>
        </div>
        {!isAdmin && <button className="btn primary" onClick={() => setEditing(blank())}>Add donation</button>}
      </header>

      {error && <p className="donation-message error" role="alert">{error}</p>}
      {feedback && <p className="donation-message success" role="status">{feedback}</p>}

      <section className="panel">
        <div className="toolbar">
          <input type="search" placeholder="Search donations" value={query} onChange={(e) => setQuery(e.target.value)} />
        </div>
        <div className="table-wrap">
          {loading ? <p className="empty">Loading donations…</p> : (
            <table>
              <thead>
                <tr><th>Donor</th><th>Amount</th><th>Date</th><th>Method</th><th>Type</th><th>Status</th><th className="actions">Actions</th></tr>
              </thead>
              <tbody>
                {visible.map((row) => {
                  const status = row.status || "PENDING";
                  const isPending = status === "PENDING";
                  const isCompleted = status === "COMPLETED";
                  const isRefunded = status === "REFUNDED";
                  const isCard = row.method?.toUpperCase() === "CARD";
                  const isManual = ["CASH", "CHECK"].includes(row.method?.toUpperCase());
                  return (
                    <tr key={row.id}>
                      <td>{row.donorName || "—"}</td>
                      <td>{money(row.amount)}</td>
                      <td>{row.date}</td>
                      <td>{row.method}</td>
                      <td>{row.donationTypeName || "—"}</td>
                      <td><span className={statusClass(status)}>{displayStatus(status)}</span></td>
                      <td className="actions donation-actions">
                        {isPending && <button className="btn small" onClick={() => startEdit(row)}>Edit</button>}
                        {isPending && isCard && !isAdmin && (
                          <button className="btn small primary" disabled={workingId !== null} onClick={() => payByCard(row)}>
                            {workingId === row.id ? "Processing…" : "Pay (simulation)"}
                          </button>
                        )}
                        {isPending && isManual && isAdmin && (
                          <button className="btn small primary" disabled={workingId !== null} onClick={() => confirmReceipt(row)}>
                            {workingId === row.id ? "Confirming…" : "Confirm received"}
                          </button>
                        )}
                        {isPending && <button className="btn small danger" onClick={() => setCancellingRow(row)}>Cancel</button>}
                        {isCompleted && (
                          <>
                            <button className="btn small" disabled={generatingDocument !== null} onClick={() => generateDocument(row, "receipt")}>
                              {generatingDocument === `${row.id}-receipt` ? "Generating…" : "Receipt"}
                            </button>
                            <button className="btn small" disabled={generatingDocument !== null} onClick={() => generateDocument(row, "tax")}>
                              {generatingDocument === `${row.id}-tax` ? "Generating…" : "Tax"}
                            </button>
                          </>
                        )}
                        {(isCompleted || isRefunded) && <button className="btn small" onClick={() => onOpenPayments(row.id)}>Payments</button>}
                        {isAdmin && <button className="btn small danger" onClick={() => setPermanentDeleteRow(row)}>Delete permanently</button>}
                      </td>
                    </tr>
                  );
                })}
                {visible.length === 0 && <tr><td colSpan="7" className="empty">{rows.length === 0 ? "No donations yet. Add the first donation." : "No matches for that search."}</td></tr>}
              </tbody>
            </table>
          )}
        </div>
      </section>

      
{editing && (
        <div className="overlay" onClick={() => setEditing(null)} onKeyDown={(e) => e.key === "Escape" && setEditing(null)}>
          <form className="modal" role="dialog" aria-modal="true" onClick={(e) => e.stopPropagation()} onSubmit={save}>
            <h2>{editing.id === null ? "Add donation" : "Edit pending donation"}</h2>
            {isAdmin ? (
              <label>Donor
                <select value={editing.donorId} onChange={(e) => setEditing({ ...editing, donorId: e.target.value })}>
                  <option value="">— Select donor —</option>
                  {donors.map((donor) => <option key={donor.id} value={donor.id}>{donor.name}</option>)}
                </select>
              </label>
            ) : (
              <label>Donor
                <input
                  type="text"
                  value={currentUser?.name || currentUser?.username || ""}
                  readOnly
                  disabled
                />
              </label>
            )}
            <label>Amount (EGP)
              <input type="number" required min={0.01} step="0.01" autoFocus value={editing.amount} onChange={(e) => setEditing({ ...editing, amount: e.target.value })} />
            </label>
            <label>Date
              <input type="date" required value={editing.date} onChange={(e) => setEditing({ ...editing, date: e.target.value })} />
            </label>
            <label>Method
              <select value={editing.method} onChange={(e) => setEditing({ ...editing, method: e.target.value })}>
                {["Cash", "Card", "Check"].map((method) => <option key={method}>{method}</option>)}
              </select>
            </label>
            <label>Type
              <select value={editing.donationTypeId} onChange={(e) => setEditing({ ...editing, donationTypeId: e.target.value })}>
                <option value="">— Select type —</option>
                {donationTypes.map((type) => <option key={type.id} value={type.id}>{type.name}</option>)}
              </select>
            </label>
            <div className="modal-actions">
              <button type="button" className="btn" onClick={() => setEditing(null)}>Close</button>
              <button type="submit" className="btn primary" disabled={saving}>{saving ? "Saving…" : "Save donation"}</button>
            </div>
          </form>
        </div>
      )}

      {documentResult && (
        <div className="overlay" onClick={() => setDocumentResult(null)}>
          <section className="modal document-modal" role="dialog" aria-modal="true" aria-labelledby="document-title" onClick={(e) => e.stopPropagation()}>
            <h2 id="document-title">{documentResult.title}</h2>
            <pre className="document-content">{documentResult.content}</pre>
            <div className="modal-actions">
              <button type="button" className="btn" onClick={() => setDocumentResult(null)}>Close</button>
              <button type="button" className="btn primary" onClick={downloadDocument}>Download .txt</button>
            </div>
          </section>
        </div>
      )}

      <ConfirmModal
        isOpen={Boolean(cancellingRow)}
        title="Cancel donation?"
        message={cancellingRow ? `Cancel this pending donation of ${money(cancellingRow.amount)}? The record will remain in the donation history.` : ""}
        confirmText="Cancel donation"
        onConfirm={confirmCancellation}
        onCancel={() => setCancellingRow(null)}
        loading={cancelling}
      />

      <ConfirmModal
        isOpen={Boolean(permanentDeleteRow)}
        title="Permanently delete donation?"
        message={permanentDeleteRow ? `Delete donation #${permanentDeleteRow.id} and every linked payment record from the database? This cannot be undone.` : ""}
        confirmText="Delete permanently"
        onConfirm={permanentlyDelete}
        onCancel={() => setPermanentDeleteRow(null)}
        loading={deletingPermanently}
      />
    </>
  );
}
