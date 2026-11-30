/* All Patients page */
const tableEl = document.getElementById('table');
const q = document.getElementById('q');
const statusFilter = document.getElementById('statusFilter');
const levelFilter = document.getElementById('levelFilter');
fillLevelFilter(levelFilter);

async function refresh() {
  const params = new URLSearchParams();
  if (q.value.trim()) params.set('q', q.value.trim());
  if (statusFilter.value) params.set('status', statusFilter.value);
  if (levelFilter.value) params.set('level', levelFilter.value);
  try {
    const list = await api('/patients' + (params.toString() ? '?' + params.toString() : ''));
    if (!list.length) {
      tableEl.innerHTML = '<div class="empty">No patients match. Register one or use <b>Load Demo Data</b>.</div>';
      return;
    }
    tableEl.innerHTML = '<div class="table-wrap"><table><thead><tr><th>ID</th><th>Name</th><th>Age / Gender</th><th>Level</th><th>Status</th><th>Arrival</th><th>Doctor</th><th>Actions</th></tr></thead><tbody>' +
      list.map(function (p) {
        return '<tr><td><b>' + esc(p.id) + '</b></td><td>' + esc(p.name) + '</td><td>' + esc(p.age) + ' / ' + esc(p.gender) + '</td><td>' + levelBadge(p.emergencyLevel) + ' ' + priorityBadge(p.priority) +
          '</td><td>' + statusBadge(p.status) + '</td><td>' + esc(fmtDateTime(p.arrivalTime)) + '</td><td>' + (p.assignedDoctor ? esc(p.assignedDoctor) : '<span class="hint">Unassigned</span>') +
          '</td><td>' + rowButtons(p, { edit: true }) + '</td></tr>';
      }).join('') + '</tbody></table></div>';
    bindRowActions(tableEl, indexById(list));
  } catch (e) {
    showLoadError(tableEl, e);
  }
}
window.pageRefresh = refresh;
let timer = null;
q.addEventListener('input', function () { clearTimeout(timer); timer = setTimeout(refresh, 250); });
statusFilter.addEventListener('change', refresh);
levelFilter.addEventListener('change', refresh);
refresh();
