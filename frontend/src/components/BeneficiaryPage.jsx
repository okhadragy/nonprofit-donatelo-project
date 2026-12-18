import { useState, useEffect } from "react";
import {
  fetchBeneficiaries,
  createBeneficiary,
  updateBeneficiary,
  deleteBeneficiary,
  fetchBeneficiaryCategories,
  fetchResources,
  createResource,
  fetchResourceCategories,
  distributeResource,
  fetchDistributions,
  restockResource,
  restockLowStockResources,
  undoLastResourceCommand,
  fetchResourceCommandHistory,
} from "../api.js";
import ConfirmModal from "./ConfirmModal.jsx";
import { validateOptionalPhone } from "../phoneValidation.js";

const pillClass = (value) =>
  ["Active", "Ongoing"].includes(value)
    ? "pill good"
    : ["Planned", "Waitlist", "Pending"].includes(value)
    ? "pill warn"
    : "pill";

const LOW_STOCK = 5; // below this a resource is "low stock" (same default as the backend)
const stockPill = (qty) =>
  qty <= 0 ? <span className="pill bad">Out of stock</span>
    : qty < LOW_STOCK ? <span className="pill warn">{qty} (low)</span>
    : <span className="pill good">{qty}</span>;
const ErrorLine = ({ message }) =>
  message ? <p className="text-danger" role="alert" style={{ margin: 0, fontSize: "0.88rem" }}>{message}</p> : null;

