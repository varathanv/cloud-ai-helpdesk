// Global application functions and interactive scripting

document.addEventListener('DOMContentLoaded', () => {
    // Determine active page
    const pageId = document.body.dataset.page;
    
    if (pageId === 'login') {
        initLogin();
    } else if (pageId === 'register') {
        initRegister();
    } else if (pageId === 'dashboard') {
        initEmployeeDashboard();
    } else if (pageId === 'create-ticket') {
        initCreateTicket();
    } else if (pageId === 'admin') {
        initAdminDashboard();
    }
});

// Helper: Clear authentication cookie & redirect
function logout() {
    fetch('/api/auth/logout', { method: 'POST' })
        .then(() => {
            window.location.href = '/login';
        })
        .catch(err => {
            console.error('Logout failed', err);
            window.location.href = '/login';
        });
}

// ----------------------------------------------------
// LOGIN PAGE LOGIC
// ----------------------------------------------------
function initLogin() {
    const loginForm = document.getElementById('loginForm');
    const errorDiv = document.getElementById('errorMessage');
    
    if (!loginForm) return;

    loginForm.addEventListener('submit', (e) => {
        e.preventDefault();
        
        const username = document.getElementById('username').value;
        const password = document.getElementById('password').value;
        
        errorDiv.style.display = 'none';

        fetch('/api/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password })
        })
        .then(async (response) => {
            if (response.ok) {
                const data = await response.json();
                if (data.role === 'ADMIN') {
                    window.location.href = '/admin';
                } else {
                    window.location.href = '/dashboard';
                }
            } else {
                const text = await response.text();
                errorDiv.innerText = 'Invalid username or password';
                errorDiv.style.display = 'block';
            }
        })
        .catch(err => {
            console.error('Login error:', err);
            errorDiv.innerText = 'Network error. Please try again.';
            errorDiv.style.display = 'block';
        });
    });
}

// ----------------------------------------------------
// REGISTRATION PAGE LOGIC
// ----------------------------------------------------
function initRegister() {
    const registerForm = document.getElementById('registerForm');
    const errorDiv = document.getElementById('errorMessage');
    const successDiv = document.getElementById('successMessage');

    if (!registerForm) return;

    registerForm.addEventListener('submit', (e) => {
        e.preventDefault();
        
        const username = document.getElementById('username').value;
        const email = document.getElementById('email').value;
        const password = document.getElementById('password').value;
        const role = document.getElementById('role').value;
        
        errorDiv.style.display = 'none';
        successDiv.style.display = 'none';

        fetch('/api/auth/register', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, email, password, role })
        })
        .then(async (response) => {
            if (response.ok) {
                successDiv.innerText = 'Account created successfully! Redirecting...';
                successDiv.style.display = 'block';
                setTimeout(() => {
                    window.location.href = '/login';
                }, 2000);
            } else {
                const errText = await response.text();
                errorDiv.innerText = errText || 'Registration failed.';
                errorDiv.style.display = 'block';
            }
        })
        .catch(err => {
            console.error('Registration error:', err);
            errorDiv.innerText = 'Network error. Please check your credentials.';
            errorDiv.style.display = 'block';
        });
    });
}

