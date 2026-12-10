const csrfHeaderName = 'X-XSRF-TOKEN';
let authMode = 'login';
let authRole = 'STUDENT';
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
    ? 'Accounts are optional and are never connected to your anonymous reports. Choose any non-empty password up to 72 characters.'
    : 'Access your workspace. You do not need an account to submit an anonymous report.';
  $('#auth-submit').innerHTML = `${register ? 'Create account' : 'Sign in'} <span>→</span>`;
  const passwordInput = $('#auth-form [name="password"]');
  passwordInput.autocomplete = register ? 'new-password' : 'current-password';
  passwordInput.minLength = 0;
  $('#password-hint').textContent = register
    ? 'A password is required; no minimum length. Maximum 72 characters.'
    : 'Enter your existing password.';
  $('#auth-switch').innerHTML = register
    ? 'Already have an account? <button type="button" data-switch-auth="login">Sign in</button>'
    : 'New to CampusConnect? <button type="button" data-switch-auth="register">Create a student account</button>';
  $('#auth-form').reset();
  showFormMessage($('#auth-form'), '');
}

function setAuthRole(role) {
  authRole = role === 'ADMIN' ? 'ADMIN' : 'STUDENT';
  if (authMode !== 'register') {
    $('#auth-eyebrow').textContent = authRole === 'ADMIN' ? 'CAMPUS ADMINISTRATION' : 'STUDENT WORKSPACE';
    $('#auth-title').textContent = authRole === 'ADMIN' ? 'Administrator sign in' : 'Student sign in';
    $('#auth-copy').textContent = authRole === 'ADMIN'
      ? 'Authorized campus staff can review reports and manage complaint status updates.'
      : 'Access your student workspace. Reporting and tracking remain anonymous.';
  }
}

function openAuth(mode, role) {
  setAuthMode(mode);
  if (role) setAuthRole(role);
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
    values.role = authRole;
    const user = await api('/api/auth/login', { method: 'POST', body: JSON.stringify(values) });
    if (authRole !== user.role) {
      throw new Error(authRole === 'ADMIN'
        ? 'This account is not an administrator account.'
        : 'This account is an administrator account. Use the administrator sign-in option.');
    }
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
  document.body.classList.remove('portal-entry');
  $('#entry-screen').classList.add('hidden');
  $('#public-site').classList.add('hidden');
  $('#admin-dashboard').classList.toggle('hidden', user.role !== 'ADMIN');
  $('#student-dashboard').classList.toggle('hidden', user.role !== 'STUDENT');
  if (user.role === 'ADMIN') {
    loadAdminDashboard();
  } else {
    $('#student-username').textContent = user.username;
  }
  const dashboard = user.role === 'ADMIN' ? $('#admin-dashboard') : $('#student-dashboard');
  dashboard.scrollIntoView({ behavior: 'smooth', block: 'start' });
}

function showPublicSection(sectionId) {
  const section = document.getElementById(sectionId);
  if (!section || !$('#public-site').contains(section)) return;
  document.body.classList.remove('portal-entry');
  $('#entry-screen').classList.add('hidden');
  $('#public-site').classList.remove('hidden');
  $('#admin-dashboard').classList.add('hidden');
  $('#student-dashboard').classList.add('hidden');
  section.scrollIntoView({ behavior: 'smooth', block: 'start' });
}

async function checkExistingSession() {
  try {
    const user = await api('/api/auth/me');
    if (user) showDashboard(user);
  } catch {
    // An unauthenticated visitor is expected on the public landing page.
  }
}

