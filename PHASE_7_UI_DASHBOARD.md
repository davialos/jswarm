# PHASE 7: CHAT-STYLE DASHBOARD UI

**Objective**: Real-time frontend dashboard with agent status + logs + human review modal  
**Estimated Time**: 5–7 days  
**Depends On**: Phases 1–6  
**Status**: ⬜ NOT STARTED

---

## ✅ CHECKLIST

- [ ] Create `index.html` — main dashboard layout
- [ ] Create `styles.css` — responsive styling
- [ ] Create `app.js` — EventSource client + DOM logic
- [ ] Implement query input form
- [ ] Implement agent status panel (real-time)
- [ ] Implement real-time log viewer (chat-style)
- [ ] Implement human review modal
- [ ] Test in browser
- [ ] Manual E2E testing

---

## 💻 FRONTEND IMPLEMENTATION

### **index.html**

**File**: `src/main/resources/static/index.html`

```html
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Swarm-of-Swarms Research Dashboard</title>
    <link rel="stylesheet" href="styles.css">
</head>
<body>
    <div class="container">
        <header>
            <h1>🐝 Swarm-of-Swarms Research Engine</h1>
            <p>Deep research with adversarial verification</p>
        </header>

        <main>
            <!-- Query Section -->
            <section class="query-section">
                <div class="query-input-group">
                    <input 
                        type="text" 
                        id="queryInput" 
                        placeholder="Enter your research query..." 
                        class="query-input"
                    >
                    <button id="startBtn" class="btn-start">Start Research</button>
                </div>
                <div id="queryStatus" class="query-status">Ready</div>
            </section>

            <!-- Dashboard Grid -->
            <div class="dashboard-grid">
                <!-- Agent Status Panel -->
                <section class="agent-panel">
                    <h2>Agent Status</h2>
                    <div id="agentContainer" class="agent-container">
                        <!-- Agent cards populated here -->
                    </div>
                </section>

                <!-- Real-time Log -->
                <section class="log-panel">
                    <h2>Real-time Log</h2>
                    <div id="logContainer" class="log-container">
                        <!-- Log entries populated here -->
                    </div>
                </section>
            </div>
        </main>

        <!-- Human Review Modal (hidden by default) -->
        <div id="humanReviewModal" class="modal hidden">
            <div class="modal-content">
                <h2>Human Review Required</h2>
                <div id="reviewDetails" class="review-details">
                    <!-- Challenge details populated here -->
                </div>
                <div class="modal-buttons">
                    <button id="approveBtn" class="btn btn-approve">Approve</button>
                    <button id="retryBtn" class="btn btn-retry">Retry with Feedback</button>
                    <button id="rejectBtn" class="btn btn-reject">Reject</button>
                </div>
                <textarea id="reviewNotes" placeholder="Add notes (optional)" class="review-notes"></textarea>
            </div>
        </div>
    </div>

    <script src="app.js"></script>
</body>
</html>
```

### **styles.css**

**File**: `src/main/resources/static/styles.css`

