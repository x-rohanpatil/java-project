// Central API client and session management for InvoiceDesk

const TokenStore = {
  getToken() {
    return localStorage.getItem("invoicedesk_token");
  },
  getUser() {
    const raw = localStorage.getItem("invoicedesk_user");
    try {
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  },
  saveSession(authResponse) {
    localStorage.setItem("invoicedesk_token", authResponse.token);
    localStorage.setItem("invoicedesk_user", JSON.stringify(authResponse.user));
  },
  saveUser(user) {
    localStorage.setItem("invoicedesk_user", JSON.stringify(user));
  },
  clear() {
    localStorage.removeItem("invoicedesk_token");
    localStorage.removeItem("invoicedesk_user");
  }
};

function requireAuth() {
  const token = TokenStore.getToken();
  if (!token) {
    window.location.href = "/login.html";
    return false;
  }
  return true;
}

function showToast(message, isError = false) {
  let container = document.getElementById("toast-container");
  if (!container) {
    container = document.createElement("div");
    container.id = "toast-container";
    container.className = "toast-container";
    document.body.appendChild(container);
  }
  const toast = document.createElement("div");
  toast.className = "toast" + (isError ? " error" : "");
  toast.textContent = message;
  container.appendChild(toast);
  setTimeout(() => {
    toast.remove();
  }, 4200);
}

async function apiFetch(path, options = {}) {
  const token = TokenStore.getToken();
  const headers = Object.assign(
    { "Content-Type": "application/json" },
    options.headers || {}
  );
  if (token) {
    headers["Authorization"] = "Bearer " + token;
  }

  const response = await fetch(path, {
    ...options,
    headers
  });

  if (response.status === 401 && !path.startsWith("/api/auth/")) {
    TokenStore.clear();
    window.location.href = "/login.html";
    throw new Error("Session expired. Please sign in again.");
  }

  if (response.status === 204) {
    return null;
  }

  const contentType = response.headers.get("content-type") || "";
  if (contentType.includes("application/pdf")) {
    if (!response.ok) {
      throw new Error("Failed to download PDF");
    }
    return response.blob();
  }

  const data = contentType.includes("application/json")
    ? await response.json()
    : { message: await response.text() };

  if (!response.ok) {
    let msg = data.message || "Request failed";
    if (data.fieldErrors) {
      const firstKey = Object.keys(data.fieldErrors)[0];
      if (firstKey) {
        msg = data.fieldErrors[firstKey];
      }
    }
    throw new Error(msg);
  }

  return data;
}
