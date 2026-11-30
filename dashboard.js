/* Dashboard: statistics cards, next patient, mini queue, in-treatment list */
const el = {
  stats: document.getElementById('stats'),
  next: document.getElementById('nextCard'),
  mini: document.getElementById('miniQueue'),
  treating: document.getElementById('inTreatment')
};

function card(label, value, cls, hint) {
  return '<div class="stat ' + cls + '"><div class="label">' + label + '</div><div class="value">' + value + '</div><div class="hint">' + hint + '</div></div>';
}

async function refresh() {
  try {
    const [stats, queue, treating] = await Promise.all([
      api('/statistics'), api('/queue'), api('/patients?status=IN_TREATMENT')
    ]);
    el.stats.innerHTML =
      card('Total patients', stats.totalPatients, '', 'All registered records') +
      card('Waiting', stats.waiting, 's-wait', 'Currently in the heap') +
      card('Critical (waiting)', stats.criticalWaiting, 's-critical', 'Priority 1') +
      card('Emergency (waiting)', stats.emergencyWaiting, 's-emergency', 'Priority 2') +
      card('In treatment', stats.inTreatment, 's-treat', 'Being treated now') +
      card('Completed', stats.completed, 's-done', 'Discharged');

    if (queue.length) {
      const p = queue[0].patient;
      el.next.innerHTML = '<div class="next-card"><div class="who"><div class="big">' + esc(p.id) + ' - ' + esc(p.name) + '</div>' +
        '<div>' + levelBadge(p.emergencyLevel) + ' ' + priorityBadge(p.priority) + '</div>' +
        '<div class="small">' + esc(p.symptoms) + '</div><div class="small">Waiting: ' + liveWait(p) + '</div></div>' +
        '<button class="btn btn-lg btn-treat" id="btnTreat">Treat Next Patient</button></div>';
      document.getElementById('btnTreat').addEventListener('click', treatNext);
    } else {
      el.next.innerHTML = '<div class="empty">The queue is empty. <a href="register.html">Register a patient</a> or use <b>Load Demo Data</b>.</div>';
    }

    if (queue.length) {
      el.mini.innerHTML = '<div class="table-wrap"><table><thead><tr><th>#</th><th>ID</th><th>Name</th><th>Level</th><th>Priority</th><th>Waiting</th></tr></thead><tbody>' +
        queue.slice(0, 5).map(function (e) {
          const p = e.patient;
          return '<tr class="' + (e.position === 1 ? 'next-up' : '') + '"><td class="pos">' + e.position + '</td><td><b>' + esc(p.id) + '</b></td><td>' + esc(p.name) +
            '</td><td>' + levelBadge(p.emergencyLevel) + '</td><td>' + priorityBadge(p.priority) + '</td><td>' + liveWait(p) + '</td></tr>';
        }).join('') + '</tbody></table></div>';
    } else {
      el.mini.innerHTML = '<div class="empty">No patients are waiting.</div>';
    }
    renderInTreatment(el.treating, treating);
  } catch (e) {
    showLoadError(el.stats, e);
  }
}
window.pageRefresh = refresh;
refresh();
setInterval(refresh, 15000);