```css
* {
    margin: 0;
    padding: 0;
    box-sizing: border-box;
}

body {
    font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    color: #333;
    min-height: 100vh;
    padding: 20px;
}

.container {
    max-width: 1400px;
    margin: 0 auto;
}

header {
    background: white;
    padding: 30px;
    border-radius: 8px;
    box-shadow: 0 2px 10px rgba(0,0,0,0.1);
    margin-bottom: 30px;
    text-align: center;
}

header h1 {
    font-size: 2.5em;
    color: #667eea;
    margin-bottom: 5px;
}

header p {
    color: #666;
    font-size: 1.1em;
}

/* Query Section */
.query-section {
    background: white;
    padding: 20px;
    border-radius: 8px;
    box-shadow: 0 2px 10px rgba(0,0,0,0.1);
    margin-bottom: 30px;
}

.query-input-group {
    display: flex;
    gap: 10px;
    margin-bottom: 15px;
}

.query-input {
    flex: 1;
    padding: 12px 15px;
    border: 2px solid #ddd;
    border-radius: 6px;
    font-size: 1em;
    transition: all 0.3s;
}

.query-input:focus {
    outline: none;
    border-color: #667eea;
    box-shadow: 0 0 0 3px rgba(102, 126, 234, 0.1);
}

.btn-start {
    padding: 12px 30px;
    background: #667eea;
    color: white;
    border: none;
    border-radius: 6px;
    font-size: 1em;
    cursor: pointer;
    transition: all 0.3s;
}

.btn-start:hover {
    background: #5568d3;
    transform: translateY(-2px);
    box-shadow: 0 5px 15px rgba(102, 126, 234, 0.4);
}

.query-status {
    padding: 10px 15px;
    background: #f0f0f0;
    border-radius: 6px;
    color: #666;
    font-size: 0.9em;
}

/* Dashboard Grid */
.dashboard-grid {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 20px;
    margin-bottom: 30px;
}

.agent-panel, .log-panel {
    background: white;
    border-radius: 8px;
    box-shadow: 0 2px 10px rgba(0,0,0,0.1);
    padding: 20px;
}

.agent-panel h2, .log-panel h2 {
    margin-bottom: 15px;
    color: #333;
    font-size: 1.3em;
}

/* Agent Cards */
.agent-container {
    display: flex;
    flex-direction: column;
    gap: 10px;
}

.agent-card {
    padding: 15px;
    border-left: 4px solid #ddd;
    border-radius: 4px;
    background: #f9f9f9;
    transition: all 0.3s;
}

.agent-card.active {
    border-left-color: #4caf50;
    background: #e8f5e9;
}

.agent-card.idle {
    border-left-color: #9e9e9e;
}

.agent-card.complete {
    border-left-color: #2196f3;
    background: #e3f2fd;
}

.agent-card.failed {
    border-left-color: #f44336;
    background: #ffebee;
}

.agent-card .agent-name {
    font-weight: 600;
    margin-bottom: 5px;
}

.agent-card .agent-status {
    display: inline-block;
    padding: 4px 8px;
    background: white;
    border-radius: 3px;
    font-size: 0.85em;
    color: #666;
    margin-bottom: 5px;
}

.agent-card .agent-stats {
    font-size: 0.9em;
    color: #999;
}

/* Log Viewer */
.log-container {
    max-height: 500px;
    overflow-y: auto;
    background: #f5f5f5;
    border-radius: 6px;
    padding: 10px;
}

.log-entry {
    padding: 8px 10px;
    margin-bottom: 5px;
    background: white;
    border-left: 3px solid #667eea;
    border-radius: 3px;
    font-family: 'Monaco', 'Menlo', monospace;
    font-size: 0.9em;
    color: #333;
}

.log-entry.error {
    border-left-color: #f44336;
    background: #fff3e0;
}

.log-entry.success {
    border-left-color: #4caf50;
}

.log-entry .timestamp {
    color: #999;
    margin-right: 10px;
}

/* Modal */
.modal {
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background: rgba(0,0,0,0.5);
    display: flex;
    align-items: center;
    justify-content: center;
    z-index: 1000;
}

.modal.hidden {
    display: none;
}

.modal-content {
    background: white;
    padding: 30px;
    border-radius: 8px;
    max-width: 600px;
    box-shadow: 0 10px 40px rgba(0,0,0,0.3);
}

.modal-content h2 {
    margin-bottom: 20px;
    color: #333;
}

.review-details {
    margin-bottom: 20px;
    max-height: 300px;
    overflow-y: auto;
}

.challenge-item {
    padding: 10px;
    margin-bottom: 10px;
    background: #f5f5f5;
    border-radius: 4px;
    border-left: 3px solid #ff9800;
}

.challenge-type {
    font-weight: 600;
    color: #ff9800;
}

.challenge-description {
    margin-top: 5px;
    color: #666;
    font-size: 0.9em;
}

.review-notes {
    width: 100%;
    padding: 10px;
    border: 1px solid #ddd;
    border-radius: 4px;
    font-family: monospace;
    font-size: 0.9em;
    margin-bottom: 20px;
    min-height: 80px;
}

.modal-buttons {
    display: flex;
    gap: 10px;
}

.btn {
    flex: 1;
    padding: 12px;
    border: none;
    border-radius: 6px;
    font-size: 1em;
    cursor: pointer;
    transition: all 0.3s;
    font-weight: 600;
}

.btn-approve {
    background: #4caf50;
    color: white;
}

.btn-approve:hover {
    background: #45a049;
}

.btn-retry {
    background: #ff9800;
    color: white;
}

.btn-retry:hover {
    background: #e68900;
}

.btn-reject {
    background: #f44336;
    color: white;
}

.btn-reject:hover {
    background: #da190b;
}

/* Responsive */
@media (max-width: 768px) {
    .dashboard-grid {
        grid-template-columns: 1fr;
    }

    header h1 {
        font-size: 1.8em;
    }

    .query-input-group {
        flex-direction: column;
    }

    .btn-start {
        width: 100%;
    }
}
```

