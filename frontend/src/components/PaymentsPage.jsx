import { useEffect, useMemo, useState } from "react";
import {
  confirmRefund,
  fetchAllPayments,
  fetchAllRefunds,
  startFullRefund,
} from "../api.js";
import ConfirmModal from "./ConfirmModal.jsx";

const money = (value) => `EGP ${Number(value).toLocaleString()}`;
const statusClass = (status) => ({
  PENDING: "pill warn",
  COMPLETED: "pill good",
  SUCCEEDED: "pill good",
  FAILED: "pill bad",
  CANCELLED: "pill",
  REFUNDED: "pill",
}[status] || "pill");
const displayStatus = (status) => (status || "").toLowerCase();

export default function PaymentsPage({ initialDonationId = null, isAdmin = false }) {
  const [payments, setPayments] = useState([]);
  const [refunds, setRefunds] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refundsLoading, setRefundsLoading] = useState(true);
  const [error, setError] = useState("");
  const [feedback, setFeedback] = useState("");
  const [query, setQuery] = useState("");
  const [methodFilter, setMethodFilter] = useState("all");
  const [paymentStatusFilter, setPaymentStatusFilter] = useState("all");
  const [donationStatusFilter, setDonationStatusFilter] = useState("all");
  const [donationIdFilter, setDonationIdFilter] = useState("all");
  const [refundQuery, setRefundQuery] = useState("");
  const [refundStatusFilter, setRefundStatusFilter] = useState("all");
  const [refundDonationStatusFilter, setRefundDonationStatusFilter] = useState("all");
  const [refundDonationIdFilter, setRefundDonationIdFilter] = useState("all");
  const [refundPaymentIdFilter, setRefundPaymentIdFilter] = useState("all");
  const [paymentToRefund, setPaymentToRefund] = useState(null);
  const [startingRefund, setStartingRefund] = useState(false);
  const [refundToConfirm, setRefundToConfirm] = useState(null);
  const [confirmingRefund, setConfirmingRefund] = useState(false);
  const [refundToFail, setRefundToFail] = useState(null);
  const [refundFailureReason, setRefundFailureReason] = useState("");

  const loadPayments = () => {
    setLoading(true);
    fetchAllPayments()
      .then(setPayments)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  };

  const loadRefunds = () => {
    setRefundsLoading(true);
    fetchAllRefunds()
      .then(setRefunds)
      .catch((err) => setError(err.message))
      .finally(() => setRefundsLoading(false));
  };

  useEffect(() => {
    setDonationIdFilter(initialDonationId ? String(initialDonationId) : "all");
    setPaymentStatusFilter(initialDonationId ? "SUCCEEDED" : "all");
    setRefundDonationIdFilter(initialDonationId ? String(initialDonationId) : "all");
  }, [initialDonationId]);

  useEffect(() => {
    loadPayments();
    loadRefunds();
  }, []);

  const methods = useMemo(() => [...new Set(payments.map((payment) => payment.method).filter(Boolean))], [payments]);
  const donationIds = useMemo(() => [...new Set(payments.map((payment) => String(payment.donationId)))], [payments]);
  const refundDonationIds = useMemo(() => [...new Set(refunds.map((refund) => String(refund.donationId)))], [refunds]);
  const refundPaymentIds = useMemo(() => [...new Set(refunds.map((refund) => String(refund.paymentId)))], [refunds]);
  const filteredRefunds = refunds.filter((refund) => {
    const searchText = [refund.refundId, refund.paymentId, refund.donationId, refund.donorName,
      refund.amount, refund.status, refund.donationStatus, refund.failureReason,
      refund.createdAt, refund.completedAt].join(" ").toLowerCase();
    return searchText.includes(refundQuery.trim().toLowerCase())
      && (refundStatusFilter === "all" || refund.status === refundStatusFilter)
      && (refundDonationStatusFilter === "all" || refund.donationStatus === refundDonationStatusFilter)
      && (refundDonationIdFilter === "all" || String(refund.donationId) === refundDonationIdFilter)
      && (refundPaymentIdFilter === "all" || String(refund.paymentId) === refundPaymentIdFilter);
  });
  const filteredPayments = payments.filter((payment) => {
    const searchText = [payment.donationId, payment.donorName, payment.amount, payment.method,
      payment.status, payment.donationStatus, payment.providerReference, payment.failureReason]
      .join(" ").toLowerCase();
    return searchText.includes(query.trim().toLowerCase())
      && (methodFilter === "all" || payment.method === methodFilter)
      && (paymentStatusFilter === "all" || payment.status === paymentStatusFilter)
      && (donationStatusFilter === "all" || payment.donationStatus === donationStatusFilter)
      && (donationIdFilter === "all" || String(payment.donationId) === donationIdFilter);
  });

  const clearFilters = () => {
    setQuery("");
    setMethodFilter("all");
    setPaymentStatusFilter("all");
    setDonationStatusFilter("all");
    setDonationIdFilter("all");
  };

  const clearRefundFilters = () => {
    setRefundQuery("");
    setRefundStatusFilter("all");
    setRefundDonationStatusFilter("all");
    setRefundDonationIdFilter("all");
    setRefundPaymentIdFilter("all");
  };

  const refreshFinancialData = () => {
    loadPayments();
    loadRefunds();
  };

  const createRefund = async () => {
    if (!paymentToRefund) return;
    setStartingRefund(true);
    setError("");
    try {
      await startFullRefund(paymentToRefund.transactionId);
      setPaymentToRefund(null);
      setFeedback(`Full refund for payment #${paymentToRefund.transactionId} is Pending admin confirmation.`);
      refreshFinancialData();
    } catch (err) {
      setError(err.message);
    } finally {
      setStartingRefund(false);
    }
  };

  const submitRefundConfirmation = async (refundId, status, failureReason = null) => {
    setConfirmingRefund(true);
    setError("");
    try {
      await confirmRefund(refundId, { status, failureReason });
      setRefundToConfirm(null);
      setRefundToFail(null);
      setRefundFailureReason("");
      setFeedback(status === "SUCCEEDED"
        ? "Refund confirmed as successful. The donation is Refunded when all successful payments are fully refunded."
        : "Refund marked Failed; the donation remains Completed.");
      refreshFinancialData();
    } catch (err) {
      setError(err.message);
    } finally {
      setConfirmingRefund(false);
    }
  };

  const submitFailedRefund = (event) => {
    event.preventDefault();
    if (!refundToFail || !refundFailureReason.trim()) return;
    submitRefundConfirmation(refundToFail.refundId, "FAILED", refundFailureReason.trim());
  };

  const paymentRefunds = (paymentId) => refunds.filter((refund) => refund.paymentId === paymentId);
  const canStartRefund = (payment) => payment.status === "SUCCEEDED"
    && payment.donationStatus === "COMPLETED"
    && !paymentRefunds(payment.transactionId).some((refund) => ["PENDING", "SUCCEEDED"].includes(refund.status));

  return (
    <>
      <header className="page-head">
        <div>
          <h1>Payments</h1>
          <p>{filteredPayments.length} of {payments.length} payment transactions</p>
        </div>
      </header>

      {error && <p className="donation-message error" role="alert">{error}</p>}
      {feedback && <p className="donation-message success" role="status">{feedback}</p>}

      <section className="panel">
        <div className="payment-filters">
          <label className="payment-search">Search payments
            <input type="search" placeholder="Donor, reference, method, status..." value={query} onChange={(event) => setQuery(event.target.value)} />
          </label>
          <label>Method
            <select value={methodFilter} onChange={(event) => setMethodFilter(event.target.value)}>
              <option value="all">All methods</option>
              {methods.map((method) => <option key={method} value={method}>{method}</option>)}
            </select>
          </label>
          <label>Payment status
            <select value={paymentStatusFilter} onChange={(event) => setPaymentStatusFilter(event.target.value)}>
              <option value="all">All payment statuses</option>
              {["PENDING", "SUCCEEDED", "FAILED"].map((status) => <option key={status} value={status}>{displayStatus(status)}</option>)}
            </select>
          </label>
          <label>Donation status
            <select value={donationStatusFilter} onChange={(event) => setDonationStatusFilter(event.target.value)}>
              <option value="all">All donation statuses</option>
              {["PENDING", "COMPLETED", "CANCELLED", "REFUNDED"].map((status) => <option key={status} value={status}>{displayStatus(status)}</option>)}
            </select>
          </label>
          <label>Donation
            <select value={donationIdFilter} onChange={(event) => setDonationIdFilter(event.target.value)}>
              <option value="all">All donations</option>
              {donationIds.map((id) => <option key={id} value={id}>Donation #{id}</option>)}
            </select>
          </label>
          <button type="button" className="btn" onClick={clearFilters}>Clear filters</button>
        </div>

        <div className="table-wrap">
          {loading ? <p className="empty">Loading payments...</p> : (
            <table className="payments-table">
              <thead>
                <tr>
                  <th>Donation</th><th>Donor</th><th>Amount</th><th>Method</th><th>Payment status</th><th>Donation status</th><th>Provider reference</th><th>Failure details</th><th>Processed</th>
                  {isAdmin && <th className="actions">Admin actions</th>}
                </tr>
              </thead>
              <tbody>
                {filteredPayments.map((payment) => {
                  return (
                    <tr key={payment.transactionId}>
                      <td>#{payment.donationId}</td>
                      <td>{payment.donorName || "-"}</td>
                      <td>{money(payment.amount)}</td>
                      <td>{payment.method}</td>
                      <td><span className={statusClass(payment.status)}>{displayStatus(payment.status)}</span></td>
                      <td><span className={statusClass(payment.donationStatus)}>{displayStatus(payment.donationStatus)}</span></td>
                      <td>{payment.providerReference || "-"}</td>
                      <td>{payment.failureReason || "-"}</td>
                      <td>{payment.completedAt || payment.createdAt}</td>
                      {isAdmin && (
                        <td className="actions donation-actions">
                          {canStartRefund(payment) && <button type="button" className="btn small" onClick={() => setPaymentToRefund(payment)}>Refund full amount</button>}
                        </td>
                      )}
                    </tr>
                  );
                })}
                {!loading && filteredPayments.length === 0 && (
                  <tr><td colSpan={isAdmin ? 10 : 9} className="empty">{payments.length ? "No payments match these filters." : "No payment transactions yet."}</td></tr>
                )}
              </tbody>
            </table>
          )}
        </div>
      </section>

      <section className="panel payment-table-panel">
        <header className="payment-table-head">
          <div><h2>Refunds</h2><p>{filteredRefunds.length} of {refunds.length} refund attempts</p></div>
        </header>
        <div className="payment-filters">
          <label className="payment-search">Search refunds
            <input type="search" placeholder="Refund, payment, donation, donor, reason..." value={refundQuery} onChange={(event) => setRefundQuery(event.target.value)} />
          </label>
          <label>Refund status
            <select value={refundStatusFilter} onChange={(event) => setRefundStatusFilter(event.target.value)}>
              <option value="all">All refund statuses</option>
              {["PENDING", "SUCCEEDED", "FAILED"].map((status) => <option key={status} value={status}>{displayStatus(status)}</option>)}
            </select>
          </label>
          <label>Donation status
            <select value={refundDonationStatusFilter} onChange={(event) => setRefundDonationStatusFilter(event.target.value)}>
              <option value="all">All donation statuses</option>
              {["COMPLETED", "REFUNDED"].map((status) => <option key={status} value={status}>{displayStatus(status)}</option>)}
            </select>
          </label>
          <label>Donation
            <select value={refundDonationIdFilter} onChange={(event) => setRefundDonationIdFilter(event.target.value)}>
              <option value="all">All donations</option>
              {refundDonationIds.map((id) => <option key={id} value={id}>Donation #{id}</option>)}
            </select>
          </label>
          <label>Payment
            <select value={refundPaymentIdFilter} onChange={(event) => setRefundPaymentIdFilter(event.target.value)}>
              <option value="all">All payments</option>
              {refundPaymentIds.map((id) => <option key={id} value={id}>Payment #{id}</option>)}
            </select>
          </label>
          <button type="button" className="btn" onClick={clearRefundFilters}>Clear filters</button>
        </div>
        <div className="table-wrap">
          {refundsLoading ? <p className="empty">Loading refunds...</p> : (
            <table className="payments-table">
              <thead>
                <tr><th>Refund</th><th>Payment</th><th>Donation</th><th>Donor</th><th>Amount</th><th>Status</th><th>Failure details</th><th>Created</th><th>Completed</th>{isAdmin && <th className="actions">Admin actions</th>}</tr>
              </thead>
              <tbody>
                {filteredRefunds.map((refund) => (
                  <tr key={refund.refundId}>
                    <td>#{refund.refundId}</td>
                    <td>#{refund.paymentId}</td>
                    <td>#{refund.donationId}</td>
                    <td>{refund.donorName || "-"}</td>
                    <td>{money(refund.amount)}</td>
                    <td><span className={statusClass(refund.status)}>{displayStatus(refund.status)}</span></td>
                    <td>{refund.failureReason || "-"}</td>
                    <td>{refund.createdAt}</td>
                    <td>{refund.completedAt || "-"}</td>
                    {isAdmin && <td className="actions donation-actions">{refund.status === "PENDING" && <><button type="button" className="btn small primary" disabled={confirmingRefund} onClick={() => setRefundToConfirm(refund)}>Confirm succeeded</button><button type="button" className="btn small danger" disabled={confirmingRefund} onClick={() => { setRefundFailureReason(""); setRefundToFail(refund); }}>Mark failed</button></>}</td>}
                  </tr>
                ))}
                {!refundsLoading && filteredRefunds.length === 0 && <tr><td colSpan={isAdmin ? 10 : 9} className="empty">{refunds.length ? "No refunds match these filters." : "No refunds yet."}</td></tr>}
              </tbody>
            </table>
          )}
        </div>
      </section>

      {refundToFail && (
        <div className="overlay" onClick={() => setRefundToFail(null)}>
          <form className="modal payment-edit-modal" role="dialog" aria-modal="true" onClick={(event) => event.stopPropagation()} onSubmit={submitFailedRefund}>
            <h2>Mark refund #{refundToFail.refundId} failed</h2>
            <label>Failure details<textarea required maxLength="500" rows="3" value={refundFailureReason} onChange={(event) => setRefundFailureReason(event.target.value)} /></label>
            <div className="modal-actions"><button type="button" className="btn" onClick={() => setRefundToFail(null)}>Close</button><button type="submit" className="btn danger-filled" disabled={confirmingRefund || !refundFailureReason.trim()}>{confirmingRefund ? "Saving..." : "Confirm failed"}</button></div>
          </form>
        </div>
      )}

      <ConfirmModal isOpen={Boolean(paymentToRefund)} title="Start full refund?" message={paymentToRefund ? `Create a pending full refund of ${money(paymentToRefund.amount)} for payment #${paymentToRefund.transactionId}? The donation stays Completed until all successful payments are refunded.` : ""} confirmText="Start refund" onConfirm={createRefund} onCancel={() => setPaymentToRefund(null)} loading={startingRefund} />
      <ConfirmModal isOpen={Boolean(refundToConfirm)} title="Confirm successful refund?" message={refundToConfirm ? `Confirm refund #${refundToConfirm.refundId} for ${money(refundToConfirm.amount)} as Succeeded?` : ""} confirmText="Confirm succeeded" onConfirm={() => submitRefundConfirmation(refundToConfirm.refundId, "SUCCEEDED")} onCancel={() => setRefundToConfirm(null)} loading={confirmingRefund} />
    </>
  );
}


