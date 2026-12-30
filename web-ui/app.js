const API_BASE = '';

document.querySelectorAll('.tab').forEach(btn => {
    btn.addEventListener('click', () => {
        document.querySelectorAll('.tab').forEach(b => b.classList.remove('active'));
        document.querySelectorAll('.panel').forEach(p => p.classList.remove('active'));
        btn.classList.add('active');
        document.getElementById('tab-' + btn.dataset.tab).classList.add('active');
        if (btn.dataset.tab === 'candidate') loadCandidateTracking();
        if (btn.dataset.tab === 'recruiter') loadRecruiterDashboard();
        if (btn.dataset.tab === 'notifications') loadNotifications();
    });
});

function showToast(msg) {
    const t = document.getElementById('toast');
    t.textContent = msg;
    t.style.display = 'block';
    setTimeout(() => t.style.display = 'none', 3000);
}

async function searchJobsGraphQL() {
    const keyword = document.getElementById('filter-keyword').value || null;
    const location = document.getElementById('filter-location').value || null;
    const contractType = document.getElementById('filter-contract').value || null;
    const remoteMode = document.getElementById('filter-remote').value || null;
    const minSalaryVal = document.getElementById('filter-salary').value;
    const minSalary = minSalaryVal ? parseInt(minSalaryVal, 10) : null;

    const query = `
      query Search($filter: JobOfferFilter) {
        searchJobOffers(filter: $filter, page: 0, size: 20) {
          totalElements
          content {
            id title description companyId companyName location
            contractType remoteMode salaryMin salaryMax requiredSkills status
          }
        }
      }`;

    const res = await fetch(`${API_BASE}/graphql`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            query,
            variables: { filter: { keyword, location, contractType, remoteMode, minSalary, status: 'PUBLISHED' } }
        })
    });
    const json = await res.json();
    const offers = json.data?.searchJobOffers?.content || [];
    const container = document.getElementById('jobs-list');
    container.innerHTML = offers.length ? offers.map(o => `
        <div class="card">
            <h3>${o.title}</h3>
            <p style="color:var(--muted)">${o.companyName || 'Entreprise #' + o.companyId} · ${o.location || 'N/A'}</p>
            <p>${o.description}</p>
            <div>
                <span class="pill">${o.contractType}</span>
                <span class="pill">${o.remoteMode}</span>
                ${o.salaryMax ? `<span class="pill">${o.salaryMin || 0} - ${o.salaryMax} MAD</span>` : ''}
            </div>
            <div style="margin-top:0.6rem">
                ${(o.requiredSkills || []).map(s => `<span class="pill">${s}</span>`).join('')}
            </div>
            <button class="btn primary" style="margin-top:0.9rem" onclick="applyToJob(${o.id}, '${o.title.replace(/'/g, "\\'")}', ${o.companyId})">Postuler</button>
        </div>
    `).join('') : '<div class="card">Aucune offre publiée trouvée.</div>';
}

async function applyToJob(jobOfferId, jobTitle, companyId) {
    const candidateId = parseInt(document.getElementById('track-candidate-id').value || '1', 10);
    const res = await fetch(`${API_BASE}/api/applications`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            jobOfferId,
            jobTitle,
            companyId,
            candidateId,
            candidateName: 'Candidat #' + candidateId,
            candidateEmail: 'candidat' + candidateId + '@example.com',
            coverLetter: 'Candidature envoyée depuis la plateforme SmartRecruitment.'
        })
    });
    if (res.ok) {
        showToast('Candidature envoyée !');
        loadNotifications();
    } else {
        showToast('Erreur ou candidature déjà existante.');
    }
}

document.getElementById('candidate-form').addEventListener('submit', async e => {
    e.preventDefault();
    const body = {
        firstName: document.getElementById('cand-first').value,
        lastName: document.getElementById('cand-last').value,
        email: document.getElementById('cand-email').value,
        title: document.getElementById('cand-title').value,
        location: document.getElementById('cand-location').value,
        skills: document.getElementById('cand-skills').value.split(',').map(s => s.trim()).filter(Boolean)
    };
    const res = await fetch(`${API_BASE}/api/candidates`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
    });
    if (res.ok) {
        const created = await res.json();
        document.getElementById('cv-candidate-id').value = created.id;
        document.getElementById('track-candidate-id').value = created.id;
        showToast('Profil candidat créé (ID ' + created.id + ')');
    }
});

async function uploadCv() {
    const id = document.getElementById('cv-candidate-id').value;
    const fileInput = document.getElementById('cv-file');
    if (!fileInput.files.length) return showToast('Sélectionnez un fichier CV.');
    const formData = new FormData();
    formData.append('file', fileInput.files[0]);
    const res = await fetch(`${API_BASE}/api/candidates/${id}/cv`, { method: 'POST', body: formData });
    showToast(res.ok ? 'CV déposé avec succès !' : 'Erreur lors du dépôt de CV.');
}

