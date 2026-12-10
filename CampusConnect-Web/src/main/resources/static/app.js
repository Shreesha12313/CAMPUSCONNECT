const csrfHeaderName = 'X-XSRF-TOKEN';
let authMode = 'login';
let toastTimer;
let adminPage = 0;

const $ = (selector) => document.querySelector(selector);
const escapeHtml = (value) => String(value ?? '').replace(/[&<>"']/g, (character) => ({
  '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
}[character]));

async function ensureCsrf() {
  const response = await fetch('/api/auth/csrf', { credentials: 'same-origin' });
  if (!response.ok) throw new Error('Could not establish a secure session. Refresh and try again.');
  const token = await response.json();
  return { [token.headerName || csrfHeaderName]: token.token };
}

async function api(url, options = {}) {
  const method = (options.method || 'GET').toUpperCase();
  const headers = { ...(options.headers || {}) };
  if (options.body && !(options.body instanceof FormData)) headers['Content-Type'] = 'application/json';
  if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) Object.assign(headers, await ensureCsrf());
  const response = await fetch(url, { ...options, method, headers, credentials: 'same-origin' });
  if (response.status === 204) return null;
  const contentType = response.headers.get('content-type') || '';
  const result = contentType.includes('application/json') ? await response.json() : null;
  if (!response.ok) {
    if (response.status === 401) throw new Error('Please sign in to access this workspace.');
    if (response.status === 403) throw new Error('You do not have permission to perform this action.');
    throw new Error(result?.message || `Request failed (${response.status}). Please try again.`);
  }
  return result;
}

function showToast(message) {
  const toast = $('#toast');
  toast.textContent = message;
  toast.classList.add('show');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toast.classList.remove('show'), 3200);
}

function showFormMessage(form, message, success = false) {
  const target = form.querySelector('.form-message');
  if (!target) return;
  target.textContent = message;
  target.classList.toggle('success', success);
}

function setAuthMode(mode) {
  authMode = mode;
  const register = mode === 'register';
  $('#auth-eyebrow').textContent = register ? 'A BETTER CAMPUS STARTS HERE' : 'WELCOME BACK';
  $('#auth-title').textContent = register ? 'Create your student account' : 'Sign in to CampusConnect';
  $('#auth-copy').textContent = register
    ? 'Accounts are optional and are never connected to your anonymous reports.'
    : 'Access your workspace. You do not need an account to submit an anonymous report.';
  $('#auth-submit').innerHTML = `${register ? 'Create account' : 'Sign in'} <span>→</span>`;
  $('#auth-form [name="password"]').autocomplete = register ? 'new-password' : 'current-password';
  $('#auth-switch').innerHTML = register
    ? 'Already have an account? <button type="button" data-switch-auth="login">Sign in</button>'
    : 'New to CampusConnect? <button type="button" data-switch-auth="register">Create a student account</button>';
  $('#auth-form').reset();
  showFormMessage($('#auth-form'), '');
}

function openAuth(mode) {
  setAuthMode(mode);
  $('#auth-dialog').showModal();
}

async function handleAuth(event) {
  event.preventDefault();
  const form = event.currentTarget;
  const values = Object.fromEntries(new FormData(form));
  const button = form.querySelector('button[type="submit"]');
  button.disabled = true;
  try {
    if (authMode === 'register') {
      await api('/api/auth/register', { method: 'POST', body: JSON.stringify(values) });
      setAuthMode('login');
      showFormMessage($('#auth-form'), 'Account created. Sign in to open your workspace.', true);
      $('#auth-form [name="username"]').value = values.username;
      return;
    }
    const user = await api('/api/auth/login', { method: 'POST', body: JSON.stringify(values) });
    $('#auth-dialog').close();
    showDashboard(user);
    showToast(`Welcome${user.role === 'ADMIN' ? ', administrator' : ''}.`);
  } catch (error) {
    showFormMessage(form, error.message);
  } finally {
    button.disabled = false;
  }
}

