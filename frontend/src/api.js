const API_URL = "http://localhost:8080/api";


export async function authenticatedFetch(path, options = {}) {
  const token = localStorage.getItem("token");

  const response = await fetch(`${API_URL}${path}`, {
    ...options,
    headers: {
      ...options.headers,
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
  });

  if (response.status === 401) {
    localStorage.removeItem("token");
    window.location.reload();
    throw new Error("Your session has expired. Please log in again.");
  }

  return response;
}


export async function fetchDonationTypes() {
  const res = await authenticatedFetch(`/donation-types`);
  if (!res.ok) throw new Error(`Failed to fetch donation types`);
  return res.json();
}


export async function fetchStatus() {
  const res = await authenticatedFetch(`/status`);
  if (!res.ok) throw new Error(`Backend responded with ${res.status}`);
  return res.json();
}

async function authRequest(endpoint, body) {
  const response = await fetch(`${API_URL}/auth/${endpoint}`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
    },
    body: JSON.stringify(body),
  });

  const result = await response.json().catch(() => ({}));

  if (!response.ok) {
    throw new Error(
      result.message || result.error || "Authentication failed."
    );
  }

  return result;
}

export function login(credentials) {
  return authRequest("login", credentials);
}

export function register(user) {
  return authRequest("register", user);
}

// --- Donation CRUD ---

export async function fetchDonations() {
  const res = await authenticatedFetch(`/donations`);
  if (!res.ok) throw new Error(`Failed to fetch donations`);
  return res.json();
}

export async function createDonation(data) {
  const res = await authenticatedFetch(`/donations`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to create donation (${res.status})`);
  }
  return res.json();
}

export async function updateDonation(id, data) {
  const res = await authenticatedFetch(`/donations/${id}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to update donation (${res.status})`);
  }
  return res.json();
}

export async function deleteDonation(id) {
  const res = await authenticatedFetch(`/donations/${id}`, {
    method: "DELETE",
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to delete donation (${res.status})`);
  }
}

export async function deleteDonationPermanently(id) {
  const res = await authenticatedFetch(`/donations/${id}/permanent`, { method: "DELETE" });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to permanently delete donation (${res.status})`);
  }
}

export async function cancelDonation(id) {
  const res = await authenticatedFetch(`/donations/${id}/cancel`, { method: "POST" });
  const result = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(result.message || `Failed to cancel donation (${res.status})`);
  return result;
}

export async function processDonationPayment(id, data) {
  const res = await authenticatedFetch(`/donations/${id}/payments`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  const result = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(result.message || `Failed to process payment (${res.status})`);
  return result;
}

export async function confirmDonationReceipt(id) {
  const res = await authenticatedFetch(`/donations/${id}/payments/confirm-receipt`, {
    method: "POST",
  });
  const result = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(result.message || `Failed to confirm receipt (${res.status})`);
  return result;
}

export async function updatePayment(id, data) {
  const res = await authenticatedFetch(`/payments/${id}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  const result = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(result.message || `Failed to update payment (${res.status})`);
  return result;
}

export async function deletePayment(id) {
  const res = await authenticatedFetch(`/payments/${id}`, { method: "DELETE" });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to delete payment (${res.status})`);
  }
}

export async function fetchAllRefunds() {
  const res = await authenticatedFetch(`/refunds`);
  const result = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(result.message || `Failed to load refunds (${res.status})`);
  return result;
}

export async function startFullRefund(paymentId) {
  const res = await authenticatedFetch(`/payments/${paymentId}/refunds`, { method: "POST" });
  const result = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(result.message || `Failed to start refund (${res.status})`);
  return result;
}

export async function confirmRefund(refundId, data) {
  const res = await authenticatedFetch(`/refunds/${refundId}/confirm`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  const result = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(result.message || `Failed to confirm refund (${res.status})`);
  return result;
}

export async function fetchAllPayments() {
  const res = await authenticatedFetch(`/payments`);
  const result = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(result.message || `Failed to load payments (${res.status})`);
  return result;
}

export async function fetchDonationPayments(id) {
  const res = await authenticatedFetch(`/donations/${id}/payments`);
  const result = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(result.message || `Failed to load payment history (${res.status})`);
  return result;
}

export async function fetchCurrentUser() {
  const res = await authenticatedFetch(`/users/me`);
  const result = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(result.message || `Failed to load current user (${res.status})`);
  return result;
}

export async function updateCurrentUserPhone(phone) {
  const res = await authenticatedFetch(`/users/me`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ phone }),
  });
  const result = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(result.message || result.error || `Failed to update phone number (${res.status})`);
  return result;
}
export async function generateDonationDocument(id, type) {
  const res = await authenticatedFetch(
    `/donations/${id}/document?type=${encodeURIComponent(type)}`
  );
  const document = await res.text();

  if (!res.ok) {
    throw new Error(document || `Failed to generate ${type} document (${res.status})`);
  }

  return document;
}

// --- Donors ---

export async function fetchDonors() {
  const res = await authenticatedFetch(`/donors`);
  if (!res.ok) throw new Error(`Failed to fetch donors`);
  return res.json();
}


// --- Beneficiaries ---

export async function fetchBeneficiaries() {
  const res = await authenticatedFetch(`/beneficiaries`);
  if (!res.ok) throw new Error(`Failed to fetch beneficiaries`);
  return res.json();
}

export async function createBeneficiary(data) {
  const res = await authenticatedFetch(`/beneficiaries`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to create beneficiary (${res.status})`);
  }
  return res.json();
}