export default function BeneficiaryPage() {
  const [activeTab, setActiveTab] = useState("beneficiaries");

  const [beneficiaries, setBeneficiaries] = useState([]);
  const [beneficiaryCategories, setBeneficiaryCategories] = useState([]);
  const [resources, setResources] = useState([]);
  const [resourceCategories, setResourceCategories] = useState([]);
  const [distributions, setDistributions] = useState([]);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [query, setQuery] = useState("");

  const [editingBeneficiary, setEditingBeneficiary] = useState(null);
  const [editingResource, setEditingResource] = useState(null);
  const [distributeModal, setDistributeModal] = useState(null);
  const [restockModal, setRestockModal] = useState(null); // { resource (null = all low stock), quantity, error }
  const [history, setHistory] = useState({ canUndo: false, entries: [] });
  const [notice, setNotice] = useState(null);

  const [deletingItem, setDeletingItem] = useState(null);
  const [isDeleting, setIsDeleting] = useState(false);
  const [isSaving, setIsSaving] = useState(false);

  const loadAll = async () => {
    setLoading(true);
    setError(null);
    try {
      const [bData, bCats, rData, rCats, dData, hData] = await Promise.all([
        fetchBeneficiaries(),
        fetchBeneficiaryCategories(),
        fetchResources(),
        fetchResourceCategories(),
        fetchDistributions(),
        fetchResourceCommandHistory(),
      ]);
      setBeneficiaries(bData);
      setBeneficiaryCategories(bCats);
      setResources(rData);
      setResourceCategories(rCats);
      setDistributions(dData);
      setHistory(hData);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const openAddBeneficiary = () => {
    setEditingBeneficiary({
      id: null,
      name: "",
      city: "",
      phone: "",
      phoneError: "",
      categoryId: beneficiaryCategories[0] ? String(beneficiaryCategories[0].id) : "",
      status: "Active",
    });
  };

  const openEditBeneficiary = (row) => {
    setEditingBeneficiary({
      id: row.id,
      name: row.name,
      city: row.city,
      phone: row.phone || "",
      phoneError: "",
      categoryId: row.categoryId ? String(row.categoryId) : "",
      status: row.status,
    });
  };

  const saveBeneficiary = async (e) => {
    e.preventDefault();
    const phoneCheck = validateOptionalPhone(editingBeneficiary.phone);
    if (!phoneCheck.valid) {
      setEditingBeneficiary({ ...editingBeneficiary, phoneError: phoneCheck.error });
      return;
    }
    setIsSaving(true);
    setError(null);
    try {
      const payload = {
        name: editingBeneficiary.name,
        city: editingBeneficiary.city,
        phone: phoneCheck.value,
        categoryId: editingBeneficiary.categoryId ? Number(editingBeneficiary.categoryId) : null,
        status: editingBeneficiary.status,
      };

      if (editingBeneficiary.id === null) {
        await createBeneficiary(payload);
      } else {
        await updateBeneficiary(editingBeneficiary.id, payload);
      }
      setEditingBeneficiary(null);
      await loadAll();
    } catch (err) {
      setError(err.message);
    } finally {
      setIsSaving(false);
    }
  };

  const openAddResource = () => {
    setEditingResource({
      id: null,
      name: "",
      description: "",
      categoryId: resourceCategories[0] ? String(resourceCategories[0].id) : "",
      quantityInStock: 0,
    });
  };

  const saveResource = async (e) => {
    e.preventDefault();
    setIsSaving(true);
    setError(null);
    setNotice(null);
    try {
      const payload = {
        name: editingResource.name,
        description: editingResource.description,
        categoryId: editingResource.categoryId ? Number(editingResource.categoryId) : null,
        quantityInStock: Number(editingResource.quantityInStock) || 0,
      };

      await createResource(payload);
      setEditingResource(null);
      await loadAll();
    } catch (err) {
      setError(err.message);
    } finally {
      setIsSaving(false);
    }
  };

  // ---------- Command Pattern actions (each becomes a command object on the backend) ----------

  const lowStock = resources.filter((r) => r.quantityInStock < LOW_STOCK);

  // Sends one command; on success closes the dialog, reloads and shows the message, else shows the error in the dialog.
  const runCommand = async (request, setModal, message) => {
    setIsSaving(true);
    try {
      const result = await request();
      setModal(null);
      await loadAll();
      setNotice(`${message(result)} You can undo this.`);
    } catch (err) {
      setModal((m) => m && { ...m, error: err.message });
    } finally {
      setIsSaving(false);
    }
  };

  const openDistributeModal = () =>
    setDistributeModal({
      beneficiaryId: String(beneficiaries[0]?.id ?? ""),
      resourceId: String(resources.find((r) => r.quantityInStock > 0)?.id ?? ""),
      quantity: 1,
    });

  const saveDistribution = (e) => {
    e.preventDefault();
    const { resourceId, beneficiaryId, quantity } = distributeModal;
    runCommand(
      () => distributeResource({ resourceId: Number(resourceId), beneficiaryId: Number(beneficiaryId), quantity: Number(quantity) }),
      setDistributeModal,
      (d) => `Distributed ${d.quantity} × ${d.resourceName} to ${d.beneficiaryName}.`
    );
  };

  // resource = null means "restock all low-stock resources" (one MacroCommand)
  const openRestock = (resource = null) => setRestockModal({ resource, quantity: 10 });

  const saveRestock = (e) => {
    e.preventDefault();
    const { resource } = restockModal;
    const qty = Number(restockModal.quantity);
    runCommand(
      () => (resource ? restockResource(resource.id, qty) : restockLowStockResources(qty, LOW_STOCK)),
      setRestockModal,
      () => (resource ? `Restocked ${qty} × ${resource.name}.` : `Restocked ${lowStock.length} low-stock resource(s) by ${qty} each (one macro command).`)
    );
  };

  const undoLastAction = async () => {
    setIsSaving(true);
    let failure = null;
    try {
      await undoLastResourceCommand();
    } catch (err) {
      failure = err.message;
    }
    await loadAll(); // refresh stock and the Undo button either way
    failure ? setError(failure) : setNotice(`Undone: ${history.undoDescription}`);
    setIsSaving(false);
  };

  const confirmDelete = async () => {
    if (!deletingItem) return;
    setIsDeleting(true);
    setError(null);
    try {
      if (deletingItem.type === "beneficiary") {
        await deleteBeneficiary(deletingItem.item.id);
      }
      setDeletingItem(null);
      await loadAll();
    } catch (err) {
      setError(err.message);
    } finally {
      setIsDeleting(false);
    }
  };

  const visibleBeneficiaries = beneficiaries.filter((b) =>
    `${b.name} ${b.city} ${b.phone || ""} ${b.categoryName || ""} ${b.status}`.toLowerCase().includes(query.toLowerCase())
  );

  const visibleResources = resources.filter((r) =>
    `${r.name} ${r.categoryName || ""} ${r.description || ""}`.toLowerCase().includes(query.toLowerCase())
  );

  const visibleDistributions = distributions.filter((d) =>
    `${d.beneficiaryName || ""} ${d.resourceName || ""} ${d.distributionDate || ""}`.toLowerCase().includes(query.toLowerCase())
  );

  const visibleHistory = history.entries.filter((h) =>
    `${h.action} ${h.commandType} ${h.description}`.toLowerCase().includes(query.toLowerCase())
  );

  const selectedResource = resources.find((r) => String(r.id) === String(distributeModal?.resourceId));

  return (
    <>
      <header className="page-head">
        <div>
          <h1>Beneficiaries & Resources</h1>
          <p>{beneficiaries.length} beneficiaries · {resources.length} resources · {distributions.length} distributions</p>
        </div>
        <div style={{ display: "flex", gap: "8px", flexWrap: "wrap", justifyContent: "flex-end" }}>
          <button className="btn" onClick={undoLastAction} disabled={!history.canUndo || isSaving}
            title={history.canUndo ? `Undo: ${history.undoDescription}` : "Nothing to undo"}>
            ↶ Undo Last Action
          </button>
          <button className="btn" onClick={openDistributeModal}>
            Distribute Resource
          </button>
          {activeTab === "resources" ? (
            <>
              <button className="btn" onClick={() => openRestock()}>Restock Low Stock</button>
              <button className="btn primary" onClick={openAddResource}>Add Resource</button>
            </>
          ) : activeTab === "beneficiaries" ? (
            <button className="btn primary" onClick={openAddBeneficiary}>Add Beneficiary</button>
          ) : null}
        </div>
      </header>

      {error && <p style={{ color: "var(--danger)", marginBottom: 12 }}>{error}</p>}
      {notice && !error && <p role="status" style={{ color: "#1f6b45", marginBottom: 12 }}>{notice}</p>}

      <div style={{ display: "flex", gap: "8px", flexWrap: "wrap", marginBottom: "16px", borderBottom: "1px solid var(--line)", paddingBottom: "8px" }}>
        {[
          ["beneficiaries", "Beneficiaries", beneficiaries],
          ["resources", "Resources", resources],
          ["distributions", "Resource Distributions", distributions],
          ["history", "Action History", history.entries],
        ].map(([key, label, list]) => (
          <button key={key} className={`btn ${activeTab === key ? "primary" : ""}`} onClick={() => { setActiveTab(key); setQuery(""); }}>
            {label} ({list.length})
          </button>
        ))}
      </div>

      <section className="panel">
        <div className="toolbar">
          <input
            type="search"
            placeholder={`Search ${activeTab === "history" ? "action history" : activeTab}...`}
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
        </div>

        <div className="table-wrap">
          {loading ? (
            <p className="empty">Loading…</p>
          ) : activeTab === "beneficiaries" ? (
            <>
              <table>
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>City</th>
                    <th>Phone</th>
                    <th>Category</th>
                    <th>Status</th>
                    <th className="actions">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {visibleBeneficiaries.map((row) => (
                    <tr key={row.id}>
                      <td><strong>{row.name}</strong></td>
                      <td>{row.city}</td>
                      <td>{row.phone || "—"}</td>
                      <td>{row.categoryName || "—"}</td>
                      <td><span className={pillClass(row.status)}>{row.status}</span></td>
                      <td className="actions">
                        <button className="btn small" onClick={() => openEditBeneficiary(row)}>Edit</button>
                        <button className="btn small danger" onClick={() => setDeletingItem({ type: "beneficiary", item: row })}>Delete</button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {visibleBeneficiaries.length === 0 && (
                <p className="empty">{beneficiaries.length === 0 ? "No beneficiaries yet." : "No matches."}</p>
              )}
            </>
          ) : activeTab === "resources" ? (
            <>
              <table>
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>Category</th>
                    <th>Description</th>
                    <th>In Stock</th>
                    <th className="actions">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {visibleResources.map((row) => (
                    <tr key={row.id}>
                      <td><strong>{row.name}</strong></td>
                      <td>{row.categoryName || "—"}</td>
                      <td>{row.description || "—"}</td>
                      <td>{stockPill(row.quantityInStock)}</td>
                      <td className="actions"><button className="btn small" onClick={() => openRestock(row)}>Restock</button></td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {visibleResources.length === 0 && (
                <p className="empty">{resources.length === 0 ? "No resources yet." : "No matches."}</p>
              )}
            </>
          ) : activeTab === "history" ? (
            <>
              <p className="form-hint" style={{ padding: "12px 16px 0" }}>
                {history.canUndo ? <>Next undo will reverse: <strong>{history.undoDescription}</strong></> : "Nothing to undo right now."}
              </p>
              <table>
                <thead>
                  <tr><th>Time</th><th>Action</th><th>Command</th><th>Description</th></tr>
                </thead>
                <tbody>
                  {visibleHistory.map((row) => (
                    <tr key={row.id}>
                      <td>{new Date(row.timestamp).toLocaleString()}</td>
                      <td><span className={row.action === "UNDONE" ? "pill warn" : "pill good"}>{row.action === "UNDONE" ? "Undone" : "Executed"}</span></td>
                      <td>{row.commandType}</td>
                      <td>{row.description}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {visibleHistory.length === 0 && <p className="empty">{history.entries.length === 0 ? "No actions yet." : "No matches."}</p>}
            </>
          ) : (
            <>
              <table>
                <thead>
                  <tr>
                    <th>Distribution Date</th>
                    <th>Beneficiary</th>
                    <th>Resource</th>
                    <th>Quantity</th>
                  </tr>
                </thead>
                <tbody>
                  {visibleDistributions.map((row) => (
                    <tr key={row.id}>
                      <td>{row.distributionDate}</td>
                      <td><strong>{row.beneficiaryName}</strong></td>
                      <td>{row.resourceName}</td>
                      <td>{row.quantity}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
              {visibleDistributions.length === 0 && (
                <p className="empty">{distributions.length === 0 ? "No distributions recorded yet." : "No matches."}</p>
              )}
            </>
          )}
        </div>
      </section>

      {editingBeneficiary && (
        <div className="overlay" onClick={() => setEditingBeneficiary(null)}>
          <form className="modal" role="dialog" aria-modal="true" onClick={(e) => e.stopPropagation()} onSubmit={saveBeneficiary}>
            <h2>{editingBeneficiary.id === null ? "Add Beneficiary" : "Edit Beneficiary"}</h2>

            <label>Name
              <input type="text" required autoFocus value={editingBeneficiary.name}
                onChange={(e) => setEditingBeneficiary({ ...editingBeneficiary, name: e.target.value })} />
            </label>

            <label>City
              <input type="text" required value={editingBeneficiary.city}
                onChange={(e) => setEditingBeneficiary({ ...editingBeneficiary, city: e.target.value })} />
            </label>

            <label>Phone (optional)
              <input type="tel" value={editingBeneficiary.phone}
                placeholder="e.g. +20 100 123 4567"
                onChange={(e) => setEditingBeneficiary({ ...editingBeneficiary, phone: e.target.value, phoneError: "" })} />
            </label>
            {editingBeneficiary.phoneError && (
              <p className="text-danger" role="alert" style={{ margin: 0, fontSize: "0.88rem" }}>
                {editingBeneficiary.phoneError}
              </p>
            )}

            <label>Category
              <select
                required
                value={editingBeneficiary.categoryId}
                onChange={(e) => setEditingBeneficiary({ ...editingBeneficiary, categoryId: e.target.value })}
              >
                <option value="">— Select Category —</option>
                {beneficiaryCategories.map((c) => (
                  <option key={c.id} value={c.id}>{c.name}</option>
                ))}
              </select>
            </label>

            <label>Status
              <select value={editingBeneficiary.status}
                onChange={(e) => setEditingBeneficiary({ ...editingBeneficiary, status: e.target.value })}>
                {["Active", "Waitlist"].map((s) => <option key={s}>{s}</option>)}
              </select>
            </label>

            <div className="modal-actions">
              <button type="button" className="btn" onClick={() => setEditingBeneficiary(null)}>Cancel</button>
              <button type="submit" className="btn primary" disabled={isSaving}>
                {isSaving ? "Saving…" : "Save"}
              </button>
            </div>
          </form>
        </div>
      )}

      {editingResource && (
        <div className="overlay" onClick={() => setEditingResource(null)}>
          <form className="modal" role="dialog" aria-modal="true" onClick={(e) => e.stopPropagation()} onSubmit={saveResource}>
            <h2>Add Resource</h2>

            <label>Name
              <input type="text" required autoFocus value={editingResource.name}
                onChange={(e) => setEditingResource({ ...editingResource, name: e.target.value })} />
            </label>

            <label>Category
              <select
                required
                value={editingResource.categoryId}
                onChange={(e) => setEditingResource({ ...editingResource, categoryId: e.target.value })}
              >
                <option value="">— Select Category —</option>
                {resourceCategories.map((c) => (
                  <option key={c.id} value={c.id}>{c.name}</option>
                ))}
              </select>
            </label>

            <label>Description
              <input type="text" value={editingResource.description}
                onChange={(e) => setEditingResource({ ...editingResource, description: e.target.value })} />
            </label>

            <label>Initial stock
              <input type="number" required min="0" value={editingResource.quantityInStock}
                onChange={(e) => setEditingResource({ ...editingResource, quantityInStock: e.target.value })} />
            </label>

            <div className="modal-actions">
              <button type="button" className="btn" onClick={() => setEditingResource(null)}>Cancel</button>
              <button type="submit" className="btn primary" disabled={isSaving}>
                {isSaving ? "Saving…" : "Save"}
              </button>
            </div>
          </form>
        </div>
      )}

      {distributeModal && (
        <div className="overlay" onClick={() => setDistributeModal(null)}>
          <form className="modal" role="dialog" aria-modal="true" onClick={(e) => e.stopPropagation()} onSubmit={saveDistribution}>
            <h2>Distribute Resource</h2>

            <label>Beneficiary
              <select required value={distributeModal.beneficiaryId}
                onChange={(e) => setDistributeModal({ ...distributeModal, beneficiaryId: e.target.value })}>
                <option value="">— Select Beneficiary —</option>
                {beneficiaries.map((b) => <option key={b.id} value={b.id}>{b.name}</option>)}
              </select>
            </label>

            <label>Resource
              <select required value={distributeModal.resourceId}
                onChange={(e) => setDistributeModal({ ...distributeModal, resourceId: e.target.value, error: null })}>
                <option value="">— Select Resource —</option>
                {resources.map((r) => (
                  <option key={r.id} value={r.id} disabled={r.quantityInStock <= 0}>
                    {r.name} ({r.quantityInStock > 0 ? `${r.quantityInStock} in stock` : "out of stock"})
                  </option>
                ))}
              </select>
            </label>

            <label>Quantity
              <input type="number" required min="1" max={selectedResource?.quantityInStock} value={distributeModal.quantity}
                onChange={(e) => setDistributeModal({ ...distributeModal, quantity: e.target.value, error: null })} />
            </label>
            {selectedResource && <p className="form-hint">Available: {selectedResource.quantityInStock}</p>}
            <ErrorLine message={distributeModal.error} />

            <div className="modal-actions">
              <button type="button" className="btn" onClick={() => setDistributeModal(null)}>Cancel</button>
              <button type="submit" className="btn primary" disabled={isSaving}>
                {isSaving ? "Distributing…" : "Confirm"}
              </button>
            </div>
          </form>
        </div>
      )}

      {restockModal && (
        <div className="overlay" onClick={() => setRestockModal(null)}>
          <form className="modal" role="dialog" aria-modal="true" onClick={(e) => e.stopPropagation()} onSubmit={saveRestock}>
            <h2>{restockModal.resource ? "Restock Resource" : "Restock Low Stock"}</h2>
            {restockModal.resource ? (
              <p className="form-hint"><strong>{restockModal.resource.name}</strong> — currently {restockModal.resource.quantityInStock} in stock</p>
            ) : (
              <>
                <p className="form-hint">
                  {lowStock.length ? `Restocked together as one macro command (one Undo reverses all):` : `No resources are below ${LOW_STOCK} units.`}
                </p>
                <ul style={{ margin: 0, paddingLeft: 20 }}>
                  {lowStock.map((r) => <li key={r.id}>{r.name} — {r.quantityInStock} in stock</li>)}
                </ul>
              </>
            )}

            <label>{restockModal.resource ? "Quantity to add" : "Quantity to add to each"}
              <input type="number" required min="1" autoFocus value={restockModal.quantity}
                onChange={(e) => setRestockModal({ ...restockModal, quantity: e.target.value, error: null })} />
            </label>
            <ErrorLine message={restockModal.error} />

            <div className="modal-actions">
              <button type="button" className="btn" onClick={() => setRestockModal(null)}>Cancel</button>
              <button type="submit" className="btn primary" disabled={isSaving || (!restockModal.resource && !lowStock.length)}>
                {isSaving ? "Restocking…" : "Restock"}
              </button>
            </div>
          </form>
        </div>
      )}

      <ConfirmModal
        isOpen={Boolean(deletingItem)}
        title="Delete Beneficiary?"
        message={deletingItem ? `Delete "${deletingItem.item.name}"? This cannot be undone.` : ""}
        confirmText="Delete"
        onConfirm={confirmDelete}
        onCancel={() => setDeletingItem(null)}
        loading={isDeleting}
      />
    </>
  );
}