### **app.js**

**File**: `src/main/resources/static/app.js`

```javascript
// Global state
let currentQueryId = null;
let eventSource = null;

// DOM Elements
const queryInput = document.getElementById('queryInput');
const startBtn = document.getElementById('startBtn');
const queryStatus = document.getElementById('queryStatus');
const agentContainer = document.getElementById('agentContainer');
const logContainer = document.getElementById('logContainer');
const humanReviewModal = document.getElementById('humanReviewModal');
const approveBtn = document.getElementById('approveBtn');
const retryBtn = document.getElementById('retryBtn');
const rejectBtn = document.getElementById('rejectBtn');
const reviewNotes = document.getElementById('reviewNotes');

const API_BASE = '/api/swarm';

// Event: Start Research
startBtn.addEventListener('click', async () => {
    const query = queryInput.value.trim();
    if (!query) {
        addLogEntry('Please enter a query', 'error');
        return;
    }

    startBtn.disabled = true;
    queryInput.disabled = true;
    queryStatus.textContent = 'Starting...';

    try {
        const response = await fetch(`${API_BASE}/start-research`, {
            method: 'POST',
            body: query,
            headers: { 'Content-Type': 'text/plain' }
        });

        const data = await response.json();
        currentQueryId = data.queryId;

        addLogEntry(`Research started: ${currentQueryId}`, 'success');
        queryStatus.textContent = 'IN PROGRESS';

        // Connect to SSE stream
        streamEvents(currentQueryId);
    } catch (error) {
        addLogEntry(`Error starting research: ${error.message}`, 'error');
        startBtn.disabled = false;
        queryInput.disabled = false;
    }
});

// Stream events from backend
function streamEvents(queryId) {
    if (eventSource) {
        eventSource.close();
    }

    eventSource = new EventSource(`${API_BASE}/${queryId}/events`);

    eventSource.addEventListener('AGENT_STARTED', (e) => {
        const event = JSON.parse(e.data);
        const agentId = event.data.agent_id;
        updateAgentStatus(agentId, 'ACTIVE');
        addLogEntry(`🟢 Agent started: ${agentId}`, 'success');
    });

    eventSource.addEventListener('FINDING_DISCOVERED', (e) => {
        const event = JSON.parse(e.data);
        addLogEntry(`📌 Finding: ${event.message}`);
    });

    eventSource.addEventListener('HUMAN_REVIEW_NEEDED', (e) => {
        const event = JSON.parse(e.data);
        addLogEntry('⚠️ Human review required', 'error');
        showHumanReviewModal(queryId);
    });

    eventSource.addEventListener('RESEARCH_COMPLETE', (e) => {
        addLogEntry('✅ Research completed', 'success');
        eventSource.close();
        startBtn.disabled = false;
        queryInput.disabled = false;
        queryStatus.textContent = 'COMPLETE';
    });

    eventSource.onerror = () => {
        addLogEntry('Connection lost', 'error');
        eventSource.close();
    };
}

// Update agent status in UI
function updateAgentStatus(agentId, status) {
    let card = document.getElementById(`agent-${agentId}`);
    if (!card) {
        card = document.createElement('div');
        card.id = `agent-${agentId}`;
        card.className = 'agent-card';
        card.innerHTML = `
            <div class="agent-name">${agentId}</div>
            <div class="agent-status"></div>
            <div class="agent-stats">Findings: <span class="finding-count">0</span></div>
        `;
        agentContainer.appendChild(card);
    }

    card.classList.remove('active', 'idle', 'complete', 'failed');
    card.classList.add(status.toLowerCase());
    card.querySelector('.agent-status').textContent = status;
}

// Add log entry
function addLogEntry(message, type = 'info') {
    const entry = document.createElement('div');
    entry.className = `log-entry ${type}`;
    const time = new Date().toLocaleTimeString();
    entry.innerHTML = `<span class="timestamp">[${time}]</span> ${message}`;
    logContainer.appendChild(entry);
    logContainer.scrollTop = logContainer.scrollHeight;
}

// Show human review modal
async function showHumanReviewModal(queryId) {
    try {
        const response = await fetch(`${API_BASE}/${queryId}/human-review`);
        const reviewState = await response.json();

        // Populate modal with challenges
        const reviewDetails = document.getElementById('reviewDetails');
        reviewDetails.innerHTML = reviewState.challenges
            .map(c => `
                <div class="challenge-item">
                    <div class="challenge-type">${c.type}</div>
                    <div class="challenge-description">${c.description}</div>
                </div>
            `)
            .join('');

        humanReviewModal.classList.remove('hidden');

        // Handle decisions
        approveBtn.onclick = () => submitReview(queryId, 'APPROVE');
        retryBtn.onclick = () => submitReview(queryId, 'RETRY');
        rejectBtn.onclick = () => submitReview(queryId, 'REJECT');
    } catch (error) {
        addLogEntry(`Error loading review state: ${error.message}`, 'error');
    }
}

// Submit human review
async function submitReview(queryId, decision) {
    try {
        await fetch(`${API_BASE}/${queryId}/human-review`, {
            method: 'POST',
            body: JSON.stringify({
                queryId: queryId,
                decision: decision,
                notes: reviewNotes.value
            }),
            headers: { 'Content-Type': 'application/json' }
        });

        humanReviewModal.classList.add('hidden');
        addLogEntry(`Human review submitted: ${decision}`, 'success');

        // Reconnect to event stream
        streamEvents(queryId);
    } catch (error) {
        addLogEntry(`Error submitting review: ${error.message}`, 'error');
    }
}

// Page load
window.addEventListener('load', () => {
    addLogEntry('Dashboard ready. Enter a query to start research.', 'success');
});
```

---

## ✅ VERIFICATION STEPS

1. **Start Spring Boot**
   ```bash
   mvn spring-boot:run
   ```

2. **Open browser**
   ```
   http://localhost:8080
   ```

3. **Test research flow**
   - Enter a query (e.g., "AI Safety Risks")
   - Click "Start Research"
   - Verify agents appear in status panel
   - Verify log entries appear in real-time
   - (If testing HITL) Verify human review modal appears

4. **Test SSE stream directly**
   ```bash
   curl -N http://localhost:8080/api/swarm/test-id/events
   ```

---

## 🎯 SUCCESS CRITERIA

- [ ] Dashboard loads without errors
- [ ] Query input form works
- [ ] Agent status cards update in real-time
- [ ] Log entries display with timestamps
- [ ] Human review modal displays correctly
- [ ] All buttons functional
- [ ] Responsive design on mobile

---

## 🚀 NEXT PHASE

Proceed to **[PHASE_8_TESTING.md](PHASE_8_TESTING.md)**

**Status**: ⬜ NOT STARTED  
**Date Started**: _________________  
**Date Completed**: _________________