function showDashboard(user) {
  $('#admin-dashboard').classList.toggle('hidden', user.role !== 'ADMIN');
  $('#student-dashboard').classList.toggle('hidden', user.role !== 'STUDENT');
  if (user.role === 'ADMIN') {
    $('#admin-date').textContent = new Intl.DateTimeFormat(undefined, { dateStyle: 'full' }).format(new Date());
    loadAdminDashboard();
  } else {
    renderStudentActivity();
  }
  const dashboard = user.role === 'ADMIN' ? $('#admin-dashboard') : $('#student-dashboard');
  dashboard.scrollIntoView({ behavior: 'smooth', block: 'start' });
}

async function checkExistingSession() {
  try {
    const user = await api('/api/auth/me');
    if (user) showDashboard(user);
  } catch (error) {
    showToast(error.message);
  }
}

async function logout() {
  try {
    await api('/api/auth/logout', { method: 'POST' });
    $('#admin-dashboard').classList.add('hidden');
    $('#student-dashboard').classList.add('hidden');
    showToast('You have signed out.');
  } catch (error) {
    showToast(error.message);
  }
}

async function submitComplaint(event) {
  event.preventDefault();
  const form = event.currentTarget;
  const values = Object.fromEntries(new FormData(form));
  const button = form.querySelector('.form-submit');
  const originalButton = button.innerHTML;
  button.disabled = true;
  button.textContent = 'Submitting securely…';
  showFormMessage(form, '');
  try {
    const result = await api('/api/complaints', { method: 'POST', body: JSON.stringify(values) });
    if (!rememberLocalReport(result.complaintId, values.category)) {
      showToast('Report received. Recent activity could not be saved on this device.');
    }
    $('#success-complaint-id').textContent = result.complaintId;
    $('#success-tracking-code').textContent = result.trackingCode;
    form.reset();
    $('#submission-dialog').showModal();
    showToast('Your report was submitted anonymously.');
  } catch (error) {
    showFormMessage(form, error.message);
  } finally {
    button.disabled = false;
    button.innerHTML = originalButton;
  }
}

function rememberLocalReport(complaintId, category) {
  try {
    const key = 'campusconnect.recentReports';
    const reports = JSON.parse(localStorage.getItem(key) || '[]');
    reports.unshift({ complaintId, category, submittedAt: new Date().toISOString() });
    localStorage.setItem(key, JSON.stringify(reports.slice(0, 5)));
    renderStudentActivity();
    return true;
  } catch {
    return false;
  }
}

function renderStudentActivity() {
  let reports = [];
  try {
    reports = JSON.parse(localStorage.getItem('campusconnect.recentReports') || '[]');
  } catch {
    $('#student-activity-list').textContent = 'Recent activity is unavailable in this browser.';
    return;
  }
  $('#student-activity-list').innerHTML = reports.length
    ? reports.map((report) => `<article class="activity-item"><span class="activity-icon">↗</span><div><b>${escapeHtml(report.complaintId)}</b><small>${escapeHtml(titleCase(report.category))} · Submitted ${escapeHtml(formatDate(report.submittedAt))}</small></div><span class="local-status">Saved on this device</span></article>`).join('')
    : '<p class="empty-activity">Your recent reports will appear here on this device only. Nothing is connected to your account.</p>';
}

async function trackComplaint(event) {
  event.preventDefault();
  const form = event.currentTarget;
  const values = Object.fromEntries(new FormData(form));
  const output = $('#tracking-result');
  output.innerHTML = '';
  try {
    const result = await api('/api/complaints/track', { method: 'POST', body: JSON.stringify(values) });
    const activeSteps = ['PENDING', 'IN_PROGRESS', 'RESOLVED'];
    const currentIndex = activeSteps.indexOf(result.status);
    const timelineSteps = result.status === 'REJECTED' ? [...activeSteps, 'REJECTED'] : activeSteps;
    const timeline = timelineSteps.map((status, index) => {
      const event = result.history.filter((item) => item.status === status).at(-1);
      const complete = result.status === 'REJECTED' ? status === 'REJECTED' : currentIndex >= index;
      return `<li class="timeline-item ${complete ? 'is-complete' : ''}"><span class="timeline-dot"></span><div><b>${escapeHtml(titleCase(status))}</b>${event ? `<time>${escapeHtml(formatDate(event.changedAt))}</time>${event.note ? `<p>${escapeHtml(event.note)}</p>` : ''}` : '<time>Awaiting update</time>'}</div></li>`;
    }).join('');
    output.innerHTML = `<article class="tracking-card"><div class="tracking-card-top"><div><span class="eyebrow">PRIVATE REPORT TRACKING</span><h3>${escapeHtml(result.complaintId)} · ${escapeHtml(titleCase(result.category))}</h3></div><span class="status-badge ${escapeHtml(result.status)}">${escapeHtml(titleCase(result.status))}</span></div><p>${escapeHtml(result.description)}<br><b>Location:</b> ${escapeHtml(result.location)} · <b>Submitted:</b> ${escapeHtml(formatDate(result.submittedAt))}</p><ol class="status-timeline">${timeline}</ol></article>`;
  } catch (error) {
    output.innerHTML = `<p class="admin-message">${escapeHtml(error.message)}</p>`;
  }
}