async function logout() {
  try {
    await api('/api/auth/logout', { method: 'POST' });
    $('#admin-dashboard').classList.add('hidden');
    $('#student-dashboard').classList.add('hidden');
    document.body.classList.add('portal-entry');
    $('#public-site').classList.add('hidden');
    $('#entry-screen').classList.remove('hidden');
    window.scrollTo({ top: 0, behavior: 'smooth' });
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
  button.disabled = true;
  $('#track-submitted-report').classList.add('hidden');
  showFormMessage(form, '');
  try {
    const result = await api('/api/complaints', { method: 'POST', body: JSON.stringify(values) });
    showFormMessage(form, `Report submitted. Complaint ID: ${result.complaintId}. Private tracking code: ${result.trackingCode}. Save both now; the tracking code cannot be shown again.`, true);
    $('#track-form [name="complaintId"]').value = result.complaintId;
    $('#track-form [name="trackingCode"]').value = result.trackingCode;
    $('#track-submitted-report').classList.remove('hidden');
    form.reset();
    form.querySelector('.form-message').scrollIntoView({ behavior: 'smooth', block: 'center' });
    showToast('Your report was submitted anonymously.');
  } catch (error) {
    showFormMessage(form, error.message);
  } finally {
    button.disabled = false;
  }
}

async function trackComplaint(event) {
  event.preventDefault();
  const form = event.currentTarget;
  const values = Object.fromEntries(new FormData(form));
  const output = $('#tracking-result');
  output.innerHTML = '';
  try {
    const result = await api('/api/complaints/track', { method: 'POST', body: JSON.stringify(values) });
    const history = result.history.map((item) => `<article class="history-chip"><div><b>${escapeHtml(item.status.replaceAll('_', ' '))}</b><time>${escapeHtml(formatDate(item.changedAt))}</time></div>${item.note ? `<p>${escapeHtml(item.note)}</p>` : ''}</article>`).join('');
    const hasStaffNote = result.history.some((item) => item.note);
    const updateMessage = hasStaffNote
      ? 'Staff notes are included with their status updates.'
      : 'No written staff notes have been added yet. Check back later with the same codes.';
    output.innerHTML = `<article class="tracking-card"><div class="tracking-card-top"><h3>${escapeHtml(result.complaintId)} · ${escapeHtml(titleCase(result.category))}</h3><span class="status-badge ${escapeHtml(result.status)}">${escapeHtml(result.status.replaceAll('_', ' '))}</span></div><p>${escapeHtml(result.description)}<br><b>Location:</b> ${escapeHtml(result.location)} · <b>Submitted:</b> ${escapeHtml(formatDate(result.submittedAt))}</p><div class="history-list"><span class="eyebrow">STEP 3 OF 3 · STAFF UPDATES</span><p>${updateMessage}</p>${history}</div></article>`;
    output.scrollIntoView({ behavior: 'smooth', block: 'center' });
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
  try {
    const stats = await api('/api/admin/stats');
    renderStats(stats);
    await loadComplaints();
  } catch (error) {
    $('#admin-message').textContent = error.message;
  }
}

function renderStats(stats) {
  const metrics = [
    ['Total reports', stats.total],
    ['Pending', stats.pending],
    ['In progress', stats.inProgress],
    ['Solved', stats.solved]
  ];
  $('#stats-grid').innerHTML = metrics.map(([label, value]) => `<div class="stat-card"><span>${label}</span><b>${value}</b></div>`).join('');
  const chartData = [
    ['Pending', stats.pending, 'var(--legend-pending,#f4bd6a)'],
    ['In progress', stats.inProgress, 'var(--legend-progress,#5394d7)'],
    ['Solved', stats.solved, '#63a8a1'],
    ['Rejected', stats.rejected, '#d98282']
  ];
  const maximum = Math.max(1, ...chartData.map((item) => item[1]));
  $('#stats-chart').innerHTML = chartData.map(([label, count, color]) => `<div class="chart-column" title="${label}: ${count}"><div class="chart-stack"><div class="chart-bar" style="height:${Math.max(count === 0 ? 0 : 7, count / maximum * 100)}%;background:${color}"></div></div><small>${label} · ${count}</small></div>`).join('');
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
  const result = await api(`/api/admin/complaints?${params}`);
  $('#complaint-total').textContent = `${result.totalElements} total reports`;
  const firstItem = result.totalElements === 0 ? 0 : result.page * result.size + 1;
  const lastItem = Math.min((result.page + 1) * result.size, result.totalElements);
  $('#pagination-summary').textContent = `${firstItem}–${lastItem} of ${result.totalElements}`;
  $('#previous-page').disabled = result.page === 0;
  $('#next-page').disabled = result.page + 1 >= result.totalPages;
  const rows = result.complaints.map((complaint) => `<tr><td><strong>${escapeHtml(complaint.complaintId)}</strong><br><span class="status-badge ${escapeHtml(complaint.status)}">${escapeHtml(complaint.status.replaceAll('_', ' '))}</span></td><td>${escapeHtml(titleCase(complaint.category))}</td><td class="td-detail"><b>${escapeHtml(complaint.location)}</b><br>${escapeHtml(complaint.description)}</td><td>${escapeHtml(formatDate(complaint.submittedAt))}</td><td><div class="status-editor"><select class="status-select" data-status-id="${escapeHtml(complaint.complaintId)}" aria-label="Update status for ${escapeHtml(complaint.complaintId)}">${complaint.status === 'RESOLVED' ? '<option value="RESOLVED" selected disabled>Resolved (legacy)</option>' : ''}<option value="PENDING" ${complaint.status === 'PENDING' ? 'selected' : ''}>Pending</option><option value="IN_PROGRESS" ${complaint.status === 'IN_PROGRESS' ? 'selected' : ''}>In progress</option><option value="SOLVED" ${complaint.status === 'SOLVED' ? 'selected' : ''}>Solved</option><option value="REJECTED" ${complaint.status === 'REJECTED' ? 'selected' : ''}>Rejected</option></select><textarea class="status-note" data-status-note maxlength="500" rows="2" placeholder="Optional student-visible update or solution" aria-label="Public update or solution for ${escapeHtml(complaint.complaintId)}"></textarea><small class="status-note-hint">Visible to the reporter with their private tracking code.</small><button class="button button-outline button-small" type="button" data-save-status>Save update</button></div></td></tr>`).join('');
  $('#complaint-table').innerHTML = rows || '<tr><td colspan="5">No reports match these filters.</td></tr>';
  $('#admin-message').textContent = '';
}

async function updateStatus(event) {
  const saveButton = event.target.closest('[data-save-status]');
  if (!saveButton) return;
  const row = saveButton.closest('tr');
  const select = row.querySelector('[data-status-id]');
  const note = row.querySelector('[data-status-note]').value.trim();
  select.disabled = true;
  saveButton.disabled = true;
  try {
    await api(`/api/admin/complaints/${encodeURIComponent(select.dataset.statusId)}/status`, {
      method: 'PUT', body: JSON.stringify({ status: select.value, note: note || null })
    });
    showToast('Complaint status and student update saved.');
    await loadAdminDashboard();
  } catch (error) {
    $('#admin-message').textContent = error.message;
    await loadComplaints();
  } finally {
    select.disabled = false;
    saveButton.disabled = false;
  }
}

document.addEventListener('click', (event) => {
  const authButton = event.target.closest('[data-open-auth]');
  if (authButton) openAuth(authButton.dataset.openAuth, authButton.dataset.authRole);
  const switchButton = event.target.closest('[data-switch-auth]');
  if (switchButton) setAuthMode(switchButton.dataset.switchAuth);
  if (event.target.closest('.dialog-close')) $('#auth-dialog').close();
  if (event.target.closest('[data-show-entry]')) {
    $('#admin-dashboard').classList.add('hidden');
    $('#student-dashboard').classList.add('hidden');
    $('#entry-screen').classList.remove('hidden');
    $('#public-site').classList.add('hidden');
    document.body.classList.add('portal-entry');
    $('#entry-screen').scrollIntoView({ behavior: 'smooth' });
  }
  if (event.target.closest('[data-logout]')) logout();
  if (event.target.closest('[data-scroll-form]')) $('#report-form-section').scrollIntoView({ behavior: 'smooth' });
  const publicLink = event.target.closest('a[href^="#"]');
  if (publicLink) {
    const section = document.getElementById(publicLink.hash.slice(1));
    if (section && $('#public-site').contains(section)) {
      event.preventDefault();
      showPublicSection(section.id);
    }
  }
});

$('#auth-form').addEventListener('submit', handleAuth);
$('#complaint-form').addEventListener('submit', submitComplaint);
$('#track-form').addEventListener('submit', trackComplaint);
$('#track-submitted-report').addEventListener('click', () => {
  showPublicSection('track');
  $('#track-form').requestSubmit();
});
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
$('.menu-toggle').addEventListener('click', () => {
  const nav = $('.main-nav');
  nav.classList.toggle('open');
  $('.menu-toggle').setAttribute('aria-expanded', String(nav.classList.contains('open')));
});
$('.main-nav').addEventListener('click', (event) => {
  if (event.target.closest('a')) $('.main-nav').classList.remove('open');
});
$('#year').textContent = new Date().getFullYear();
ensureCsrf().catch(() => {});
checkExistingSession();
