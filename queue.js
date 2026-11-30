/* Emergency Queue page */
const tableEl = document.getElementById('queueTable');
const nextInfo = document.getElementById('nextInfo');
const noteEl = document.getElementById('queueNote');
const levelFilter = document.getElementById('levelFilter');
fillLevelFilter(levelFilter);

async function refresh() {
  try {
    const [queue, treating] = await Promise.all([api('/queue'), api('/patients?status=IN_TREATMENT')]);
    const btn = document.getElementById('btnTreat');
    btn.disabled = queue.length === 0;

    if (queue.length) {
      const p = queue[0].patient;
      nextInfo.innerHTML = '<div class="small">Next to be treated (heap root)</div><div class="big">' + esc(p.id) + ' - ' + esc(p.name) + '</div>' +
        '<div>' + levelBadge(p.emergencyLevel) + ' ' + priorityBadge(p.priority) + ' <span class="small">' + esc(p.symptoms) + '</span></div>';
    } else {
      nextInfo.innerHTML = '<div class="big">Queue is empty</div><div class="small">No patients are waiting for treatment.</div>';
    }
    noteEl.innerHTML = 'Heap size: <b>' + queue.length + '</b>. Order = priority (1 is most urgent), then earlier arrival first. The list is produced by repeated <code>extractMin()</code> on a copy of the heap, never by sorting the patient list.';

    const wanted = levelFilter.value;
    const rows = queue.filter(function (e) { return !wanted || e.patient.emergencyLevel === wanted; });
    if (!rows.length) {
      tableEl.innerHTML = '<div class="empty">' + (queue.length ? 'No waiting patients with this level.' : 'No patients are waiting. Register a patient or load the demo data.') + '</div>';
    } else {
      tableEl.innerHTML = '<div class="table-wrap"><table><thead><tr><th>#</th><th>Patient ID</th><th>Name</th><th>Age</th><th>Level</th><th>Priority</th><th>Symptoms</th><th>Arrival</th><th>Waiting</th><th>Action</th></tr></thead><tbody>' +
        rows.map(function (e) {
          const p = e.patient;
          return '<tr class="' + (e.position === 1 ? 'next-up' : '') + '"><td class="pos">' + e.position + '</td><td><b>' + esc(p.id) + '</b></td><td>' + esc(p.name) +
            '</td><td>' + esc(p.age) + '</td><td>' + levelBadge(p.emergencyLevel) + '</td><td>' + priorityBadge(p.priority) + '</td><td class="sym">' + esc(p.symptoms) +
            '</td><td>' + esc(fmtTime(p.arrivalTime)) + '</td><td>' + liveWait(p) + '</td><td>' + rowButtons(p) + '</td></tr>';
        }).join('') + '</tbody></table></div>';
      bindRowActions(tableEl, indexById(rows, function (e) { return e.patient; }));
    }
    renderInTreatment(document.getElementById('inTreatment'), treating);
  } catch (e) {
    showLoadError(tableEl, e);
  }
}
window.pageRefresh = refresh;
document.getElementById('btnTreat').addEventListener('click', treatNext);
document.getElementById('btnRefresh').addEventListener('click', refresh);
levelFilter.addEventListener('change', refresh);
refresh();
setInterval(refresh, 15000);