// ----------------------------------------------------
// CREATE TICKET PAGE LOGIC
// ----------------------------------------------------
function initCreateTicket() {
    const descriptionArea = document.getElementById('description');
    const categorySelect = document.getElementById('category');
    const prioritySelect = document.getElementById('priority');
    const assignedTeamInput = document.getElementById('assignedTeam');
    const createTicketForm = document.getElementById('createTicketForm');
    
    const aiPreview = document.getElementById('aiPreview');
    const aiCategory = document.getElementById('aiCategory');
    const aiPriority = document.getElementById('aiPriority');
    const aiTeam = document.getElementById('aiTeam');
    const kbSolutionsList = document.getElementById('kbSolutionsList');
    
    if (!descriptionArea) return;

    let debounceTimer;
    
    descriptionArea.addEventListener('input', () => {
        clearTimeout(debounceTimer);
        debounceTimer = setTimeout(() => {
            const description = descriptionArea.value.trim();
            if (description.length > 5) {
                fetchAIAnalysis(description);
            } else {
                aiPreview.style.display = 'none';
            }
        }, 600); // 600ms debounce
    });

    function fetchAIAnalysis(description) {
        fetch('/api/tickets/analyze', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ description })
        })
        .then(res => res.json())
        .then(data => {
            // Display AI predicted outputs
            aiCategory.innerText = data.category;
            aiPriority.innerText = data.priority;
            aiTeam.innerText = data.assignedTeam;
            
            // Auto-select in form
            categorySelect.value = data.category;
            prioritySelect.value = data.priority;
            assignedTeamInput.value = data.assignedTeam;
            
            // Render suggested solutions
            kbSolutionsList.innerHTML = '';
            if (data.suggestedSolutions && data.suggestedSolutions.length > 0) {
                data.suggestedSolutions.forEach(sol => {
                    const box = document.createElement('div');
                    box.className = 'solution-box';
                    box.innerHTML = `
                        <h4>Suggested Solution for "${sol.problemKeyword}"</h4>
                        <p>${sol.solution}</p>
                        <div class="solution-actions">
                            <button type="button" class="btn btn-secondary btn-sm" onclick="acceptKbSolution('${sol.category}', '${sol.problemKeyword}')" style="padding: 6px 12px; font-size: 12px; width: auto;">Accept & Close Issue</button>
                        </div>
                    `;
                    kbSolutionsList.appendChild(box);
                });
            } else {
                const noSol = document.createElement('p');
                noSol.style.fontSize = '13px';
                noSol.style.color = 'var(--text-secondary)';
                noSol.innerText = 'No matching knowledge base article found. Proceeding with ticket filing.';
                kbSolutionsList.appendChild(noSol);
            }
            
            aiPreview.style.display = 'block';
        })
        .catch(err => console.error('AI Analysis failed:', err));
    }

    createTicketForm.addEventListener('submit', (e) => {
        e.preventDefault();
        
        const description = descriptionArea.value;
        const category = categorySelect.value;
        const priority = prioritySelect.value;
        const assignedTeam = assignedTeamInput.value || 'General Support Team';
        
        fetch('/api/tickets', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ description, category, priority, assignedTeam })
        })
        .then(response => {
            if (response.ok) {
                window.location.href = '/dashboard';
            } else {
                alert('Failed to raise ticket.');
            }
        })
        .catch(err => console.error('Error submitting ticket:', err));
    });
}

// Global hook to resolve an issue via KB directly without manual workflow
window.acceptKbSolution = function(category, keyword) {
    const descText = `Resolved using self-service KB solution for: "${keyword}"`;
    fetch('/api/tickets', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ 
            description: descText, 
            category: category, 
            priority: 'LOW', 
            status: 'RESOLVED',
            assignedTeam: 'Self Service Portal'
        })
    })
    .then(response => {
        if (response.ok) {
            alert('Issue resolved via Knowledge Base. No support ticket needed!');
            window.location.href = '/dashboard';
        } else {
            alert('Failed to update session.');
        }
    })
    .catch(err => console.error('Error resolving ticket:', err));
};

// ----------------------------------------------------
// EMPLOYEE DASHBOARD LOGIC
// ----------------------------------------------------
function initEmployeeDashboard() {
    const ticketsTableBody = document.getElementById('ticketsTableBody');
    if (!ticketsTableBody) return;

    fetch('/api/tickets')
        .then(res => res.json())
        .then(tickets => {
            ticketsTableBody.innerHTML = '';
            if (tickets.length === 0) {
                ticketsTableBody.innerHTML = `
                    <tr>
                        <td colspan="7" style="text-align: center; color: var(--text-secondary); padding: 30px;">
                            You have not submitted any support tickets yet. Click "Raise New Ticket" to begin.
                        </td>
                    </tr>
                `;
                return;
            }
            
            tickets.forEach(ticket => {
                const date = new Date(ticket.createdDate).toLocaleDateString(undefined, {
                    month: 'short', day: 'numeric', year: 'numeric', hour: '2-digit', minute: '2-digit'
                });
                
                const tr = document.createElement('tr');
                tr.innerHTML = `
                    <td style="font-weight: 600; color: var(--color-primary);">${ticket.ticketNumber}</td>
                    <td>${escapeHtml(ticket.category)}</td>
                    <td style="max-width: 250px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">${escapeHtml(ticket.description)}</td>
                    <td><span class="badge badge-${ticket.priority.toLowerCase()}">${ticket.priority}</span></td>
                    <td><span class="badge badge-${ticket.status.toLowerCase()}">${ticket.status.replace('_', ' ')}</span></td>
                    <td>${escapeHtml(ticket.assignedTeam || 'Unassigned')}</td>
                    <td>${date}</td>
                `;
                ticketsTableBody.appendChild(tr);
            });
        })
        .catch(err => console.error('Error loading employee tickets:', err));
}

// ----------------------------------------------------
// ADMIN DASHBOARD LOGIC
// ----------------------------------------------------
let activeEditTicketId = null;