export async function updateBeneficiary(id, data) {
  const res = await authenticatedFetch(`/beneficiaries/${id}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to update beneficiary (${res.status})`);
  }
  return res.json();
}

export async function deleteBeneficiary(id) {
  const res = await authenticatedFetch(`/beneficiaries/${id}`, {
    method: "DELETE",
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to delete beneficiary (${res.status})`);
  }
}

export async function fetchBeneficiaryCategories() {
  const res = await authenticatedFetch(`/beneficiary-categories`);
  if (!res.ok) throw new Error(`Failed to fetch beneficiary categories`);
  return res.json();
}

// --- Resources & Inventory ---

export async function fetchResources() {
  const res = await authenticatedFetch(`/resources`);
  if (!res.ok) throw new Error(`Failed to fetch resources`);
  return res.json();
}

export async function createResource(data) {
  const res = await authenticatedFetch(`/resources`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to create resource (${res.status})`);
  }
  return res.json();
}

export async function fetchDistributions() {
  const res = await authenticatedFetch(`/resources/distributions`);
  if (!res.ok) throw new Error(`Failed to fetch distributions`);
  return res.json();
}

// --- Resource commands (Command Pattern): distribute, restock, macro restock, undo, history ---

async function postResourceCommand(path, body = {}) {
  const res = await authenticatedFetch(path, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.message || `Request failed (${res.status})`);
  return data;
}

export const distributeResource = (data) => postResourceCommand(`/resources/distribute`, data);
export const restockResource = (id, quantity) => postResourceCommand(`/resources/${id}/restock`, { quantity });
export const restockLowStockResources = (quantity, threshold) => postResourceCommand(`/resources/restock-low-stock`, { quantity, threshold });
export const undoLastResourceCommand = () => postResourceCommand(`/resources/commands/undo`);

export async function fetchResourceCommandHistory() {
  const res = await authenticatedFetch(`/resources/commands`);
  if (!res.ok) throw new Error(`Failed to fetch action history`);
  return res.json();
}

export async function fetchResourceCategories() {
  const res = await authenticatedFetch(`/resource-categories`);
  if (!res.ok) throw new Error(`Failed to fetch resource categories`);
  return res.json();
}


// --- Events ---

export async function fetchEvents() {
  const res = await authenticatedFetch(`/events`);
  if (!res.ok) throw new Error(`Failed to fetch events`);
  return res.json();
}

export async function createEvent(data) {
  const res = await authenticatedFetch(`/events`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to create event (${res.status})`);
  }
  return res.json();
}

export async function updateEvent(id, data) {
  const res = await authenticatedFetch(`/events/${id}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to update event (${res.status})`);
  }
  return res.json();
}

export async function deleteEvent(id) {
  const res = await authenticatedFetch(`/events/${id}`, {
    method: "DELETE",
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to delete event (${res.status})`);
  }
}

// Decorator Pattern & Event Communications
export async function fetchDecoratedEvent(id, options = {}) {
  const params = new URLSearchParams();
  if (options.fundraising) params.append("fundraising", "true");
  if (options.reminder) params.append("reminder", "true");
  if (options.followup) params.append("followup", "true");
  if (options.fundraisingGoal) params.append("fundraisingGoal", options.fundraisingGoal);
  if (options.donationAppeal) params.append("donationAppeal", options.donationAppeal);
  if (options.reminderAlert) params.append("reminderAlert", options.reminderAlert);
  if (options.surveyUrl) params.append("surveyUrl", options.surveyUrl);

  const query = params.toString() ? `?${params.toString()}` : "";
  const res = await authenticatedFetch(`/events/${id}/decorated${query}`);
  if (!res.ok) throw new Error("Failed to fetch decorated event");
  return res.json();
}