function titleCase(value) {
  return value.toLowerCase().replace(/(^|_)([a-z])/g, (_, separator, letter) => `${separator ? ' ' : ''}${letter.toUpperCase()}`);
}

function formatDate(value) {
  return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value));
}

async function loadAdminDashboard() {
  $('#admin-dashboard').setAttribute('aria-busy', 'true');
  $('#stats-grid').innerHTML = '<div class="stat-card skeleton"></div>'.repeat(4);
  $('#trend-chart').innerHTML = '<div class="skeleton-chart"></div>';
  $('#category-chart').innerHTML = '<div class="skeleton-chart"></div>';
  try {
    const stats = await api('/api/admin/stats');
    renderStats(stats);
    await loadComplaints();
  } catch (error) {
    $('#admin-message').textContent = error.message;
  } finally {
    $('#admin-dashboard').removeAttribute('aria-busy');
  }
}

function renderStats(stats) {
  const metrics = [
    ['Total reports', stats.total],
    ['Pending', stats.pending],
    ['In progress', stats.inProgress],
    ['Resolved', stats.resolved]
  ];
  $('#stats-grid').innerHTML = metrics.map(([label, value], index) => `<div class="stat-card stat-card-${index}"><span>${label}</span><b data-stat-value="${value}">0</b><small>${index === 0 ? 'All-time reports' : 'Current queue'}</small></div>`).join('');
  document.querySelectorAll('#stats-grid [data-stat-value]').forEach((counter) => animateCount(counter, Number(counter.dataset.statValue)));
  const chartData = [
    ['Pending', stats.pending, 'var(--legend-pending,#f4bd6a)'],
    ['In progress', stats.inProgress, 'var(--legend-progress,#5394d7)'],
    ['Resolved', stats.resolved, 'var(--legend-resolved,#4eb28a)'],
    ['Rejected', stats.rejected, '#d98282']
  ];
  const maximum = Math.max(1, ...chartData.map((item) => item[1]));
  $('#stats-chart').innerHTML = chartData.map(([label, count, color]) => `<div class="chart-column" title="${label}: ${count}"><div class="chart-stack"><div class="chart-bar" style="height:${Math.max(count === 0 ? 0 : 7, count / maximum * 100)}%;background:${color}"></div></div><small>${label} · ${count}</small></div>`).join('');
  const categoryMaximum = Math.max(1, ...stats.categories.map((item) => item.count));
  $('#category-chart').innerHTML = stats.categories.map((item) => `<div class="category-row"><span>${escapeHtml(titleCase(item.category))}</span><div class="category-track"><i style="width:${Math.max(item.count ? 4 : 0, item.count / categoryMaximum * 100)}%"></i></div><b>${item.count}</b></div>`).join('');
  const trendMaximum = Math.max(1, ...stats.monthly.map((item) => item.count));
  $('#trend-chart').innerHTML = stats.monthly.map((item) => {
    const date = new Date(`${item.month}-01T00:00:00Z`);
    const label = new Intl.DateTimeFormat(undefined, { month: 'short' }).format(date);
    return `<div class="trend-column" title="${escapeHtml(item.month)}: ${item.count}"><b>${item.count}</b><i style="height:${Math.max(item.count ? 7 : 2, item.count / trendMaximum * 100)}%"></i><span>${label}</span></div>`;
  }).join('');
}