function initAdminDashboard() {
    const adminTicketsBody = document.getElementById('adminTicketsBody');
    if (!adminTicketsBody) return;

    // Load metrics cards and ticket logs
    loadAdminData();
    
    // Set up Edit Modal triggers
    const editModal = document.getElementById('editModal');
    const editForm = document.getElementById('editForm');
    const modalClose = document.querySelector('.modal-close');
    
    if (modalClose) {
        modalClose.addEventListener('click', () => {
            editModal.classList.remove('active');
        });
    }

    if (editForm) {
        editForm.addEventListener('submit', (e) => {
            e.preventDefault();
            if (!activeEditTicketId) return;

            const status = document.getElementById('modalStatus').value;
            const assignedTeam = document.getElementById('modalTeam').value;

            fetch(`/api/tickets/${activeEditTicketId}`, {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ status, assignedTeam })
            })
            .then(res => {
                if (res.ok) {
                    editModal.classList.remove('active');
                    loadAdminData();
                } else {
                    alert('Failed to update ticket details.');
                }
            })
            .catch(err => console.error('Error updating ticket:', err));
        });
    }
}

function loadAdminData() {
    const adminTicketsBody = document.getElementById('adminTicketsBody');
    
    // Elements for metrics
    const totalTicketsEl = document.getElementById('totalTickets');
    const openTicketsEl = document.getElementById('openTickets');
    const resolvedTicketsEl = document.getElementById('resolvedTickets');
    const highPriorityTicketsEl = document.getElementById('highPriorityTickets');

    fetch('/api/tickets')
        .then(res => res.json())
        .then(tickets => {
            // Count metrics
            let total = tickets.length;
            let open = tickets.filter(t => t.status === 'OPEN').length;
            let resolved = tickets.filter(t => t.status === 'RESOLVED' || t.status === 'CLOSED').length;
            let high = tickets.filter(t => t.priority === 'HIGH').length;

            totalTicketsEl.innerText = total;
            openTicketsEl.innerText = open;
            resolvedTicketsEl.innerText = resolved;
            highPriorityTicketsEl.innerText = high;

            adminTicketsBody.innerHTML = '';
            if (tickets.length === 0) {
                adminTicketsBody.innerHTML = `
                    <tr>
                        <td colspan="8" style="text-align: center; color: var(--text-secondary); padding: 30px;">
                            No support tickets filed in the system.
                        </td>
                    </tr>
                `;
                return;
            }

            tickets.forEach(ticket => {
                const date = new Date(ticket.createdDate).toLocaleDateString(undefined, {
                    month: 'short', day: 'numeric', year: 'numeric'
                });

                const tr = document.createElement('tr');
                tr.innerHTML = `
                    <td style="font-weight: 600; color: var(--color-primary);">${ticket.ticketNumber}</td>
                    <td>${escapeHtml(ticket.username || 'user')}</td>
                    <td>${escapeHtml(ticket.category)}</td>
                    <td style="max-width: 200px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;" title="${escapeHtml(ticket.description)}">${escapeHtml(ticket.description)}</td>
                    <td><span class="badge badge-${ticket.priority.toLowerCase()}">${ticket.priority}</span></td>
                    <td><span class="badge badge-${ticket.status.toLowerCase()}">${ticket.status.replace('_', ' ')}</span></td>
                    <td>${escapeHtml(ticket.assignedTeam || 'Unassigned')}</td>
                    <td>${date}</td>
                    <td>
                        <div style="display: flex; gap: 8px;">
                            <button class="btn btn-secondary btn-sm" onclick="openEditModal(${ticket.id}, '${ticket.status}', '${ticket.assignedTeam || ''}')" style="padding: 4px 8px; font-size: 12px; width: auto;">Manage</button>
                            <button class="btn btn-danger btn-sm" onclick="deleteTicket(${ticket.id})" style="padding: 4px 8px; font-size: 12px; width: auto; background: rgba(239,68,68,0.1); border: 1px solid rgba(239,68,68,0.2); color: var(--color-danger); box-shadow: none;">Delete</button>
                        </div>
                    </td>
                `;
                adminTicketsBody.appendChild(tr);
            });
        })
        .catch(err => console.error('Error loading admin dashboard data:', err));
}

window.openEditModal = function(id, status, team) {
    activeEditTicketId = id;
    document.getElementById('modalStatus').value = status;
    document.getElementById('modalTeam').value = team || 'General Support Team';
    document.getElementById('editModal').classList.add('active');
};

window.deleteTicket = function(id) {
    if (!confirm('Are you sure you want to delete this ticket?')) return;
    
    fetch(`/api/tickets/${id}`, { method: 'DELETE' })
        .then(res => {
            if (res.ok) {
                loadAdminData();
            } else {
                alert('Failed to delete ticket.');
            }
        })
        .catch(err => console.error('Error deleting ticket:', err));
};

// Escape HTML utility
function escapeHtml(text) {
    if (!text) return '';
    const map = {
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#039;'
    };
    return text.toString().replace(/[&<>"']/g, function(m) { return map[m]; });
}
