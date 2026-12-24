import { useEffect, useRef, useState } from "react";
import { fetchStatus, fetchDonationTypes, fetchDonors, fetchCurrentUser, updateCurrentUserPhone } from "./api.js";
import { validateOptionalPhone } from "./phoneValidation.js";
import { resources } from "./config.js";

const EMPTY_DATA = { donations: [], volunteers: [], events: [], beneficiaries: [] };
import Sidebar from "./components/Sidebar.jsx";
import Overview from "./components/Overview.jsx";
import ResourcePage from "./components/ResourcePage.jsx";
import DonationPage from "./components/DonationPage.jsx";
import PaymentsPage from "./components/PaymentsPage.jsx";
import BeneficiaryPage from "./components/BeneficiaryPage.jsx";
import EventPage from "./components/EventPage.jsx";
import VolunteerPage from "./components/VolunteerPage.jsx";
import VolunteerProfilePage from "./components/VolunteerProfilePage.jsx";
import ReportsPage from "./components/ReportsPage.jsx";
import AuthPage from "./components/AuthPage.jsx";
import Announcement from "./components/Announcement.jsx";
import { DonationSubject } from "./observers/DonationSubject.js";
import { DonationInSiteNotifier } from "./observers/DonationInSiteNotifier.js";
import { DonationSmsNotifier } from "./observers/DonationSmsNotifier.js";