function animateCount(element, target) {
  const start = performance.now();
  const duration = 550;
  const tick = (now) => {
    const progress = Math.min(1, (now - start) / duration);
    element.textContent = String(Math.round(target * (1 - Math.pow(1 - progress, 3))));
    if (progress < 1) requestAnimationFrame(tick);
  };
  requestAnimationFrame(tick);
}

async function loadComplaints() {
  const params = new URLSearchParams();
  const search = $('#admin-search').value.trim();
  const category = $('#filter-category').value;
  const status = $('#filter-status').value;
  params.set('page', String(adminPage));
  params.set('size', '20');
  if (search) params.set('search', search);
  if (category) params.set('category', category);
  if (status) params.set('status', status);
  $('#complaint-table').setAttribute('aria-busy', 'true');
  $('#complaint-table').innerHTML = '<tr class="skeleton-row"><td colspan="5">Loading reports…</td></tr>';
  let result;
  try {
    result = await api(`/api/admin/complaints?${params}`);
  } catch (error) {
    $('#complaint-table').innerHTML = `<tr><td colspan="5">${escapeHtml(error.message)}</td></tr>`;
    throw error;
  } finally {
    $('#complaint-table').removeAttribute('aria-busy');
  }
  $('#complaint-total').textContent = `${result.totalElements} total reports`;
  const firstItem = result.totalElements === 0 ? 0 : result.page * result.size + 1;
  const lastItem = Math.min((result.page + 1) * result.size, result.totalElements);
  $('#pagination-summary').textContent = `${firstItem}–${lastItem} of ${result.totalElements}`;
  $('#previous-page').disabled = result.page === 0;
  $('#next-page').disabled = result.page + 1 >= result.totalPages;
  const rows = result.complaints.map((complaint) => `<tr><td><strong>${escapeHtml(complaint.complaintId)}</strong><br><span class="status-badge ${escapeHtml(complaint.status)}">${escapeHtml(titleCase(complaint.status))}</span></td><td>${escapeHtml(titleCase(complaint.category))}</td><td class="td-detail"><b>${escapeHtml(complaint.location)}</b><br>${escapeHtml(complaint.description)}</td><td>${escapeHtml(formatDate(complaint.submittedAt))}</td><td><div class="status-editor"><select class="status-select" data-status-id="${escapeHtml(complaint.complaintId)}" aria-label="Update status for ${escapeHtml(complaint.complaintId)}"><option value="PENDING" ${complaint.status === 'PENDING' ? 'selected' : ''}>Pending</option><option value="IN_PROGRESS" ${complaint.status === 'IN_PROGRESS' ? 'selected' : ''}>In progress</option><option value="RESOLVED" ${complaint.status === 'RESOLVED' ? 'selected' : ''}>Resolved</option><option value="REJECTED" ${complaint.status === 'REJECTED' ? 'selected' : ''}>Rejected</option></select><textarea class="status-note" data-note-id="${escapeHtml(complaint.complaintId)}" maxlength="1000" placeholder="Optional update note" aria-label="Administrative update note"></textarea><button class="button button-primary button-small save-status" data-save-status="${escapeHtml(complaint.complaintId)}">Save update</button></div></td></tr>`).join('');
  $('#complaint-table').innerHTML = rows || '<tr><td colspan="5">No reports match these filters.</td></tr>';
  $('#admin-message').textContent = '';
}

async function updateStatus(event) {
  const saveButton = event.target.closest('[data-save-status]');
  if (!saveButton) return;
  const complaintId = saveButton.dataset.saveStatus;
  const row = saveButton.closest('tr');
  const select = row.querySelector('[data-status-id]');
  const note = row.querySelector('[data-note-id]');
  const originalLabel = saveButton.textContent;
  saveButton.textContent = 'Saving…';
  saveButton.disabled = true;
  select.disabled = true;
  try {
    await api(`/api/admin/complaints/${encodeURIComponent(complaintId)}/status`, {
      method: 'PUT', body: JSON.stringify({ status: select.value, note: note.value })
    });
    note.value = '';
    showToast('Status and update note saved.');
    await loadAdminDashboard();
  } catch (error) {
    $('#admin-message').textContent = error.message;
    await loadComplaints();
  } finally {
    saveButton.textContent = originalLabel;
    saveButton.disabled = false;
    select.disabled = false;
  }
}

