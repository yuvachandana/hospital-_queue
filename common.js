/* =====================================================================
   common.js - shared helpers used by every page
   (API calls, layout/sidebar, toasts, modals, badges, reusable patient actions)
   ===================================================================== */

const LEVELS = {
  CRITICAL:    { label: 'Critical',    priority: 1 },
  EMERGENCY:   { label: 'Emergency',   priority: 2 },
  URGENT:      { label: 'Urgent',      priority: 3 },
  SEMI_URGENT: { label: 'Semi-Urgent', priority: 4 },
  NORMAL:      { label: 'Normal',      priority: 5 }
};
const LEVEL_ORDER = ['CRITICAL', 'EMERGENCY', 'URGENT', 'SEMI_URGENT', 'NORMAL'];
const STATUS_LABEL = { WAITING: 'Waiting', IN_TREATMENT: 'In treatment', COMPLETED: 'Discharged' };

/* ---------- API ---------- */
class ApiError extends Error {
  constructor(message, status, errors) {
    super(message);
    this.status = status;
    this.errors = errors || {};
  }
}

async function api(path, options) {
  options = options || {};
  const init = { method: options.method || 'GET', headers: {} };
  if (options.body !== undefined) {
    init.headers['Content-Type'] = 'application/json';
    init.body = JSON.stringify(options.body);
  }
  let res;
  try {
    res = await fetch('/api' + path, init);
  } catch (e) {
    throw new ApiError('Cannot reach the server. Is the application running?', 0, {});
  }
  if (res.status === 204) return null;
  let data = null;
  const text = await res.text();
  if (text) { try { data = JSON.parse(text); } catch (e) { data = null; } }
  if (!res.ok) {
    throw new ApiError((data && data.message) || ('Request failed (' + res.status + ')'), res.status, (data && data.errors) || {});
  }
  return data;
}