export default function App() {
  const [token, setToken] = useState(
    () => localStorage.getItem("token")
  );
  const [page, setPage] = useState("overview");
  const [data, setData] = useState(EMPTY_DATA);
  const [backend, setBackend] = useState("checking");
  const [donationTypes, setDonationTypes] = useState([]);
  const [donors, setDonors] = useState([]);
  const [currentUser, setCurrentUser] = useState(null);
  const [phoneModal, setPhoneModal] = useState(null);
  const [paymentFilterId, setPaymentFilterId] = useState(null);
  const [notifications, setNotifications] = useState([]);
  const donationSubject = useRef(new DonationSubject()).current;

  useEffect(() => {
    const addNotification = (notification) => {
      setNotifications((current) => [
        ...current,
        { ...notification, id: `${Date.now()}-${notification.channel}` },
      ]);
    };
    const inSiteNotifier = new DonationInSiteNotifier(addNotification);
    const smsNotifier = new DonationSmsNotifier(addNotification);
    const removeInSiteNotifier = donationSubject.addObserver(inSiteNotifier);
    const removeSmsNotifier = donationSubject.addObserver(smsNotifier);

    return () => {
      removeInSiteNotifier();
      removeSmsNotifier();
    };
  }, [donationSubject]);

  const checkBackend = () => {
    setBackend((prev) => {
      const wasPreviouslyOffline = prev === "offline";

      fetchStatus()
        .then(() => {
          if (wasPreviouslyOffline) {
            // Backend restarted — in-memory DB was wiped, old token is stale
            handleLogout();
          } else {
            setBackend("online");
          }
        })
        .catch(() => setBackend("offline"));

      return "checking";
    });
  };

  useEffect(() => {
    if (token) {
      checkBackend();
    }
  }, [token]);

  useEffect(() => {
    if (!token) return;

    checkBackend();

    fetchCurrentUser()
      .then(setCurrentUser)
      .catch((error) => {
        console.error("Could not load current user:", error);
      });

    fetchDonationTypes()
      .then(setDonationTypes)
      .catch((error) => {
        console.error("Could not load donation types:", error);
      });

    fetchDonors()
      .then(setDonors)
      .catch((error) => {
        console.error("Could not load donors:", error);
      });
  }, [token]);

  const handleAuthenticated = (newToken) => {
    localStorage.setItem("token", newToken);
    setToken(newToken);
    setPage("overview");
  };

  const handleLogout = () => {
    localStorage.removeItem("token");
    setToken(null);
    setCurrentUser(null);
    setData(EMPTY_DATA);
    setPhoneModal(null);
    setPage("overview");
    setBackend("checking");
  };

  const openPhoneModal = () => {
    setPhoneModal({
      phone: currentUser?.phone || "",
      error: "",
      saving: false,
    });
  };

  const saveAccountPhone = async (e) => {
    e.preventDefault();
    if (!phoneModal) return;
    const phoneCheck = validateOptionalPhone(phoneModal.phone);
    if (!phoneCheck.valid) {
      setPhoneModal({ ...phoneModal, error: phoneCheck.error });
      return;
    }
    setPhoneModal({ ...phoneModal, error: "", saving: true });
    try {
      const updatedUser = await updateCurrentUserPhone(phoneCheck.value);
      setCurrentUser(updatedUser);
      setPhoneModal(null);
    } catch (err) {
      setPhoneModal({
        ...phoneModal,
        error: err.message || "Failed to update phone number.",
        saving: false,
      });
    }
  };

  const setRows = (key) => (rows) =>
    setData((current) => ({ ...current, [key]: rows }));

  // No token: require login or registration.
  if (!token) {
    return <AuthPage onAuthenticated={handleAuthenticated} />;
  }

  const isAdmin = currentUser?.role === "ADMIN";
  const isVolunteer = currentUser?.role === "VOLUNTEER";
  const blockedPage =
    (page === "beneficiaries" && !isAdmin) ||
    (page === "volunteers" && !isAdmin && !isVolunteer);
  const shownPage = blockedPage ? "overview" : page;

  return (
    <div className="app">
      <Announcement notifications={notifications} onDismiss={() => setNotifications([])} />
      <Sidebar
        page={page}
        onNavigate={(nextPage) => {
          setPaymentFilterId(null);
          setPage(nextPage);
        }}
        backend={backend}
        onRetry={checkBackend}
        isAdmin={currentUser?.role === "ADMIN"}
        isVolunteer={isVolunteer}
      />

      <main>
        <div className="app-account-bar">
          {currentUser && (
            <span className="app-account-user">
              {currentUser.name || currentUser.username}
              {currentUser.phone ? ` · ${currentUser.phone}` : " · No phone"}
            </span>
          )}
          <button type="button" onClick={openPhoneModal}>
            {currentUser?.phone ? "Edit phone" : "Add phone"}
          </button>
          <button type="button" onClick={handleLogout}>
            Log out
          </button>
        </div>

        {shownPage === "overview" ? (
          <Overview data={data} onOpen={setPage} onUpdateData={setData} isAdmin={isAdmin} />
        ) : page === "donations" ? (
          <DonationPage
            donors={donors}
            donationTypes={donationTypes}
            currentUser={currentUser}
            onDonationAdded={(donation) => donationSubject.notifyObservers(donation)}
            isAdmin={currentUser?.role === "ADMIN"}
            onOpenPayments={(donationId) => {
              setPaymentFilterId(donationId);
              setPage("payments");
            }}
          />
        ) : page === "payments" ? (
          <PaymentsPage initialDonationId={paymentFilterId} isAdmin={currentUser?.role === "ADMIN"} />
        ) : page === "beneficiaries" ? (
          <BeneficiaryPage />
        ) : page === "events" ? (
          <EventPage isAdmin={isAdmin} />
        ) : shownPage === "volunteers" ? (
          isAdmin ? <VolunteerPage /> : <VolunteerProfilePage currentUser={currentUser} />
        ) : page === "reports" ? (
          <ReportsPage isAdmin={currentUser?.role === "ADMIN"} />
        ) : (
          <ResourcePage
            key={page}
            config={resources[page]}
            rows={data[page]}
            setRows={setRows(page)}
          />
        )}
      </main>

      {phoneModal && (
        <div className="overlay" onClick={() => setPhoneModal(null)}>
          <form
            className="modal"
            role="dialog"
            aria-modal="true"
            onClick={(e) => e.stopPropagation()}
            onSubmit={saveAccountPhone}
          >
            <h2>Account Phone Number</h2>
            <p className="form-hint">Optional. Leave blank to remove your phone number.</p>
            <label>
              Phone number (optional)
              <input
                type="tel"
                autoFocus
                value={phoneModal.phone}
                onChange={(e) => setPhoneModal({ ...phoneModal, phone: e.target.value, error: "" })}
                placeholder="e.g. +20 100 123 4567"
                autoComplete="tel"
              />
            </label>
            {phoneModal.error && (
              <p className="text-danger" role="alert" style={{ margin: 0 }}>
                {phoneModal.error}
              </p>
            )}
            <div className="modal-actions">
              <button type="button" className="btn" onClick={() => setPhoneModal(null)}>
                Cancel
              </button>
              <button type="submit" className="btn primary" disabled={phoneModal.saving}>
                {phoneModal.saving ? "Saving…" : "Save"}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