document.addEventListener('click', (event) => {
  const authButton = event.target.closest('[data-open-auth]');
  if (authButton) openAuth(authButton.dataset.openAuth);
  const switchButton = event.target.closest('[data-switch-auth]');
  if (switchButton) setAuthMode(switchButton.dataset.switchAuth);
  if (event.target.closest('.dialog-close')) $('#auth-dialog').close();
  if (event.target.closest('[data-logout]')) logout();
  if (event.target.closest('[data-scroll-form]')) $('#report-form-section').scrollIntoView({ behavior: 'smooth' });
  if (event.target.closest('[data-close-submission]')) $('#submission-dialog').close();
  if (event.target.closest('[data-save-status]')) updateStatus(event);
  const adminView = event.target.closest('[data-admin-view]');
  if (adminView) {
    const view = adminView.dataset.adminView;
    document.querySelectorAll('[data-admin-view]').forEach((button) => button.classList.toggle('active', button === adminView));
    if (view === 'reports') {
      $('#trend-chart').scrollIntoView({ behavior: 'smooth', block: 'center' });
    } else {
      $('#filter-status').value = ['PENDING', 'IN_PROGRESS', 'RESOLVED'].includes(view) ? view : '';
      adminPage = 0;
      if (view === 'overview') $('#stats-grid').scrollIntoView({ behavior: 'smooth', block: 'center' });
      loadComplaints().catch((error) => { $('#admin-message').textContent = error.message; });
    }
  }
});

$('#auth-form').addEventListener('submit', handleAuth);
$('#complaint-form').addEventListener('submit', submitComplaint);
$('#track-form').addEventListener('submit', trackComplaint);
$('#complaint-table').addEventListener('click', updateStatus);
$('#apply-filters').addEventListener('click', () => {
  adminPage = 0;
  loadComplaints().catch((error) => { $('#admin-message').textContent = error.message; });
});
$('#previous-page').addEventListener('click', () => {
  adminPage = Math.max(0, adminPage - 1);
  loadComplaints().catch((error) => { $('#admin-message').textContent = error.message; });
});
$('#next-page').addEventListener('click', () => {
  adminPage += 1;
  loadComplaints().catch((error) => { $('#admin-message').textContent = error.message; });
});
$('#copy-codes').addEventListener('click', async () => {
  const text = `Complaint ID: ${$('#success-complaint-id').textContent}\nTracking code: ${$('#success-tracking-code').textContent}`;
  try {
    await navigator.clipboard.writeText(text);
    showToast('Both codes copied. Store them somewhere private.');
  } catch {
    showToast('Copy unavailable. Select and save both codes manually.');
  }
});
$('.menu-toggle').addEventListener('click', () => {
  const nav = $('.main-nav');
  nav.classList.toggle('open');
  $('.menu-toggle').setAttribute('aria-expanded', String(nav.classList.contains('open')));
});
$('.main-nav').addEventListener('click', (event) => {
  if (event.target.closest('a')) {
    $('.main-nav').classList.remove('open');
    $('.menu-toggle').setAttribute('aria-expanded', 'false');
  }
});
$('#year').textContent = new Date().getFullYear();
checkExistingSession();

const demoCounters = document.querySelectorAll('[data-count]');
const demoCounterObserver = new IntersectionObserver((entries, observer) => {
  entries.forEach((entry) => {
    if (!entry.isIntersecting) return;
    const element = entry.target;
    const suffix = element.textContent.replace(/^\d+/, '');
    const target = Number(element.dataset.count);
    const start = performance.now();
    const tick = (now) => {
      const progress = Math.min(1, (now - start) / 850);
      element.textContent = `${Math.round(target * (1 - Math.pow(1 - progress, 3)))}${suffix}`;
      if (progress < 1) requestAnimationFrame(tick);
    };
    requestAnimationFrame(tick);
    observer.unobserve(element);
  });
}, { threshold: 0.4 });
demoCounters.forEach((counter) => demoCounterObserver.observe(counter));