/* ---------- formatting ---------- */
function esc(value) {
  return String(value == null ? '' : value).replace(/[&<>"']/g, function (c) {
    return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
  });
}
function fmtDateTime(iso) {
  if (!iso) return '-';
  const d = new Date(iso);
  return d.toLocaleString([], { day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit', second: '2-digit' });
}
function fmtTime(iso) {
  if (!iso) return '-';
  return new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}
function fmtDuration(totalSeconds) {
  totalSeconds = Math.max(0, Math.floor(totalSeconds || 0));
  const h = Math.floor(totalSeconds / 3600);
  const m = Math.floor((totalSeconds % 3600) / 60);
  const s = totalSeconds % 60;
  if (h > 0) return h + 'h ' + String(m).padStart(2, '0') + 'm';
  return m + 'm ' + String(s).padStart(2, '0') + 's';
}
function fmtMinutes(min) {
  return (min || 0).toFixed(1) + ' min';
}
function levelBadge(level) {
  const info = LEVELS[level] || { label: level };
  return '<span class="badge lv-' + esc(level) + '">' + esc(info.label) + '</span>';
}
function priorityBadge(priority) {
  return '<span class="pbadge pb-' + esc(priority) + '" title="Priority ' + esc(priority) + ' (1 = most urgent)">P' + esc(priority) + '</span>';
}
function statusBadge(status) {
  return '<span class="st st-' + esc(status) + '">' + esc(STATUS_LABEL[status] || status) + '</span>';
}
/** Waiting time that ticks every second (see startLiveTimers). */
function liveWait(patient) {
  if (patient.status === 'WAITING') {
    return '<span class="num" data-since="' + esc(patient.arrivalTime) + '">' + fmtDuration(patient.waitingSeconds) + '</span>';
  }
  return '<span class="num">' + fmtDuration(patient.waitingSeconds) + '</span>';
}
function startLiveTimers() {
  setInterval(function () {
    document.querySelectorAll('[data-since]').forEach(function (el) {
      el.textContent = fmtDuration((Date.now() - new Date(el.dataset.since).getTime()) / 1000);
    });
  }, 1000);
}
function toLocalInput(date) {
  const p = function (n) { return String(n).padStart(2, '0'); };
  return date.getFullYear() + '-' + p(date.getMonth() + 1) + '-' + p(date.getDate()) + 'T' + p(date.getHours()) + ':' + p(date.getMinutes());
}
function levelOptions(selected, withPlaceholder) {
  let html = withPlaceholder ? '<option value="">Select level...</option>' : '';
  LEVEL_ORDER.forEach(function (key) {
    html += '<option value="' + key + '"' + (key === selected ? ' selected' : '') + '>' +
      LEVELS[key].label + ' (Priority ' + LEVELS[key].priority + ')</option>';
  });
  return html;
}

/* ---------- toasts ---------- */
function toast(message, type) {
  let box = document.getElementById('toasts');
  if (!box) {
    box = document.createElement('div');
    box.id = 'toasts';
    box.className = 'toasts';
    document.body.appendChild(box);
  }
  const el = document.createElement('div');
  el.className = 'toast ' + (type || 'info');
  el.textContent = message;
  box.appendChild(el);
  setTimeout(function () { el.remove(); }, type === 'error' ? 6000 : 4000);
}

/* ---------- modal ---------- */
/**
 * openModal({title, body (html string or Node), actions:[{label, cls, onClick}], wide})
 * onClick may be async; return false to keep the dialog open.
 */
function openModal(opts) {
  const overlay = document.createElement('div');
  overlay.className = 'modal-overlay';
  const box = document.createElement('div');
  box.className = 'modal' + (opts.wide ? ' wide' : '');
  box.setAttribute('role', 'dialog');
  box.setAttribute('aria-modal', 'true');
  box.innerHTML = '<div class="modal-head"><h3></h3><button class="modal-x" aria-label="Close">&times;</button></div>' +
    '<div class="modal-body"></div><div class="modal-foot"></div>';
  box.querySelector('h3').textContent = opts.title || '';
  const bodyEl = box.querySelector('.modal-body');
  if (typeof opts.body === 'string') bodyEl.innerHTML = opts.body; else if (opts.body) bodyEl.appendChild(opts.body);

  function close() {
    overlay.remove();
    document.removeEventListener('keydown', onKey);
  }
  function onKey(e) { if (e.key === 'Escape') close(); }
  document.addEventListener('keydown', onKey);

  const foot = box.querySelector('.modal-foot');
  (opts.actions || [{ label: 'Close', cls: 'btn-ghost' }]).forEach(function (action) {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'btn ' + (action.cls || '');
    btn.textContent = action.label;
    btn.addEventListener('click', async function () {
      btn.disabled = true;
      let keepOpen = false;
      try {
        if (action.onClick) keepOpen = (await action.onClick({ close: close, body: bodyEl })) === false;
      } finally {
        btn.disabled = false;
      }
      if (!keepOpen) close();
    });
    foot.appendChild(btn);
  });

  box.querySelector('.modal-x').addEventListener('click', close);
  overlay.addEventListener('mousedown', function (e) { if (e.target === overlay) close(); });
  overlay.appendChild(box);
  document.body.appendChild(overlay);
  const firstInput = box.querySelector('input, select, textarea');
  if (firstInput) firstInput.focus();
  return { close: close, body: bodyEl };
}

function confirmDialog(title, message, confirmLabel, danger) {
  return new Promise(function (resolve) {
    let answered = false;
    const m = openModal({
      title: title,
      body: '<p>' + esc(message) + '</p>',
      actions: [
        { label: 'Cancel', cls: 'btn-ghost', onClick: function () { answered = true; resolve(false); } },
        { label: confirmLabel || 'Confirm', cls: danger ? 'btn-danger' : '', onClick: function () { answered = true; resolve(true); } }
      ]
    });
    // closing with X / ESC / backdrop counts as "no"
    const observer = new MutationObserver(function () {
      if (!document.body.contains(m.body)) { observer.disconnect(); if (!answered) resolve(false); }
    });
    observer.observe(document.body, { childList: true, subtree: true });
  });
}

/* ---------- patient form (register / insert / edit) ---------- */
function buildPatientForm(mode, patient) {
  const edit = mode === 'edit';
  const p = patient || {};
  const form = document.createElement('form');
  form.className = 'form-grid';
  form.noValidate = true;
  const f = function (label, name, control, required, full) {
    return '<div class="field' + (full ? ' full' : '') + '" data-field="' + name + '"><label>' + label +
      (required ? ' <span class="req">*</span>' : '') + '</label>' + control + '<div class="err" data-err="' + name + '"></div></div>';
  };
  let html = '';
  if (!edit) html += f('Patient ID', 'id', '<input name="id" maxlength="15" placeholder="e.g. P011" autocomplete="off">', true);
  html += f('Patient name', 'name', '<input name="name" maxlength="60" placeholder="Full name" value="' + esc(p.name || '') + '">', true);
  html += f('Age', 'age', '<input name="age" type="number" min="0" max="120" step="1" placeholder="Years" value="' + esc(p.age == null ? '' : p.age) + '">', true);
  html += f('Gender', 'gender',
    '<select name="gender"><option value="">Select...</option>' +
    ['Male', 'Female', 'Other'].map(function (g) { return '<option' + (p.gender === g ? ' selected' : '') + '>' + g + '</option>'; }).join('') + '</select>', true);
  html += f('Phone number', 'phone', '<input name="phone" maxlength="20" placeholder="10-13 digits" value="' + esc(p.phone || '') + '">', true);
  if (!edit) {
    html += f('Emergency level', 'emergencyLevel', '<select name="emergencyLevel">' + levelOptions('', true) + '</select>', true);
    html += f('Arrival time', 'arrivalTime', '<input name="arrivalTime" type="datetime-local" value="' + toLocalInput(new Date()) + '">', false);
  }
  html += f('Assigned doctor (optional)', 'assignedDoctor', '<input name="assignedDoctor" maxlength="60" placeholder="e.g. Dr. Mehta" value="' + esc(p.assignedDoctor || '') + '">', false);
  html += f('Symptoms', 'symptoms', '<textarea name="symptoms" maxlength="500" placeholder="Describe the symptoms">' + esc(p.symptoms || '') + '</textarea>', true, true);
  form.innerHTML = html;
  return form;
}
function readPatientForm(form) {
  const v = function (name) { const el = form.elements[name]; return el ? el.value : undefined; };
  const ageText = v('age');
  const data = {
    name: v('name'), age: ageText === '' || ageText === undefined ? null : Number(ageText),
    gender: v('gender'), phone: v('phone'), symptoms: v('symptoms'), assignedDoctor: v('assignedDoctor')
  };
  if (form.elements.id) data.id = v('id');
  if (form.elements.emergencyLevel) data.emergencyLevel = v('emergencyLevel');
  if (form.elements.arrivalTime) data.arrivalTime = v('arrivalTime');
  return data;
}
/** Show server-side validation messages under the matching fields. */
function showFormErrors(form, errors) {
  form.querySelectorAll('.err').forEach(function (e) { e.textContent = ''; });
  form.querySelectorAll('.field').forEach(function (e) { e.classList.remove('invalid'); });
  Object.keys(errors || {}).forEach(function (key) {
    const slot = form.querySelector('[data-err="' + key + '"]');
    if (slot) {
      slot.textContent = errors[key];
      slot.parentElement.classList.add('invalid');
    }
  });
}

/* ---------- shared patient actions (used by several pages) ---------- */
function afterChange() {
  if (typeof window.pageRefresh === 'function') window.pageRefresh();
}

function detailsHtml(p) {
  const rows = [
    ['Patient ID', '<strong>' + esc(p.id) + '</strong>'],
    ['Name', esc(p.name)],
    ['Age / Gender', esc(p.age) + ' / ' + esc(p.gender)],
    ['Phone', esc(p.phone)],
    ['Emergency level', levelBadge(p.emergencyLevel) + ' ' + priorityBadge(p.priority)],
    ['Symptoms', esc(p.symptoms)],
    ['Status', statusBadge(p.status)],
    ['Arrival time', esc(fmtDateTime(p.arrivalTime))],
    ['Waiting time', liveWait(p)],
    ['Doctor', p.assignedDoctor ? esc(p.assignedDoctor) : '<span class="hint">Unassigned</span>'],
    ['Treatment started', p.treatmentStartTime ? esc(fmtDateTime(p.treatmentStartTime)) : '<span class="hint">Not started</span>'],
    ['Discharged at', p.dischargeTime ? esc(fmtDateTime(p.dischargeTime)) : '<span class="hint">-</span>'],
    ['Treatment duration', p.treatmentSeconds != null ? esc(fmtDuration(p.treatmentSeconds)) : '<span class="hint">-</span>'],
    ['Treatment notes', p.treatmentNotes ? esc(p.treatmentNotes) : '<span class="hint">None recorded</span>']
  ];
  return '<dl class="details">' + rows.map(function (r) { return '<dt>' + r[0] + '</dt><dd>' + r[1] + '</dd>'; }).join('') + '</dl>';
}

function showPatientModal(patient, title) {
  openModal({ title: title || ('Patient ' + patient.id), body: detailsHtml(patient), wide: true });
}

async function treatNext() {
  try {
    const patient = await api('/queue/treat-next', { method: 'POST' });
    toast('Treating ' + patient.id + ' (' + patient.emergencyLabel + ') - removed from the heap with extractMin()', 'success');
    showPatientModal(patient, 'Now treating: ' + patient.name + ' (' + patient.id + ')');
    afterChange();
  } catch (e) {
    toast(e.message, 'error');
  }
}

function openPriorityModal(patient) {
  const body = document.createElement('div');
  body.innerHTML = '<p>Patient <strong>' + esc(patient.id) + ' - ' + esc(patient.name) + '</strong> is currently ' +
    levelBadge(patient.emergencyLevel) + ' ' + priorityBadge(patient.priority) + '.</p>' +
    '<div class="field"><label>New emergency level</label><select name="level">' + levelOptions(patient.emergencyLevel, false) + '</select>' +
    '<div class="err" data-err="emergencyLevel"></div></div>' +
    '<p class="hint" style="margin-top:12px">The patient is re-positioned inside the heap with heapify-up / heapify-down, O(log n). The list is never re-sorted.</p>';
  openModal({
    title: 'Update priority',
    body: body,
    actions: [
      { label: 'Cancel', cls: 'btn-ghost' },
      {
        label: 'Update priority',
        onClick: async function () {
          try {
            const r = await api('/patients/' + encodeURIComponent(patient.id) + '/priority',
              { method: 'PUT', body: { emergencyLevel: body.querySelector('select').value } });
            if (!r.changed) {
              toast('Priority is unchanged.', 'info');
            } else {
              toast(patient.id + ': ' + LEVELS[r.previousLevel].label + ' -> ' + LEVELS[r.newLevel].label +
                '. Heap index ' + r.previousHeapIndex + ' -> ' + r.newHeapIndex + ', queue position now #' + r.newQueuePosition, 'success');
            }
            afterChange();
          } catch (e) {
            body.querySelector('[data-err]').textContent = e.message;
            return false;
          }
        }
      }
    ]
  });
}

function openDischargeModal(patient) {
  const body = document.createElement('div');
  body.innerHTML = '<p>Discharge <strong>' + esc(patient.id) + ' - ' + esc(patient.name) + '</strong> and mark the visit as completed.</p>' +
    '<div class="form-grid">' +
    '<div class="field full"><label>Doctor (optional)</label><input name="doctor" maxlength="60" value="' + esc(patient.assignedDoctor || '') + '" placeholder="e.g. Dr. Mehta"></div>' +
    '<div class="field full"><label>Treatment notes (optional)</label><textarea name="notes" maxlength="500" placeholder="Diagnosis, medication, follow-up..."></textarea>' +
    '<div class="err" data-err="x"></div></div></div>';
  openModal({
    title: 'Discharge patient',
    body: body,
    actions: [
      { label: 'Cancel', cls: 'btn-ghost' },
      {
        label: 'Discharge',
        onClick: async function () {
          try {
            await api('/patients/' + encodeURIComponent(patient.id) + '/discharge', {
              method: 'POST',
              body: { assignedDoctor: body.querySelector('[name=doctor]').value, treatmentNotes: body.querySelector('[name=notes]').value }
            });
            toast(patient.id + ' discharged and moved to Patient History.', 'success');
            afterChange();
          } catch (e) {
            body.querySelector('[data-err]').textContent = e.message;
            return false;
          }
        }
      }
    ]
  });
}

function openEditModal(patient) {
  const form = buildPatientForm('edit', patient);
  openModal({
    title: 'Edit ' + patient.id,
    body: form,
    wide: true,
    actions: [
      { label: 'Cancel', cls: 'btn-ghost' },
      {
        label: 'Save changes',
        onClick: async function () {
          try {
            await api('/patients/' + encodeURIComponent(patient.id), { method: 'PUT', body: readPatientForm(form) });
            toast('Patient ' + patient.id + ' updated.', 'success');
            afterChange();
          } catch (e) {
            showFormErrors(form, e.errors);
            toast(Object.keys(e.errors).length ? 'Please fix the highlighted fields.' : e.message, 'error');
            return false;
          }
        }
      }
    ]
  });
}

/** Register dialog (used by the DSA Visualization page "Insert Patient" button). */
function openInsertModal() {
  const form = buildPatientForm('create');
  openModal({
    title: 'Insert patient into the heap',
    body: form,
    wide: true,
    actions: [
      { label: 'Cancel', cls: 'btn-ghost' },
      {
        label: 'Insert',
        onClick: async function () {
          try {
            const created = await api('/patients', { method: 'POST', body: readPatientForm(form) });
            toast('Inserted ' + created.id + ' (' + created.emergencyLabel + ') into the HashMap and the heap.', 'success');
            afterChange();
          } catch (e) {
            showFormErrors(form, e.errors);
            toast(Object.keys(e.errors).length ? 'Please fix the highlighted fields.' : e.message, 'error');
            return false;
          }
        }
      }
    ]
  });
}

async function deletePatientAction(patient) {
  const ok = await confirmDialog('Delete patient',
    'Delete ' + patient.id + ' - ' + patient.name + '? ' + (patient.status === 'WAITING' ? 'They will be removed from the queue (heap) and from the records (HashMap).' : 'The record will be removed permanently.'),
    'Delete', true);
  if (!ok) return;
  try {
    await api('/patients/' + encodeURIComponent(patient.id), { method: 'DELETE' });
    toast(patient.id + ' deleted.', 'success');
    afterChange();
  } catch (e) {
    toast(e.message, 'error');
  }
}

async function loadDemoData() {
  try {
    const r = await api('/demo/load', { method: 'POST' });
    toast(r.message, r.added ? 'success' : 'info');
    afterChange();
  } catch (e) { toast(e.message, 'error'); }
}

async function resetSystem() {
  const ok = await confirmDialog('Reset system', 'Delete ALL patients and empty the heap and the HashMap?', 'Reset everything', true);
  if (!ok) return;
  try {
    await api('/reset', { method: 'POST' });
    toast('All data cleared.', 'success');
    afterChange();
  } catch (e) { toast(e.message, 'error'); }
}

function showLoadError(container, e) {
  container.innerHTML = '<div class="error-box">' + esc(e.message) + '</div>';
}

/** Patient action buttons for a table row (data-action handled by bindRowActions). */
function rowButtons(p, opts) {
  opts = opts || {};
  let html = '<button class="btn btn-sm btn-ghost" data-action="view" data-id="' + esc(p.id) + '">View</button>';
  if (opts.edit) html += '<button class="btn btn-sm btn-ghost" data-action="edit" data-id="' + esc(p.id) + '">Edit</button>';
  if (p.status === 'WAITING') html += '<button class="btn btn-sm btn-soft" data-action="priority" data-id="' + esc(p.id) + '">Priority</button>';
  if (p.status === 'IN_TREATMENT') html += '<button class="btn btn-sm" data-action="discharge" data-id="' + esc(p.id) + '">Discharge</button>';
  if (opts.remove !== false) html += '<button class="btn btn-sm btn-danger" data-action="delete" data-id="' + esc(p.id) + '">' + (p.status === 'WAITING' ? 'Remove' : 'Delete') + '</button>';
  return '<div class="actions">' + html + '</div>';
}
/** Wire up the buttons produced by rowButtons(); patientsById maps id -> patient. */
function bindRowActions(container, patientsById) {
  container.querySelectorAll('[data-action]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      const p = patientsById[btn.dataset.id];
      if (!p) return;
      switch (btn.dataset.action) {
        case 'view': showPatientModal(p); break;
        case 'edit': openEditModal(p); break;
        case 'priority': openPriorityModal(p); break;
        case 'discharge': openDischargeModal(p); break;
        case 'delete': deletePatientAction(p); break;
      }
    });
  });
}
function indexById(list, getter) {
  const map = {};
  list.forEach(function (item) { const p = getter ? getter(item) : item; map[p.id] = p; });
  return map;
}

