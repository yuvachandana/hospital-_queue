/* Patient History page: completed patients with search / filter */
const tableEl = document.getElementById('table');
const q = document.getElementById('q');
const levelFilter = document.getElementById('levelFilter');
fillLevelFilter(levelFilter);

async function refresh() {
  const params = new URLSearchParams({ status: 'COMPLETED' });
  if (q.value.trim()) params.set('q', q.value.trim());
  if (levelFilter.value) params.set('level', levelFilter.value);
  try {
    const list = await api('/patients?' + params.toString());
    if (!list.length) {
      tableEl.innerHTML = '<div class="empty">No discharged patients yet. Treat a patient from the queue, then discharge them.</div>';
      return;
    }
    tableEl.innerHTML = '<div class="table-wrap"><table><thead><tr><th>ID</th><th>Name</th><th>Level</th><th>Arrival</th><th>Waited</th><th>Treatment time</th><th>Doctor</th><th>Status</th><th></th></tr></thead><tbody>' +
      list.map(function (p) {
        return '<tr><td><b>' + esc(p.id) + '</b></td><td>' + esc(p.name) + '</td><td>' + levelBadge(p.emergencyLevel) + '</td><td>' + esc(fmtDateTime(p.arrivalTime)) +
          '</td><td>' + liveWait(p) + '</td><td>' + esc(fmtDateTime(p.treatmentStartTime)) + ' &rarr; ' + esc(fmtTime(p.dischargeTime)) + ' <span class="hint">(' + esc(fmtDuration(p.treatmentSeconds)) + ')</span>' +
          '</td><td>' + (p.assignedDoctor ? esc(p.assignedDoctor) : '<span class="hint">Unassigned</span>') + '</td><td>' + statusBadge(p.status) +
          '</td><td><button class="btn btn-sm btn-ghost" data-action="view" data-id="' + esc(p.id) + '">Details</button></td></tr>';
      }).join('') + '</tbody></table></div>';
    bindRowActions(tableEl, indexById(list));
  } catch (e) {
    showLoadError(tableEl, e);
  }
}
window.pageRefresh = refresh;
let timer = null;
q.addEventListener('input', function () { clearTimeout(timer); timer = setTimeout(refresh, 250); });
levelFilter.addEventListener('change', refresh);
refresh();
