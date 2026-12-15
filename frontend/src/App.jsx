import { useEffect, useRef, useState } from "react";
import { fetchStatus, fetchDonationTypes, fetchDonors, fetchCurrentUser } from "./api.js";
import { initialData } from "./data.js";
import { resources } from "./config.js";
import Sidebar from "./components/Sidebar.jsx";
import Overview from "./components/Overview.jsx";
import ResourcePage from "./components/ResourcePage.jsx";
import DonationPage from "./components/DonationPage.jsx";
import PaymentsPage from "./components/PaymentsPage.jsx";
import BeneficiaryPage from "./components/BeneficiaryPage.jsx";
import EventPage from "./components/EventPage.jsx";
import VolunteerPage from "./components/VolunteerPage.jsx";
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
  const [data, setData] = useState(initialData);
  const [backend, setBackend] = useState("checking");
  const [donationTypes, setDonationTypes] = useState([]);
  const [donors, setDonors] = useState([]);
  const [currentUser, setCurrentUser] = useState(null);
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
    setPage("overview");
    setBackend("checking");
  };

  const setRows = (key) => (rows) =>
    setData((current) => ({ ...current, [key]: rows }));

  // No token: require login or registration.
  if (!token) {
    return <AuthPage onAuthenticated={handleAuthenticated} />;
  }

  const isAdmin = currentUser?.role === "ADMIN";
  const adminOnlyPage = page === "volunteers" || page === "beneficiaries";
  const shownPage = adminOnlyPage && !isAdmin ? "overview" : page;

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
      />

      <main>
        <div className="app-account-bar">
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
        ) : page === "volunteers" ? (
          <VolunteerPage />
        ) : (
          <ResourcePage
            key={page}
            config={resources[page]}
            rows={data[page]}
            setRows={setRows(page)}
          />
        )}
      </main>
    </div>
  );
}
