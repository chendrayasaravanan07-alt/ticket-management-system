import { useState, useEffect } from "react";
import "./App.css";

function TicketCard(props) {
  const [resolutionNotes, setResolutionNotes] = useState("");
  return (
    <div className="ticket-card">
      <h3>{props.title}</h3>
      <p>Priority: {props.priority || "NOT ASSIGNED"}</p>
      <p className="ticket-status">Status: {props.status}</p>
      {props.userRole === "ADMIN" && (
        <>
          <select
            value={props.ticket.assignedAgent?.id || ""}
            onChange={(e) => props.onAssign(props.id, Number(e.target.value))}
            disabled={props.assigningTicketId === props.id}
          >
            <option value="">Select Agent</option>

            {props.agents.map((agent) => (
              <option key={agent.id} value={agent.id}>
                {agent.name}
              </option>
            ))}
          </select>

          {props.assigningTicketId === props.id && <span>Assigning...</span>}
        </>
      )}
      {props.userRole === "AGENT" && (
        <button
          onClick={() => props.onUpdateStatus(props.id)}
          disabled={props.updatingTicketId === props.id}
        >
          {props.updatingTicketId === props.id
            ? "Updating..."
            : "Update Status"}
        </button>
      )}

      {props.userRole === "AGENT" && props.status === "IN_PROGRESS" && (
        <div>
          <textarea
            placeholder="Enter resolution notes..."
            value={resolutionNotes}
            onChange={(e) => setResolutionNotes(e.target.value)}
          />

          <button
            onClick={async () => {
              const success = await props.onAddResolution(
                props.id,
                resolutionNotes,
              );

              if (success) {
                setResolutionNotes("");
              }
            }}
            disabled={props.savingResolutionId === props.id}
          >
            {props.savingResolutionId === props.id
              ? "Saving..."
              : "Save Resolution"}
          </button>
        </div>
      )}

      {(props.userRole === "ADMIN" ||
        (props.userRole === "USER" &&
          props.ticket.createdById === props.userId)) && (
        <button onClick={() => props.onEdit(props.ticket)}>Edit</button>
      )}
      {props.userRole === "ADMIN" && (
        <button
          onClick={() => props.onDelete(props.id)}
          disabled={props.deletingTicketId === props.id}
        >
          {props.deletingTicketId === props.id
            ? "Deleting..."
            : "Delete Ticket"}
        </button>
      )}
      <hr />
    </div>
  );
}