/* ---------- layout (sidebar + top bar) ---------- */
const ICONS = {
  dashboard: '<rect x="3" y="3" width="7" height="9"/><rect x="14" y="3" width="7" height="5"/><rect x="14" y="12" width="7" height="9"/><rect x="3" y="16" width="7" height="5"/>',
  register: '<path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M19 8v6M22 11h-6"/>',
  queue: '<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>',
  patients: '<path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75"/>',
  search: '<circle cx="11" cy="11" r="8"/><path d="M21 21l-4.35-4.35"/>',
  viz: '<circle cx="12" cy="5" r="2.5"/><circle cx="6" cy="19" r="2.5"/><circle cx="18" cy="19" r="2.5"/><path d="M12 7.5v3M12 10.5l-6 6M12 10.5l6 6"/>',
  history: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
  stats: '<path d="M4 20V10M10 20V4M16 20v-8M22 20H2"/>'
};
const NAV = [
  ['dashboard', 'index.html', 'Dashboard'],
  ['register', 'register.html', 'Register Patient'],
  ['queue', 'queue.html', 'Emergency Queue'],
  ['patients', 'patients.html', 'All Patients'],
  ['search', 'search.html', 'Search Patient'],
  ['viz', 'visualization.html', 'DSA Visualization'],
  ['history', 'history.html', 'Patient History'],
  ['stats', 'statistics.html', 'Statistics']
];

