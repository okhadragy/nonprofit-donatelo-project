import { useEffect, useState } from "react";
import {
  fetchVolunteerById,
  fetchVolunteerRoles,
  fetchVolunteerQualifications,
  fetchVolunteerAssignmentsByVolunteer,
  assignVolunteerRoles,
  assignVolunteerQualifications,
} from "../api.js";

const pillClass = (value) =>
  ["Active", "Confirmed", "Attended"].includes(value)
    ? "pill good"
    : ["PENDING", "Pending", "Waitlist", "Inactive"].includes(value)
    ? "pill warn"
    : "pill";

export default function VolunteerProfilePage({ currentUser }) {
  const [volunteer, setVolunteer] = useState(null);
  const [roles, setRoles] = useState([]);
  const [qualifications, setQualifications] = useState([]);
  const [assignments, setAssignments] = useState([]);
  const [selectedRoleIds, setSelectedRoleIds] = useState([]);
  const [selectedQualIds, setSelectedQualIds] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);
  const [successMessage, setSuccessMessage] = useState(null);

  const loadData = async () => {
    if (!currentUser?.id) return;
    setLoading(true);
    setError(null);
    try {
      const [vData, rData, qData, aData] = await Promise.all([
        fetchVolunteerById(currentUser.id),
        fetchVolunteerRoles(),
        fetchVolunteerQualifications(),
        fetchVolunteerAssignmentsByVolunteer(currentUser.id),
      ]);
      setVolunteer(vData);
      setRoles(rData);
      setQualifications(qData);
      setAssignments(aData);
      setSelectedRoleIds(vData.preferredRoleIds ? [...vData.preferredRoleIds] : []);
      setSelectedQualIds(vData.qualificationIds ? [...vData.qualificationIds] : []);
    } catch (err) {
      setError(err.message || "Failed to load volunteering profile");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [currentUser?.id]);

  const toggleRole = (roleId) => {
    setSelectedRoleIds((prev) =>
      prev.includes(roleId) ? prev.filter((id) => id !== roleId) : [...prev, roleId]
    );
  };

  const toggleQualification = (qualId) => {
    setSelectedQualIds((prev) =>
      prev.includes(qualId) ? prev.filter((id) => id !== qualId) : [...prev, qualId]
    );
  };

  const handleSavePreferences = async (e) => {
    e.preventDefault();
    if (!currentUser?.id) return;
    setSaving(true);
    setError(null);
    setSuccessMessage(null);
    try {
      const [, updated] = await Promise.all([
        assignVolunteerRoles(currentUser.id, selectedRoleIds),
        assignVolunteerQualifications(currentUser.id, selectedQualIds),
      ]);
      setVolunteer(updated);
      setSelectedRoleIds(updated.preferredRoleIds ? [...updated.preferredRoleIds] : selectedRoleIds);
      setSelectedQualIds(updated.qualificationIds ? [...updated.qualificationIds] : selectedQualIds);
      setSuccessMessage("Preferences saved.");
      setTimeout(() => setSuccessMessage(null), 3500);
    } catch (err) {
      setError(err.message || "Failed to save preferences");
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <header className="page-head">
        <div>
          <h1>My Volunteering</h1>
          <p>
            Choose your preferred roles and qualifications, and view your assigned events
          </p>
        </div>
        {volunteer && (
          <span className={pillClass(volunteer.status)}>{volunteer.status || "PENDING"}</span>
        )}
      </header>

      {error && (
        <div
          style={{
            background: "#fde8e8",
            color: "var(--danger)",
            padding: "10px 14px",
            borderRadius: "6px",
            marginBottom: "16px",
            fontSize: "0.9rem",
          }}
        >
          {error}
        </div>
      )}

      {successMessage && (
        <div
          style={{
            background: "#e1f2e9",
            color: "#1f6b45",
            padding: "10px 14px",
            borderRadius: "6px",
            marginBottom: "16px",
            fontSize: "0.9rem",
          }}
        >
          {successMessage}
        </div>
      )}

      {loading ? (
        <section className="panel" style={{ padding: "16px" }}>
          <p className="empty">Loading your volunteer profile…</p>
        </section>
      ) : (
        <>
          <section className="panel" style={{ padding: "16px", marginBottom: "16px" }}>
            <h2 style={{ marginTop: 0 }}>Preferred Roles & Qualifications</h2>
            <form onSubmit={handleSavePreferences}>
              <div style={{ marginBottom: "16px" }}>
                <div style={{ fontWeight: 600, fontSize: "0.9rem", marginBottom: "8px" }}>
                  Preferred Roles ({selectedRoleIds.length} selected)
                </div>
                {roles.length === 0 ? (
                  <p style={{ color: "var(--muted)", fontSize: "0.88rem", margin: 0 }}>
                    No roles have been created by an admin yet.
                  </p>
                ) : (
                  <div
                    style={{
                      display: "grid",
                      gridTemplateColumns: "repeat(auto-fill, minmax(220px, 1fr))",
                      gap: "8px",
                    }}
                  >
                    {roles.map((r) => {
                      const checked = selectedRoleIds.includes(r.id);
                      return (
                        <label
                          key={r.id}
                          style={{
                            display: "flex",
                            alignItems: "flex-start",
                            gap: "8px",
                            padding: "8px 10px",
                            borderRadius: "6px",
                            border: "1px solid var(--line)",
                            background: checked ? "#edf4fc" : "#fff",
                            cursor: "pointer",
                          }}
                        >
                          <input
                            type="checkbox"
                            checked={checked}
                            onChange={() => toggleRole(r.id)}
                          />
                          <span>
                            <strong>{r.name}</strong>
                            {r.description && (
                              <span
                                style={{
                                  display: "block",
                                  fontSize: "0.8rem",
                                  color: "var(--muted)",
                                }}
                              >
                                {r.description}
                              </span>
                            )}
                          </span>
                        </label>
                      );
                    })}
                  </div>
                )}
              </div>

              <div style={{ marginBottom: "16px" }}>
                <div style={{ fontWeight: 600, fontSize: "0.9rem", marginBottom: "8px" }}>
                  Qualifications ({selectedQualIds.length} selected)
                </div>
                {qualifications.length === 0 ? (
                  <p style={{ color: "var(--muted)", fontSize: "0.88rem", margin: 0 }}>
                    No qualifications have been created by an admin yet.
                  </p>
                ) : (
                  <div
                    style={{
                      display: "grid",
                      gridTemplateColumns: "repeat(auto-fill, minmax(220px, 1fr))",
                      gap: "8px",
                    }}
                  >
                    {qualifications.map((q) => {
                      const checked = selectedQualIds.includes(q.id);
                      return (
                        <label
                          key={q.id}
                          style={{
                            display: "flex",
                            alignItems: "flex-start",
                            gap: "8px",
                            padding: "8px 10px",
                            borderRadius: "6px",
                            border: "1px solid var(--line)",
                            background: checked ? "#f3e8fd" : "#fff",
                            cursor: "pointer",
                          }}
                        >
                          <input
                            type="checkbox"
                            checked={checked}
                            onChange={() => toggleQualification(q.id)}
                          />
                          <span>
                            <strong>{q.name}</strong>
                            {q.description && (
                              <span
                                style={{
                                  display: "block",
                                  fontSize: "0.8rem",
                                  color: "var(--muted)",
                                }}
                              >
                                {q.description}
                              </span>
                            )}
                          </span>
                        </label>
                      );
                    })}
                  </div>
                )}
              </div>

              <button type="submit" className="btn primary" disabled={saving}>
                {saving ? "Saving…" : "Save Preferences"}
              </button>
            </form>
          </section>

          <section className="panel">
            <div className="toolbar">
              <strong>My Event Assignments</strong>
            </div>
            <div className="table-wrap">
              {assignments.length === 0 ? (
                <p className="empty">You have not been assigned to any events yet.</p>
              ) : (
                <table>
                  <thead>
                    <tr>
                      <th>Event</th>
                      <th>Assigned Role</th>
                      <th>Hours Worked</th>
                    </tr>
                  </thead>
                  <tbody>
                    {assignments.map((a) => (
                      <tr key={a.id}>
                        <td>
                          <strong>{a.eventTitle || `Event #${a.eventId}`}</strong>
                        </td>
                        <td>
                          <span
                            className="pill"
                            style={{ background: "#edf4fc", color: "#185a9d" }}
                          >
                            {a.roleName || "Assigned"}
                          </span>
                        </td>
                        <td>{a.hoursWorked} hrs</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </section>
        </>
      )}
    </>
  );
}