export async function sendEventCommunication(id, data = {}) {
  const res = await authenticatedFetch(`/events/${id}/communications`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to send communication (${res.status})`);
  }
  return res.json();
}

export async function sendEventReminder(id, data = {}) {
  const res = await authenticatedFetch(`/events/${id}/send-reminder`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to send reminder (${res.status})`);
  }
  return res.json();
}

// Saves which decorators are enabled for an event so they are restored on reopen.
export async function saveEventDecorators(id, settings) {
  const res = await authenticatedFetch(`/events/${id}/decorators`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(settings),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to save decorators (${res.status})`);
  }
  return res.json();
}

// All users in the database (used by the registration attendee drop-down).
export async function fetchUsers() {
  const res = await authenticatedFetch(`/users`);
  if (!res.ok) throw new Error("Failed to fetch users");
  return res.json();
}

// --- Event Categories ---

export async function fetchEventCategories() {
  const res = await authenticatedFetch(`/event-categories`);
  if (!res.ok) throw new Error(`Failed to fetch event categories`);
  return res.json();
}

export async function createEventCategory(data) {
  const res = await authenticatedFetch(`/event-categories`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to create event category (${res.status})`);
  }
  return res.json();
}

export async function updateEventCategory(id, data) {
  const res = await authenticatedFetch(`/event-categories/${id}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to update event category (${res.status})`);
  }
  return res.json();
}

export async function deleteEventCategory(id) {
  const res = await authenticatedFetch(`/event-categories/${id}`, {
    method: "DELETE",
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to delete event category (${res.status})`);
  }
}

// --- Tickets ---

export async function fetchTickets(eventId) {
  const path = eventId ? `/tickets?eventId=${eventId}` : `/tickets`;
  const res = await authenticatedFetch(path);
  if (!res.ok) throw new Error(`Failed to fetch tickets`);
  return res.json();
}

export async function createTicket(data) {
  const res = await authenticatedFetch(`/tickets`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to create ticket (${res.status})`);
  }
  return res.json();
}

export async function updateTicket(id, data) {
  const res = await authenticatedFetch(`/tickets/${id}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to update ticket (${res.status})`);
  }
  return res.json();
}

export async function deleteTicket(id) {
  const res = await authenticatedFetch(`/tickets/${id}`, {
    method: "DELETE",
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to delete ticket (${res.status})`);
  }
}

// --- Event Registrations ---

export async function fetchEventRegistrations(eventId) {
  const path = eventId ? `/event-registrations?eventId=${eventId}` : `/event-registrations`;
  const res = await authenticatedFetch(path);
  if (!res.ok) throw new Error(`Failed to fetch registrations`);
  return res.json();
}

export async function createEventRegistration(data) {
  const res = await authenticatedFetch(`/event-registrations`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to create registration (${res.status})`);
  }
  return res.json();
}

export async function updateEventRegistration(id, data) {
  const res = await authenticatedFetch(`/event-registrations/${id}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to update registration (${res.status})`);
  }
  return res.json();
}

export async function deleteEventRegistration(id) {
  const res = await authenticatedFetch(`/event-registrations/${id}`, {
    method: "DELETE",
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to delete registration (${res.status})`);
  }
}

export async function confirmEventRegistration(id) {
  const res = await authenticatedFetch(`/event-registrations/${id}/confirm`, {
    method: "POST",
  });
  const result = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(result.message || `Failed to confirm registration (${res.status})`);
  }
  return result;
}

export async function cancelEventRegistration(id) {
  const res = await authenticatedFetch(`/event-registrations/${id}/cancel`, {
    method: "POST",
  });
  const result = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(result.message || `Failed to cancel registration (${res.status})`);
  }
  return result;
}


// --- Volunteers ---

export async function fetchVolunteers(options = {}) {
  const params = new URLSearchParams();
  if (options.roleIds && options.roleIds.length > 0) {
    params.append("roleIds", options.roleIds.join(","));
  }
  if (options.qualificationIds && options.qualificationIds.length > 0) {
    params.append("qualificationIds", options.qualificationIds.join(","));
  }
  const query = params.toString() ? `?${params.toString()}` : "";
  const res = await authenticatedFetch(`/volunteers${query}`);
  if (!res.ok) throw new Error("Failed to fetch volunteers");
  return res.json();
}

export async function fetchVolunteerById(id) {
  const res = await authenticatedFetch(`/volunteers/${id}`);
  if (!res.ok) throw new Error("Failed to fetch volunteer");
  return res.json();
}

export async function updateVolunteer(id, data) {
  const res = await authenticatedFetch(`/volunteers/${id}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to update volunteer (${res.status})`);
  }
  return res.json();
}

export async function deleteVolunteer(id) {
  const res = await authenticatedFetch(`/volunteers/${id}`, {
    method: "DELETE",
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to delete volunteer (${res.status})`);
  }
}