async function loadCandidateTracking() {
    const id = document.getElementById('track-candidate-id').value;
    const [appsRes, intRes] = await Promise.all([
        fetch(`${API_BASE}/api/applications/candidate/${id}`),
        fetch(`${API_BASE}/api/interviews/candidate/${id}`)
    ]);
    const apps = appsRes.ok ? await appsRes.json() : [];
    const interviews = intRes.ok ? await intRes.json() : [];
    document.getElementById('candidate-apps').innerHTML = apps.map(a =>
        `<div class="item"><strong>${a.jobTitle || 'Offre #' + a.jobOfferId}</strong> — <span class="pill">${a.status}</span></div>`
    ).join('') || '<div class="item">Aucune candidature.</div>';
    document.getElementById('candidate-interviews').innerHTML = interviews.map(i =>
        `<div class="item"><strong>${i.mode}</strong> le ${new Date(i.scheduledAt).toLocaleString('fr-FR')} — <span class="pill">${i.status}</span></div>`
    ).join('') || '<div class="item">Aucun entretien.</div>';
}

document.getElementById('job-form').addEventListener('submit', async e => {
    e.preventDefault();
    const query = `
      mutation CreateJob($input: JobOfferInput!) {
        createJobOffer(input: $input) { id title status }
      }`;
    const input = {
        title: document.getElementById('job-title').value,
        description: document.getElementById('job-desc').value,
        companyId: 1,
        companyName: document.getElementById('job-company').value,
        location: document.getElementById('job-location').value,
        contractType: document.getElementById('job-contract').value,
        remoteMode: document.getElementById('job-remote').value,
        salaryMin: parseInt(document.getElementById('job-sal-min').value || '0', 10),
        salaryMax: parseInt(document.getElementById('job-sal-max').value || '0', 10),
        requiredSkills: document.getElementById('job-skills').value.split(',').map(s => s.trim()).filter(Boolean),
        publishImmediately: true
    };
    const res = await fetch(`${API_BASE}/graphql`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ query, variables: { input } })
    });
    if (res.ok) {
        showToast('Offre publiée via GraphQL !');
        searchJobsGraphQL();
    }
});

async function loadRecruiterDashboard() {
    const res = await fetch(`${API_BASE}/api/applications/dashboard`);
    if (!res.ok) return;
    const data = await res.json();
    const kpis = document.getElementById('dashboard-kpis');
    kpis.innerHTML = `<div class="kpi"><span>Total Candidatures</span><strong>${data.totalApplications}</strong></div>` +
        Object.entries(data.countByStatus || {}).map(([k, v]) =>
            `<div class="kpi"><span>${k}</span><strong>${v}</strong></div>`
        ).join('');

    const appsEl = document.getElementById('recruiter-apps');
    appsEl.innerHTML = (data.recentApplications || []).map(a => `
        <div class="item">
            <div class="row-between">
                <div><strong>${a.candidateName || 'Candidat #' + a.candidateId}</strong> → ${a.jobTitle || 'Offre #' + a.jobOfferId}</div>
                <span class="pill">${a.status}</span>
            </div>
            <div class="form-inline" style="margin-top:0.5rem">
                <button class="btn secondary" onclick="updateAppStatus(${a.id}, 'SHORTLISTED')">Présélectionner</button>
                <button class="btn primary" onclick="scheduleQuickInterview(${a.id}, ${a.jobOfferId}, ${a.candidateId})">Planifier Entretien</button>
                <button class="btn warning" onclick="updateAppStatus(${a.id}, 'REJECTED')">Refuser</button>
            </div>
        </div>
    `).join('') || '<div class="item">Aucune candidature reçue.</div>';
}

async function updateAppStatus(appId, status) {
    await fetch(`${API_BASE}/api/applications/${appId}/status`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status, changedBy: 'recruiter1', comment: 'Mise à jour depuis le tableau de bord' })
    });
    showToast('Statut mis à jour : ' + status);
    loadRecruiterDashboard();
    loadNotifications();
}

async function scheduleQuickInterview(applicationId, jobOfferId, candidateId) {
    const scheduledAt = new Date(Date.now() + 86400000).toISOString();
    const res = await fetch(`${API_BASE}/api/interviews`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            applicationId, jobOfferId, candidateId,
            candidateEmail: 'candidat' + candidateId + '@example.com',
            recruiterId: 1, scheduledAt, durationMinutes: 45,
            mode: 'VIDEO', meetingLinkOrLocation: 'https://meet.jit.si/smartrecruitment-' + applicationId
        })
    });
    if (res.ok) {
        await updateAppStatus(applicationId, 'INTERVIEW_SCHEDULED');
        showToast('Entretien planifié !');
    } else {
        showToast('Conflit de créneau détecté.');
    }
}

async function triggerExpirationBatch() {
    const res = await fetch(`${API_BASE}/api/jobs/batch/expire`, { method: 'POST' });
    const data = await res.json();
    showToast('Batch exécuté : ' + data.status);
}

async function loadNotifications() {
    const res = await fetch(`${API_BASE}/api/notifications`);
    if (!res.ok) return;
    const notifs = await res.json();
    document.getElementById('notif-badge').textContent = notifs.filter(n => !n.readFlag).length;
    document.getElementById('notifications-list').innerHTML = notifs.map(n => `
        <div class="item">
            <div class="row-between">
                <strong>${n.title}</strong>
                <span class="pill">${n.type}</span>
            </div>
            <p style="margin:0.35rem 0">${n.message}</p>
        </div>
    `).join('') || '<div class="item">Aucune notification.</div>';
}

searchJobsGraphQL();
loadNotifications();

const urlTab = new URLSearchParams(window.location.search).get('tab');
if (urlTab) {
    const btn = document.querySelector(`.tab[data-tab="${urlTab}"]`);
    if (btn) btn.click();
    if (urlTab === 'candidate') loadCandidateTracking();
    if (urlTab === 'recruiter') loadRecruiterDashboard();
}