function SummaryCard(props) {
  return (
    <div className="summary-card">
      <h3>{props.title}</h3>
      <h2 className="summary-number">{props.count}</h2>
    </div>
  );
}
function App() {
  const [selectedStatus, setSelectedStatus] = useState("ALL");
  const [searchTerm, setSearchTerm] = useState("");
  const [currentPage, setCurrentPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const pageSize = 2;
  const [sortBy, setSortBy] = useState("createdAt");
  const [direction, setDirection] = useState("desc");
  const [newTitle, setNewTitle] = useState("");
  const [newDescription, setNewDescription] = useState("");
  const [newPriority, setNewPriority] = useState("MEDIUM");
  const [errors, setErrors] = useState({});
  const [editingTicket, setEditingTicket] = useState(null);
  const [user, setUser] = useState(null);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [token, setToken] = useState("");

  useEffect(() => {
    async function restoreSession() {
      const savedToken = localStorage.getItem("token");

      if (!savedToken) {
        return;
      }

      try {
        const response = await fetch("http://localhost:8080/api/auth/me", {
          method: "GET",
          headers: {
            Authorization: `Bearer ${savedToken}`,
          },
        });

        if (!response.ok) {
          localStorage.removeItem("token");
          localStorage.removeItem("user");
          setToken("");
          setUser(null);
          return;
        }

        const userData = await response.json();

        setToken(savedToken);
        setUser(userData);

        await handlePagination(0, searchTerm, selectedStatus, savedToken);

        if (userData.role === "ADMIN") {
          await getAgents(savedToken);
        }
      } catch (error) {
        console.log("Session restoration error:", error);
      }
    }

    restoreSession();
  }, []);

  const [isLoggingIn, setIsLoggingIn] = useState(false);
  const [loginError, setLoginError] = useState("");
  const [isSavingTicket, setIsSavingTicket] = useState(false);
  const [deletingTicketId, setDeletingTicketId] = useState(null);
  const [updatingTicketId, setUpdatingTicketId] = useState(null);
  const [savingResolutionId, setSavingResolutionId] = useState(null);
  const [assigningTicketId, setAssigningTicketId] = useState(null);
  async function getSummaryTickets(authToken = token) {
    try {
      const response = await fetch("http://localhost:8080/api/tickets", {
        method: "GET",
        headers: {
          Authorization: `Bearer ${authToken}`,
        },
      });

      if (!response.ok) {
        console.log("Summary fetch failed:", response.status);
        alert("Unable to load ticket summary. Please try again.");
        return;
      }

      const data = await response.json();
      setSummaryTickets(data);
    } catch (error) {
      console.log("Summary Fetch Error:", error);
      alert("Unable to connect while loading ticket summary.");
    }
  }

  async function handleSearch() {
    await handlePagination(0, searchTerm, selectedStatus);
  }

  async function handleFilter(status) {
    setSelectedStatus(status);

    await handlePagination(0, searchTerm, status);
  }

  async function handlePagination(
    page,
    title = searchTerm,
    status = selectedStatus,
    authToken = token,
  ) {
    if (!authToken) {
      alert("Please login first!");
      return;
    }

    try {
      const params = new URLSearchParams({
        page: String(page),
        size: String(pageSize),
        sortBy: sortBy,
        direction: direction,
      });

      // Add search only when the user entered text
      if (title.trim()) {
        params.append("title", title.trim());
      }

      // Add status only when a specific status is selected
      if (status !== "ALL") {
        params.append("status", status);
      }

      const response = await fetch(
        `http://localhost:8080/api/tickets/page?${params.toString()}`,
        {
          method: "GET",
          headers: {
            Authorization: `Bearer ${authToken}`,
          },
        },
      );

      if (!response.ok) {
        const data = await response.json().catch(() => null);

        if (response.status === 401) {
          alert("Session expired. Please login again.");
          handleLogout();
        } else if (response.status === 403) {
          alert("You don't have permission to view these tickets.");
        } else {
          alert(data?.message || "Unable to load tickets. Please try again.");
        }

        return;
      }

      const data = await response.json();

      setTickets(data.content);
      setCurrentPage(data.number);
      setTotalPages(data.totalPages);

      await getSummaryTickets(authToken); // Refresh summary cards after pagination
    } catch (error) {
      console.log("Pagination Error:", error);
      alert("Unable to connect to the server. Please try again.");
    }
  }

  async function getAgents(authToken = token) {
    try {
      const response = await fetch("http://localhost:8080/api/agents", {
        method: "GET",
        headers: {
          Authorization: `Bearer ${authToken}`,
        },
      });

      if (!response.ok) {
        console.log("Agent fetch error:", response.status);
        alert("Unable to load agents. Please try again.");
        return;
      }

      const data = await response.json();
      setAgents(data);
    } catch (error) {
      console.log("Get Agents Error:", error);
      alert("Unable to connect while loading agents.");
    }
  }

  async function handleAssignTicket(ticketId, agentId) {
    if (!token) {
      alert("Please login first!");
      return;
    }

    if (!agentId) {
      return;
    }
    setAssigningTicketId(ticketId); // Set the assigning ticket ID to show loading state

    try {
      const response = await fetch(
        `http://localhost:8080/api/tickets/${ticketId}/assign/${agentId}`,
        {
          method: "PUT",
          headers: {
            Authorization: `Bearer ${token}`,
          },
        },
      );

      const data = await response.json().catch(() => null);

      if (!response.ok) {
        if (response.status === 401) {
          alert("Session expired. Please login again.");
          handleLogout();
        } else if (response.status === 403) {
          alert("You are not allowed to assign agents.");
        } else if (response.status === 404) {
          alert("Ticket or agent not found.");
        } else {
          alert(data?.message || "Agent assignment failed. Please try again.");
        }
        return;
      }

      setTickets((previousTickets) =>
        previousTickets.map((ticket) =>
          ticket.id === ticketId ? data : ticket,
        ),
      );
      await handlePagination(0, searchTerm, selectedStatus); // Refresh pagination and summary cards

      alert("Agent assigned successfully!");
    } catch (error) {
      console.log("Assign Agent Error:", error);
      alert("Unable to connect to the server. Agent assignment failed.");
    } finally {
      setAssigningTicketId(null); // Reset the assigning ticket ID
    }
  }

  async function handleLogin(e) {
    e.preventDefault();
    setIsLoggingIn(true);

    try {
      const response = await fetch("http://localhost:8080/api/auth/login", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          email: email,
          password: password,
        }),
      });

      if (!response.ok) {
        setLoginError("Invalid email or password. Please try again.");
        return;
      }

      const data = await response.json();
      setLoginError(""); // Clear any previous login errors

      setToken(data.token);
      setUser(data.user);
      setEmail("");
      setPassword("");
      localStorage.setItem("token", data.token);
      localStorage.setItem("user", JSON.stringify(data.user));
      await handlePagination(0, searchTerm, selectedStatus, data.token); // Fetch tickets after login
      if (data.user.role === "ADMIN") {
        await getAgents(data.token);
      }
      console.log("Login successful!");
    } catch (error) {
      console.log("Login error:", error);
      setLoginError("Unable to connect to the server. Please try again.");
    } finally {
      setIsLoggingIn(false);
    }
  }

  async function handleAddResolutionNotes(ticketId, resolutionNotes) {
    if (!resolutionNotes.trim()) {
      alert("Please enter resolution notes!");
      return false;
    }
    setSavingResolutionId(ticketId); // Set the saving resolution ID to show loading state

    try {
      const response = await fetch(
        `http://localhost:8080/api/tickets/${ticketId}/resolution`,
        {
          method: "PATCH",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify({
            resolutionNotes: resolutionNotes,
          }),
        },
      );

      const data = await response.json().catch(() => null);

      if (!response.ok) {
        if (response.status === 401) {
          alert("Session expired. Please login again.");
          handleLogout();
        } else if (response.status === 403) {
          alert("You are not allowed to add resolution notes.");
        } else if (response.status === 404) {
          alert("Ticket not found.");
        } else if (response.status === 400) {
          alert(data?.message || "Please check your resolution notes.");
        } else {
          alert(data?.message || "Unable to save resolution notes.");
        }

        return false;
      }

      setTickets((previousTickets) =>
        previousTickets.map((ticket) =>
          ticket.id === ticketId ? data : ticket,
        ),
      );

      await handlePagination(0, searchTerm, selectedStatus);

      alert("Resolution notes saved successfully!");

      return true;
    } catch (error) {
      console.log("Resolution Notes Error:", error);
      alert("Unable to connect to backend.");
      return false;
    } finally {
      setSavingResolutionId(null); // Reset the saving resolution ID
    }
  }

  const [tickets, setTickets] = useState([]);
  const [agents, setAgents] = useState([]);
  const [summaryTickets, setSummaryTickets] = useState([]);
  const totalTickets = summaryTickets.length;

  const openTickets = summaryTickets.filter(
    (ticket) => ticket.status === "OPEN",
  ).length;

  const inProgressTickets = summaryTickets.filter(
    (ticket) => ticket.status === "IN_PROGRESS",
  ).length;

  const resolvedTickets = summaryTickets.filter(
    (ticket) => ticket.status === "RESOLVED",
  ).length;
  const filteredTickets = tickets;

  function validateTicketForm() {
    const newErrors = {};

    const title = newTitle.trim();
    const description = newDescription.trim();

    if (!title) {
      newErrors.title = "Ticket title is required.";
    } else if (title.length > 255) {
      newErrors.title = "Title cannot exceed 255 characters.";
    }

    if (!description) {
      newErrors.description = "Ticket description is required.";
    } else if (description.length > 2000) {
      newErrors.description = "Description cannot exceed 2000 characters.";
    }

    if (!["LOW", "MEDIUM", "HIGH"].includes(newPriority)) {
      newErrors.priority = "Please select a valid priority.";
    }

    setErrors(newErrors);

    return Object.keys(newErrors).length === 0;
  }

  async function handleAddTicket(e) {
    e.preventDefault();

    if (!token) {
      alert("Please login first!");
      return;
    }

    if (!validateTicketForm()) {
      return;
    }

    setIsSavingTicket(true);

    try {
      const isEditing = editingTicket !== null;

      const url = isEditing
        ? `http://localhost:8080/api/tickets/${editingTicket.id}`
        : "http://localhost:8080/api/tickets";

      const response = await fetch(url, {
        method: isEditing ? "PUT" : "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({
          title: newTitle.trim(),
          description: newDescription.trim(),
          priority: newPriority,
        }),
      });

      const data = await response.json().catch(() => null);

      if (!response.ok) {
        if (response.status === 401) {
          alert("Session expired. Please login again.");
          handleLogout();
        } else if (response.status === 403) {
          alert("You don't have permission to save this ticket.");
        } else if (response.status === 400) {
          alert(data?.message || "Please check the ticket details.");
        } else if (response.status === 404) {
          alert("Ticket not found.");
        } else {
          alert(data?.message || "Unable to save ticket. Please try again.");
        }
        return;
      }
      if (isEditing) {
        setTickets((previousTickets) =>
          previousTickets.map((ticket) =>
            ticket.id === editingTicket.id ? data : ticket,
          ),
        );
      } else {
        setTickets((previousTickets) => [...previousTickets, data]);
      }

      await handlePagination(0);

      setNewTitle("");
      setNewDescription("");
      setNewPriority("MEDIUM");
      setEditingTicket(null);
      setErrors({}); // Clear any previous errors

      alert(
        isEditing
          ? "Ticket updated successfully!"
          : "Ticket added successfully!",
      );
    } catch (error) {
      console.log("Add Ticket Error:", error);
      alert("Server connection failed. Please try again.");
    } finally {
      setIsSavingTicket(false);
    }
  }
  async function handleUpdateStatus(ticketId) {
    if (!token) {
      alert("Please login first!");
      return;
    }

    const ticket = tickets.find((item) => item.id === ticketId);

    if (!ticket) {
      alert("Ticket not found!");
      return;
    }

    let nextStatus;

    if (ticket.status === "OPEN") {
      nextStatus = "IN_PROGRESS";
    } else if (ticket.status === "IN_PROGRESS") {
      nextStatus = "RESOLVED";
    } else {
      alert("This ticket is already resolved!");
      return;
    }

    setUpdatingTicketId(ticketId);

    try {
      const response = await fetch(
        `http://localhost:8080/api/tickets/${ticketId}/status`,
        {
          method: "PATCH",
          headers: {
            "Content-Type": "application/json",
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify({
            status: nextStatus,
          }),
        },
      );

      const data = await response.json().catch(() => null);

      if (!response.ok) {
        if (response.status === 401) {
          alert("Session expired. Please login again.");
          handleLogout();
        } else if (response.status === 403) {
          alert("You are not allowed to update this ticket.");
        } else if (response.status === 404) {
          alert("Ticket not found.");
        } else if (response.status === 400) {
          alert(data?.message || "Invalid ticket status transition.");
        } else {
          alert(data?.message || "Unable to update ticket status.");
        }
        return;
      }

      setTickets((previousTickets) =>
        previousTickets.map((item) => (item.id === ticketId ? data : item)),
      );

      await handlePagination(0);

      alert(`Status successfully changed to ${data.status}`);
    } catch (error) {
      console.log("Update Status Error:", error);
      alert("Unable to connect to backend.");
    } finally {
      setUpdatingTicketId(null);
    }
  }
  async function handleDeleteTicket(ticketId) {
    if (!token) {
      alert("Please login first!");
      return;
    }

    const confirmDelete = window.confirm(
      "Are you sure you want to delete this ticket?",
    );

    if (!confirmDelete) {
      return;
    }
    setDeletingTicketId(ticketId); // Set the deleting ticket ID to show loading state

    try {
      const response = await fetch(
        `http://localhost:8080/api/tickets/${ticketId}`,
        {
          method: "DELETE",
          headers: {
            Authorization: `Bearer ${token}`,
          },
        },
      );

      if (!response.ok) {
        const data = await response.json().catch(() => null);

        if (response.status === 401) {
          alert("Session expired. Please login again.");
          handleLogout();
        } else if (response.status === 403) {
          alert("You don't have permission to delete this ticket.");
        } else if (response.status === 404) {
          alert("Ticket not found. It may have already been deleted.");
        } else {
          alert(data?.message || "Unable to delete ticket. Please try again.");
        }

        return;
      }

      // Remove from React only after backend confirms deletion
      setTickets((previousTickets) =>
        previousTickets.filter((ticket) => ticket.id !== ticketId),
      );
      // Refresh pagination and summary cards
      await handlePagination(0);

      alert("Ticket deleted successfully!");
    } catch (error) {
      console.log("Delete Ticket Error:", error);
      alert("Server connection failed. Unable to delete ticket.");
    } finally {
      setDeletingTicketId(null); // Reset the deleting ticket ID
    }
  }
  function handleLogout() {
    localStorage.removeItem("token");
    localStorage.removeItem("user");
    setToken("");
    setUser(null);
    setTickets([]);
    setAgents([]);
    setSummaryTickets([]);
    setEmail("");
    setPassword("");
    setNewTitle("");
    setNewDescription("");
    setNewPriority("MEDIUM");
    setEditingTicket(null);
    setCurrentPage(0);
    setTotalPages(0);
    setSearchTerm("");
    setSelectedStatus("ALL");
    setErrors({});
  }
  function handleEdit(ticket) {
    setEditingTicket(ticket);
    setNewTitle(ticket.title);
    setNewDescription(ticket.description);
    setNewPriority(ticket.priority || "MEDIUM");
    setErrors({});
  }

  return (
    <div>
      <h1>Ticket Management System</h1>
      {user && <button onClick={handleLogout}>Logout</button>}
      {!user && (
        <form onSubmit={handleLogin}>
          <h2>Login</h2>

          <input
            type="email"
            placeholder="Enter email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />

          <input
            type="password"
            placeholder="Enter password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
          {loginError && <p className="error-message">{loginError}</p>}

          <button type="submit" disabled={isLoggingIn}>
            {isLoggingIn ? "Logging in..." : "Login"}
          </button>
        </form>
      )}
      {user && (
        <form className="ticket-form" onSubmit={handleAddTicket} noValidate>
          <h2>Create New Ticket</h2>

          <input
            type="text"
            placeholder="Enter ticket title"
            value={newTitle}
            maxLength={255}
            onChange={(e) => {
              setNewTitle(e.target.value);
              setErrors((previous) => ({
                ...previous,
                title: "",
              }));
            }}
            required
          />

          {errors.title && <p className="error-message">{errors.title}</p>}

          <textarea
            placeholder="Enter ticket description"
            value={newDescription}
            maxLength={2000}
            onChange={(e) => {
              setNewDescription(e.target.value);
              setErrors((previous) => ({
                ...previous,
                description: "",
              }));
            }}
            required
          />

          {errors.description && (
            <p className="error-message">{errors.description}</p>
          )}

          <select
            value={newPriority}
            onChange={(e) => {
              setNewPriority(e.target.value);
              setErrors((previous) => ({
                ...previous,
                priority: "",
              }));
            }}
          >
            <option value="LOW">Low</option>
            <option value="MEDIUM">Medium</option>
            <option value="HIGH">High</option>
          </select>

          {errors.priority && (
            <p className="error-message">{errors.priority}</p>
          )}

          <button type="submit" disabled={isSavingTicket}>
            {isSavingTicket
              ? "Saving..."
              : editingTicket
                ? "Save Changes"
                : "Add Ticket"}
          </button>
        </form>
      )}
      {user && (
        <>
          <div className="summary-container">
            <SummaryCard title="Total Tickets" count={totalTickets} />
            <SummaryCard title="Open" count={openTickets} />
            <SummaryCard title="In Progress" count={inProgressTickets} />
            <SummaryCard title="Resolved" count={resolvedTickets} />
          </div>
          <div className="dashboard-toolbar">
            <button onClick={() => handlePagination(0)}>Get Tickets</button>
            <select value={sortBy} onChange={(e) => setSortBy(e.target.value)}>
              <option value="createdAt">Created Date</option>
              <option value="title">Title</option>
              <option value="status">Status</option>
              <option value="priority">Priority</option>
            </select>

            <select
              value={direction}
              onChange={(e) => setDirection(e.target.value)}
            >
              <option value="desc">Descending</option>
              <option value="asc">Ascending</option>
            </select>

            <button onClick={() => handlePagination(0)}>Apply Sorting</button>

            {user?.role === "ADMIN" && (
              <button onClick={() => getAgents()}>Get Agents</button>
            )}
            <input
              type="text"
              placeholder="Search tickets..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
            />
            <button onClick={handleSearch}>Search</button>
          </div>
          <div>
            <div className="filter-buttons">
              <button onClick={() => handleFilter("ALL")}>All</button>
              <button onClick={() => handleFilter("OPEN")}>Open</button>
              <button onClick={() => handleFilter("IN_PROGRESS")}>
                In Progress
              </button>
              <button onClick={() => handleFilter("RESOLVED")}>Resolved</button>
            </div>
          </div>
          <div className="pagination-container">
            <button
              onClick={() => handlePagination(currentPage - 1)}
              disabled={currentPage === 0}
            >
              Previous
            </button>

            <span>
              {totalPages === 0
                ? "No pages available"
                : `Page ${currentPage + 1} of ${totalPages}`}
            </span>

            <button
              onClick={() => handlePagination(currentPage + 1)}
              disabled={currentPage >= totalPages - 1}
            >
              Next
            </button>
          </div>
          <div className="ticket-container">
            {filteredTickets.map((ticket) => (
              <TicketCard
                key={ticket.id}
                id={ticket.id}
                ticket={ticket}
                agents={agents}
                title={ticket.title}
                priority={ticket.priority}
                status={ticket.status}
                userRole={user?.role}
                userId={user?.id}
                updatingTicketId={updatingTicketId}
                savingResolutionId={savingResolutionId}
                deletingTicketId={deletingTicketId}
                onUpdateStatus={handleUpdateStatus}
                onDelete={handleDeleteTicket}
                assigningTicketId={assigningTicketId}
                onEdit={handleEdit}
                onAddResolution={handleAddResolutionNotes}
                onAssign={handleAssignTicket}
              />
            ))}
          </div>
        </>
      )}
    </div>
  );
}

export default App;