export async function fetchVolunteerRoles() {
  const res = await authenticatedFetch(`/volunteers/roles`);
  if (!res.ok) throw new Error("Failed to fetch volunteer roles");
  return res.json();
}

export async function createVolunteerRole(data) {
  const res = await authenticatedFetch(`/volunteers/roles`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to create role (${res.status})`);
  }
  return res.json();
}

export async function fetchVolunteerQualifications() {
  const res = await authenticatedFetch(`/volunteers/qualifications`);
  if (!res.ok) throw new Error("Failed to fetch volunteer qualifications");
  return res.json();
}

export async function createVolunteerQualification(data) {
  const res = await authenticatedFetch(`/volunteers/qualifications`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to create qualification (${res.status})`);
  }
  return res.json();
}

export async function assignVolunteerRoles(id, roleIds) {
  const res = await authenticatedFetch(`/volunteers/${id}/roles`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(roleIds),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to assign roles (${res.status})`);
  }
  return res.json();
}

export async function assignVolunteerQualifications(id, qualificationIds) {
  const res = await authenticatedFetch(`/volunteers/${id}/qualifications`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(qualificationIds),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to assign qualifications (${res.status})`);
  }
  return res.json();
}

// --- Volunteer Assignments ---

export async function fetchVolunteerAssignmentsByEvent(eventId) {
  const res = await authenticatedFetch(`/volunteer-assignments/event/${eventId}`);
  if (!res.ok) throw new Error(`Failed to fetch event volunteer assignments`);
  return res.json();
}

export async function fetchRolesForEvent(eventId) {
  const res = await authenticatedFetch(`/volunteer-assignments/event/${eventId}/roles`);
  if (!res.ok) throw new Error(`Failed to fetch roles for event`);
  return res.json();
}

export async function fetchQualificationsForEvent(eventId) {
  const res = await authenticatedFetch(`/volunteer-assignments/event/${eventId}/qualifications`);
  if (!res.ok) throw new Error(`Failed to fetch qualifications for event`);
  return res.json();
}

export async function fetchVolunteerAssignmentsByVolunteer(volunteerId) {
  const res = await authenticatedFetch(`/volunteer-assignments/volunteer/${volunteerId}`);
  if (!res.ok) throw new Error(`Failed to fetch assignments for volunteer`);
  return res.json();
}

export async function createVolunteerAssignment(data) {
  const res = await authenticatedFetch(`/volunteer-assignments`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to create volunteer assignment (${res.status})`);
  }
  return res.json();
}

export async function updateVolunteerAssignment(id, data) {
  const res = await authenticatedFetch(`/volunteer-assignments/${id}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to update volunteer assignment (${res.status})`);
  }
  return res.json();
}

export async function deleteVolunteerAssignment(id) {
  const res = await authenticatedFetch(`/volunteer-assignments/${id}`, {
    method: "DELETE",
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to delete volunteer assignment (${res.status})`);
  }
}

export async function registerForEvent(data) {
  const res = await authenticatedFetch(`/event-registrations/register`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(data),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Failed to register for event (${res.status})`);
  }
  return res.json();
}

export async function fetchEventRegistrationOverview(eventId) {
  const res = await authenticatedFetch(`/event-registrations/overview/${eventId}`);
  if (!res.ok) throw new Error(`Failed to fetch event registration overview`);
  return res.json();
}

// --- Admin Reports (Virtual Proxy) ---

export async function fetchAdminReports() {
  const res = await authenticatedFetch(`/reports`);
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || err.error || `Failed to load reports (${res.status})`);
  }
  return res.json();
}

export async function fetchAdminReport(id) {
  const res = await authenticatedFetch(`/reports/${encodeURIComponent(id)}`);
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || err.error || `Failed to load report (${res.status})`);
  }
  return res.json();
}

export async function refreshAdminReport(id) {
  const res = await authenticatedFetch(`/reports/${encodeURIComponent(id)}/refresh`, {
    method: "POST",
  });
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || err.error || `Failed to refresh report (${res.status})`);
  }
  return res.json();
}
