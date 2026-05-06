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

    eventSource.addEventListener('RESEARCH_FAILED', (e) => {
        const event = JSON.parse(e.data);
        addLogEntry(`❌ Research failed: ${event.message}`, 'error');
        eventSource.close();
        startBtn.disabled = false;
        queryInput.disabled = false;
        queryStatus.textContent = 'FAILED';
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

    card.classList.remove('active', 'idle', 'complete', 'failed', 'pending');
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
        if (reviewState.challenges && reviewState.challenges.length > 0) {
            reviewDetails.innerHTML = reviewState.challenges
                .map(c => `
                    <div class="challenge-item">
                        <div class="challenge-type">${c.type || 'Challenge'}</div>
                        <div class="challenge-description">${c.description || c.finding || 'Review required'}</div>
                    </div>
                `)
                .join('');
        } else {
            reviewDetails.innerHTML = `
                <div class="challenge-item">
                    <div class="challenge-type">Review Required</div>
                    <div class="challenge-description">Please review the research findings and make a decision.</div>
                </div>
            `;
        }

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
        reviewNotes.value = '';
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
