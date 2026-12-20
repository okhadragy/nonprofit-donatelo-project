import { useEffect, useState } from "react";
import { resources } from "../config.js";
import { fetchEvents, fetchDonations, fetchBeneficiaries, fetchVolunteers } from "../api.js";

const adminOnlyPages = ["volunteers", "beneficiaries"];

export default function Overview({ data, onOpen, onUpdateData, isAdmin }) {
  const [liveData, setLiveData] = useState(data);
  const [loading, setLoading] = useState(false);
  const [lastUpdated, setLastUpdated] = useState(new Date());

  const refreshLiveDashboard = async () => {
    setLoading(true);
    try {
      const requests = [
        fetchEvents(),
        fetchDonations(),
        isAdmin ? fetchBeneficiaries() : Promise.resolve(null),
        isAdmin ? fetchVolunteers() : Promise.resolve(null),
      ];

      const [events, donations, beneficiaries, volunteers] = await Promise.allSettled(requests);

      const updates = {};
      if (events.status === "fulfilled" && events.value !== null) updates.events = events.value;
      if (donations.status === "fulfilled" && donations.value !== null) updates.donations = donations.value;
      if (beneficiaries.status === "fulfilled" && beneficiaries.value !== null) updates.beneficiaries = beneficiaries.value;
      if (volunteers.status === "fulfilled" && volunteers.value !== null) updates.volunteers = volunteers.value;

      setLiveData((prev) => ({ ...prev, ...updates }));
      if (onUpdateData) {
        onUpdateData((prev) => ({ ...prev, ...updates }));
      }
      setLastUpdated(new Date());
    } catch (e) {
      console.warn("Could not load live dashboard data:", e);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    refreshLiveDashboard();
  }, [isAdmin]);

  const current = liveData || data;

  return (
    <>
      <header className="page-head">
        <div>
          <h1>Overview Dashboard</h1>
          <p>
            Real-time live snapshot connected to backend services and database.
          </p>
        </div>
        <div style={{ display: "flex", gap: "0.5rem", alignItems: "center" }}>
          <span style={{ fontSize: "0.85rem", opacity: 0.75 }}>
            Synced: {lastUpdated.toLocaleTimeString()}
          </span>
          <button
            className="btn"
            onClick={refreshLiveDashboard}
            disabled={loading}
          >
            {loading ? "Syncing…" : "↻ Refresh"}
          </button>
        </div>
      </header>

      <section className="panel">
        <ul className="summary">
          {Object.entries(resources)
            .filter(([key]) => isAdmin || !adminOnlyPages.includes(key))
            .map(([key, config]) => {
            const rows = current[key] || [];
            return (
              <li key={key}>
                <div>
                  <strong>{config.label}</strong>
                  <span>{config.blurb(rows)}</span>
                </div>
                <button className="btn" onClick={() => onOpen(key)}>
                  Open {config.label}
                </button>
              </li>
            );
          })}
        </ul>
      </section>
    </>
  );
}
