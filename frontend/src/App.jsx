import { useEffect, useState } from "react";
import "./App.css";

const API_ROOT = "http://localhost:8080/api";

async function apiRequest(url, options = {}) {
  const response = await fetch(url, {
    ...options,
    credentials: "include",
    headers: {
      ...(options.body ? { "Content-Type": "application/json" } : {}),
      ...options.headers,
    },
  });

  if (!response.ok) {
    const body = await response.text();
    let message = body;
    try {
      const parsed = JSON.parse(body);
      message = parsed.detail || parsed.message || body;
    } catch {
      // The response body may be plain text.
    }
    const error = new Error(message || `Request failed (${response.status})`);
    error.status = response.status;
    throw error;
  }

  if (response.status === 204) return null;
  return response.json();
}

function App() {
  const [user, setUser] = useState(null);
  const [booting, setBooting] = useState(true);
  const [authMode, setAuthMode] = useState("login");
  const [authForm, setAuthForm] = useState({
    name: "",
    email: "",
    mobileNumber: "",
    password: "",
    role: "EMPLOYEE",
  });
  const [authLoading, setAuthLoading] = useState(false);
  const [requests, setRequests] = useState([]);
  const [systemName, setSystemName] = useState("GitHub");
  const [reason, setReason] = useState("");
  const [rejectionReasons, setRejectionReasons] = useState({});
  const [history, setHistory] = useState({});
  const [message, setMessage] = useState("");
  const [loading, setLoading] = useState(false);

  async function loadRequests() {
    try {
      const data = await apiRequest(`${API_ROOT}/requests`);
      setRequests(data);
    } catch (error) {
      setMessage(error.message);
    }
  }

  useEffect(() => {
    let active = true;
    apiRequest(`${API_ROOT}/auth/me`)
      .then((currentUser) => {
        if (active) setUser(currentUser);
      })
      .catch((error) => {
        if (active) {
          setUser(null);
          if (error.status !== 401) {
            setMessage(`Cannot reach the VigilStack backend: ${error.message}`);
          }
        }
      })
      .finally(() => {
        if (active) setBooting(false);
      });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    if (!user) return undefined;
    loadRequests();
    const timer = setInterval(loadRequests, 5000);
    return () => clearInterval(timer);
  }, [user]);

  function updateAuthField(event) {
    const { name, value } = event.target;
    setAuthForm((current) => ({ ...current, [name]: value }));
  }

  async function submitAuth(event) {
    event.preventDefault();
    setAuthLoading(true);
    setMessage("");
    try {
      if (authMode === "register") {
        const result = await apiRequest(`${API_ROOT}/auth/register`, {
          method: "POST",
          body: JSON.stringify(authForm),
        });
        setAuthMode("login");
        setAuthForm((current) => ({ ...current, password: "" }));
        setMessage(result.message);
      } else {
        const signedInUser = await apiRequest(`${API_ROOT}/auth/login`, {
          method: "POST",
          body: JSON.stringify({
            name: authForm.name,
            email: authForm.email,
            password: authForm.password,
            role: authForm.role,
          }),
        });
        setUser(signedInUser);
        setAuthForm((current) => ({ ...current, password: "" }));
        setMessage("");
      }
    } catch (error) {
      setMessage(error.message);
    } finally {
      setAuthLoading(false);
    }
  }

  async function logout() {
    try {
      await apiRequest(`${API_ROOT}/auth/logout`, { method: "POST" });
      setUser(null);
      setRequests([]);
      setHistory({});
      setMessage("");
      setAuthMode("login");
      setAuthForm((current) => ({ ...current, password: "" }));
    } catch (error) {
      setMessage(error.message);
    }
  }

  async function submitRequest(event) {
    event.preventDefault();
    setLoading(true);
    setMessage("");
    try {
      await apiRequest(`${API_ROOT}/requests`, {
        method: "POST",
        body: JSON.stringify({ systemName, reason }),
      });
      setReason("");
      setMessage("Access request submitted successfully.");
      await loadRequests();
    } catch (error) {
      setMessage(error.message);
    } finally {
      setLoading(false);
    }
  }

  async function approveRequest(id) {
    try {
      await apiRequest(`${API_ROOT}/requests/${id}/approve`, {
        method: "POST",
        body: JSON.stringify({}),
      });
      setMessage("Request approved successfully.");
      await loadRequests();
    } catch (error) {
      setMessage(error.message);
    }
  }

  async function rejectRequest(id) {
    const rejectionReason = rejectionReasons[id];
    if (!rejectionReason?.trim()) {
      setMessage("Please enter a rejection reason.");
      return;
    }

    try {
      await apiRequest(`${API_ROOT}/requests/${id}/reject`, {
        method: "POST",
        body: JSON.stringify({ rejectionReason }),
      });
      setMessage("Request rejected successfully.");
      await loadRequests();
    } catch (error) {
      setMessage(error.message);
    }
  }

  async function viewHistory(id) {
    try {
      const data = await apiRequest(`${API_ROOT}/requests/${id}/history`);
      setHistory((previous) => ({ ...previous, [id]: data }));
    } catch (error) {
      setMessage(error.message);
    }
  }

  if (booting) {
    return <div className="auth-loading">Loading your secure workspace…</div>;
  }

  if (!user) {
    const isRegistering = authMode === "register";
    return (
      <div className="auth-shell">
        <aside className="auth-story">
          <div className="brand auth-brand">
            <div className="brand-mark">V</div>
            <div>
              <h1>VigilStack</h1>
              <span>ACCESS GOVERNANCE PORTAL</span>
            </div>
          </div>
          <div className="auth-story-copy">
            <p className="eyebrow">ACCESS WITH ACCOUNTABILITY</p>
            <h2>Every access decision, clearly recorded.</h2>
            <p>
              Request the tools you need, review decisions, and keep a transparent audit trail.
            </p>
            <div className="auth-feature-list">
              <div><span>01</span><p>Role-based employee and manager workspaces</p></div>
              <div><span>02</span><p>Reviewable history for every access request</p></div>
              <div><span>03</span><p>Decisions linked to the account that made them</p></div>
            </div>
          </div>
          <div className="auth-story-footer">VigilStack · Access governance</div>
        </aside>

        <main className="auth-main">
          <section className="auth-card">
            <div className="auth-card-heading">
              <p className="eyebrow">{isRegistering ? "CREATE YOUR ACCOUNT" : "WELCOME BACK"}</p>
              <h2>{isRegistering ? "Join VigilStack" : "Sign in to your account"}</h2>
              <p>
                {isRegistering
                  ? "Register with your work details to get started."
                  : "Enter your account details to continue to your workspace."}
              </p>
            </div>

            {message && (
              <div className="message auth-message" role="status">
                {message}
                <button onClick={() => setMessage("")} aria-label="Dismiss message">×</button>
              </div>
            )}

            <form className="auth-form" onSubmit={submitAuth}>
              <div className="field">
                <label htmlFor="auth-role">Account type</label>
                <select id="auth-role" name="role" value={authForm.role} onChange={updateAuthField}>
                  <option value="EMPLOYEE">Employee</option>
                  <option value="MANAGER">Manager</option>
                </select>
              </div>
              <div className="field">
                <label htmlFor="auth-name">Full name</label>
                <input
                  id="auth-name"
                  name="name"
                  autoComplete="name"
                  value={authForm.name}
                  onChange={updateAuthField}
                  placeholder="Your full name"
                  maxLength="120"
                  required
                />
              </div>
              <div className="field">
                <label htmlFor="auth-email">Email address</label>
                <input
                  id="auth-email"
                  name="email"
                  type="email"
                  autoComplete="email"
                  value={authForm.email}
                  onChange={updateAuthField}
                  placeholder="you@company.com"
                  maxLength="254"
                  required
                />
              </div>
              {isRegistering && (
                <div className="field">
                  <label htmlFor="auth-mobile">Mobile number</label>
                  <input
                    id="auth-mobile"
                    name="mobileNumber"
                    type="tel"
                    autoComplete="tel"
                    value={authForm.mobileNumber}
                    onChange={updateAuthField}
                    placeholder="+1 555 010 1234"
                    pattern="\+?[0-9 ]{7,24}"
                    required
                  />
                </div>
              )}
              <div className="field">
                <label htmlFor="auth-password">Password</label>
                <input
                  id="auth-password"
                  name="password"
                  type="password"
                  autoComplete={isRegistering ? "new-password" : "current-password"}
                  value={authForm.password}
                  onChange={updateAuthField}
                  placeholder={isRegistering ? "At least 8 characters" : "Enter your password"}
                  minLength={isRegistering ? 8 : undefined}
                  maxLength="72"
                  required
                />
                {isRegistering && <small className="field-hint">Use at least 8 characters.</small>}
              </div>
              <button className="primary-button auth-submit" type="submit" disabled={authLoading}>
                {authLoading
                  ? (isRegistering ? "Creating account…" : "Signing in…")
                  : (isRegistering ? "Create account →" : "Sign in →")}
              </button>
            </form>

            <div className="auth-switch">
              {isRegistering ? "Already have an account?" : "New to VigilStack?"}
              <button
                type="button"
                onClick={() => {
                  setAuthMode(isRegistering ? "login" : "register");
                  setMessage("");
                }}
              >
                {isRegistering ? "Sign in" : "Create account"}
              </button>
            </div>
            {isRegistering && authForm.role === "MANAGER" && (
              <p className="auth-demo-note">
                Demo note: manager self-registration is enabled for this assignment prototype.
                A production system should restrict manager accounts to an administrator invitation.
              </p>
            )}
          </section>
          <p className="auth-legal">Secure access · Account details are stored with protected passwords</p>
        </main>
      </div>
    );
  }

  const isEmployee = user.role === "EMPLOYEE";
  const pending = requests.filter((request) => request.status === "PENDING").length;
  const approved = requests.filter((request) => request.status === "APPROVED").length;
  const rejected = requests.filter((request) => request.status === "REJECTED").length;

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="brand">
          <div className="brand-mark">V</div>
          <div>
            <h1>VigilStack</h1>
            <span>ACCESS GOVERNANCE PORTAL</span>
          </div>
        </div>
        <div className="signed-in-user">
          <div className="signed-in-details">
            <strong>{user.name}</strong>
            <span>{user.role === "MANAGER" ? "Manager" : "Employee"} · {user.email}</span>
          </div>
          <button className="logout-button" onClick={logout}>Sign out</button>
        </div>
      </header>

      <main className="main-content">
        <section className="welcome">
          <div>
            <p className="eyebrow">ACCESS MANAGEMENT</p>
            <h2>{isEmployee ? "Request system access" : "Access review center"}</h2>
            <p>
              {isEmployee
                ? "Submit and track your system access requests."
                : "Review employee access requests and maintain the audit trail."}
            </p>
          </div>
          <div className="secure-label">● Signed in securely</div>
        </section>

        {message && (
          <div className="message" role="status">
            {message}
            <button onClick={() => setMessage("")} aria-label="Dismiss message">×</button>
          </div>
        )}

        <section className="stats-grid">
          <div className="stat-card">
            <span>{isEmployee ? "Your requests" : "Total requests"}</span>
            <strong>{requests.length}</strong>
            <small>{isEmployee ? "Requests submitted by you" : "All submitted requests"}</small>
          </div>
          <div className="stat-card">
            <span>Pending review</span>
            <strong>{pending}</strong>
            <small>Awaiting manager action</small>
          </div>
          <div className="stat-card">
            <span>Approved</span>
            <strong>{approved}</strong>
            <small>Access requests approved</small>
          </div>
          <div className="stat-card">
            <span>Rejected</span>
            <strong>{rejected}</strong>
            <small>Requests not approved</small>
          </div>
        </section>

        {isEmployee && (
          <section className="panel request-panel">
            <div className="panel-heading">
              <div>
                <p className="eyebrow">NEW SUBMISSION</p>
                <h3>Submit an access request</h3>
              </div>
              <span className="step-number">01</span>
            </div>

            <form onSubmit={submitRequest}>
              <div className="form-grid">
                <div className="field">
                  <label>Your account</label>
                  <input value={`${user.name} · ${user.email}`} readOnly />
                </div>
                <div className="field">
                  <label htmlFor="system-name">System</label>
                  <select
                    id="system-name"
                    value={systemName}
                    onChange={(event) => setSystemName(event.target.value)}
                  >
                    <option>GitHub</option>
                    <option>AWS</option>
                    <option>Slack</option>
                    <option>Google Workspace</option>
                  </select>
                </div>
              </div>

              <div className="field">
                <label htmlFor="request-reason">Business justification</label>
                <textarea
                  id="request-reason"
                  value={reason}
                  onChange={(event) => setReason(event.target.value)}
                  placeholder="Explain why you need access to this system..."
                  rows="4"
                  maxLength="1000"
                  required
                />
              </div>

              <button className="primary-button" type="submit" disabled={loading}>
                {loading ? "Submitting..." : "Submit access request →"}
              </button>
            </form>
          </section>
        )}

        {user.role === "MANAGER" && (
          <section className="panel manager-panel">
            <div className="panel-heading">
              <div>
                <p className="eyebrow">MANAGER WORKSPACE</p>
                <h3>Review and decision controls</h3>
              </div>
              <span className="step-number">02</span>
            </div>
            <p className="manager-identity">
              Decisions will be recorded under <strong>{user.name}</strong> ({user.email}).
            </p>
          </section>
        )}

        <section className="panel">
          <div className="panel-heading">
            <div>
              <p className="eyebrow">REQUEST REGISTER</p>
              <h3>{isEmployee ? "Your access requests" : "Access requests"}</h3>
            </div>
            <button className="refresh-button" onClick={loadRequests}>↻ Refresh</button>
          </div>

          {requests.length === 0 ? (
            <div className="empty-state">
              <div className="empty-icon">▤</div>
              <h4>No access requests yet</h4>
              <p>{isEmployee ? "Your submitted requests will appear here." : "Employee requests will appear here."}</p>
            </div>
          ) : (
            <div className="request-list">
              {requests.map((request) => (
                <article className="request-card" key={request.id}>
                  <div className="request-top">
                    <div>
                      <span className="request-id">REQUEST #{request.id}</span>
                      <h4>{request.systemName}</h4>
                      <p className="employee-name">{request.employeeName}</p>
                    </div>
                    <span className={`status ${request.status.toLowerCase()}`}>
                      {request.status.charAt(0) + request.status.slice(1).toLowerCase()}
                    </span>
                  </div>

                  <div className="request-reason">
                    <span>Business justification</span>
                    <p>{request.reason}</p>
                  </div>

                  {request.rejectionReason && (
                    <div className="rejection-note">
                      <strong>Rejection reason:</strong> {request.rejectionReason}
                    </div>
                  )}

                  {user.role === "MANAGER" && request.status === "PENDING" && (
                    <div className="manager-actions">
                      <textarea
                        rows="2"
                        aria-label={`Rejection reason for request ${request.id}`}
                        placeholder="Reason required if rejecting..."
                        value={rejectionReasons[request.id] || ""}
                        onChange={(event) =>
                          setRejectionReasons((previous) => ({
                            ...previous,
                            [request.id]: event.target.value,
                          }))
                        }
                      />
                      <div className="action-buttons">
                        <button className="approve-button" onClick={() => approveRequest(request.id)}>
                          ✓ Approve
                        </button>
                        <button className="reject-button" onClick={() => rejectRequest(request.id)}>
                          ✕ Reject
                        </button>
                      </div>
                    </div>
                  )}

                  <div className="request-footer">
                    <span>Submitted: {request.createdAt ? new Date(request.createdAt).toLocaleString() : "—"}</span>
                    <button className="history-button" onClick={() => viewHistory(request.id)}>
                      View audit history
                    </button>
                  </div>

                  {history[request.id] && (
                    <div className="history-list">
                      <strong>Audit history</strong>
                      {history[request.id].map((item) => (
                        <div className="history-item" key={item.id}>
                          <span className="history-dot" />
                          <div>
                            <b>{item.action}</b> · {item.performedBy}
                            <p>{item.details}</p>
                            <small>{item.actionTime ? new Date(item.actionTime).toLocaleString() : ""}</small>
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </article>
              ))}
            </div>
          )}
        </section>

        <footer className="footer">
          <span>VigilStack Access Governance</span>
          <span>Request tracking · Manager review · Audit history</span>
        </footer>
      </main>
    </div>
  );
}

export default App;