function initLayout() {
  const page = document.body.dataset.page;
  const title = document.body.dataset.title || '';
  const subtitle = document.body.dataset.subtitle || '';
  const sidebar = document.getElementById('sidebar');
  const topbar = document.getElementById('topbar');
  if (!sidebar || !topbar) return;

  sidebar.innerHTML =
    '<div class="brand"><div class="brand-logo"><svg viewBox="0 0 24 24"><path d="M12 5v14M5 12h14"/></svg></div>' +
    '<div class="brand-text"><strong>City Hospital</strong><span>Emergency Queue System</span></div></div>' +
    '<nav class="nav">' + NAV.map(function (n) {
      return '<a href="' + n[1] + '"' + (n[0] === page ? ' class="active" aria-current="page"' : '') + '>' +
        '<svg viewBox="0 0 24 24">' + ICONS[n[0]] + '</svg><span>' + n[2] + '</span></a>';
    }).join('') + '</nav>' +
    '<div class="sidebar-foot">' +
    '<button class="btn btn-soft" id="btnDemo">Load Demo Data</button>' +
    '<button class="btn btn-ghost" id="btnReset">Reset System</button>' +
    '<small>Custom MinHeap + Priority Queue + HashMap. No database.</small></div>';

  topbar.innerHTML =
    '<button class="menu-btn" id="menuBtn" aria-label="Open menu"><svg viewBox="0 0 24 24"><path d="M3 6h18M3 12h18M3 18h18"/></svg></button>' +
    '<div><h1>' + esc(title) + '</h1><div class="sub">' + esc(subtitle) + '</div></div><div class="spacer"></div>' +
    '<div class="clock" id="clock"></div>';

  document.getElementById('btnDemo').addEventListener('click', loadDemoData);
  document.getElementById('btnReset').addEventListener('click', resetSystem);
  document.getElementById('menuBtn').addEventListener('click', function () { document.body.classList.toggle('nav-open'); });
  const scrim = document.getElementById('scrim');
  if (scrim) scrim.addEventListener('click', function () { document.body.classList.remove('nav-open'); });

  const clock = document.getElementById('clock');
  const tick = function () { clock.textContent = new Date().toLocaleString([], { weekday: 'short', day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit', second: '2-digit' }); };
  tick();
  setInterval(tick, 1000);
  startLiveTimers();
}
initLayout();

/* ---------- small shared renderers ---------- */
function legendHtml() {
  return LEVEL_ORDER.map(function (k) {
    return '<div class="legend-row">' + priorityBadge(LEVELS[k].priority) + levelBadge(k) + '</div>';
  }).join('');
}
function fillLegend() {
  document.querySelectorAll('#legend').forEach(function (el) { el.innerHTML = legendHtml(); });
}
function fillLevelFilter(select, label) {
  select.innerHTML = '<option value="">' + (label || 'All levels') + '</option>' +
    LEVEL_ORDER.map(function (k) { return '<option value="' + k + '">' + LEVELS[k].label + '</option>'; }).join('');
}
/** In-treatment table, shared by the dashboard and the queue page. */
function renderInTreatment(container, patients) {
  if (!patients.length) {
    container.innerHTML = '<div class="empty">Nobody is being treated right now.</div>';
    return;
  }
  container.innerHTML = '<div class="table-wrap"><table><thead><tr><th>ID</th><th>Name</th><th>Level</th><th>Treatment started</th><th>Waited</th><th>Doctor</th><th>Action</th></tr></thead><tbody>' +
    patients.map(function (p) {
      return '<tr><td><b>' + esc(p.id) + '</b></td><td>' + esc(p.name) + '</td><td>' + levelBadge(p.emergencyLevel) + '</td><td>' + esc(fmtTime(p.treatmentStartTime)) +
        '</td><td>' + liveWait(p) + '</td><td>' + (p.assignedDoctor ? esc(p.assignedDoctor) : '<span class="hint">Unassigned</span>') + '</td><td>' + rowButtons(p, { remove: false }) + '</td></tr>';
    }).join('') + '</tbody></table></div>';
  bindRowActions(container, indexById(patients));
}
fillLegend();
