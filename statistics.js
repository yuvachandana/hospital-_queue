/* Statistics page */
const COLORS = { WAITING: '#e0a800', IN_TREATMENT: '#1c7ed6', COMPLETED: '#2b8a3e' };

function card(label, value, cls, hint) {
  return '<div class="stat ' + cls + '"><div class="label">' + label + '</div><div class="value">' + value + '</div><div class="hint">' + hint + '</div></div>';
}

async function refresh() {
  try {
    const s = await api('/statistics');
    document.getElementById('cards').innerHTML =
      card('Total patients', s.totalPatients, '', 'All registered') +
      card('Critical', s.byLevelAll.CRITICAL, 's-critical', 'Priority 1') +
      card('Emergency', s.byLevelAll.EMERGENCY, 's-emergency', 'Priority 2') +
      card('Urgent', s.byLevelAll.URGENT, 's-wait', 'Priority 3') +
      card('Semi-Urgent', s.byLevelAll.SEMI_URGENT, 's-treat', 'Priority 4') +
      card('Normal', s.byLevelAll.NORMAL, 's-done', 'Priority 5') +
      card('Avg wait (treated)', fmtMinutes(s.averageWaitMinutesTreated), '', 'Arrival to start of treatment') +
      card('Avg wait (waiting now)', fmtMinutes(s.averageCurrentWaitMinutes), 's-wait', 'Longest: ' + fmtMinutes(s.longestCurrentWaitMinutes)) +
      card('Avg treatment time', fmtMinutes(s.averageTreatmentMinutes), 's-done', 'Completed patients');

    const max = Math.max(1, s.totalPatients);
    document.getElementById('levelBars').innerHTML = LEVEL_ORDER.map(function (k) {
      const n = s.byLevelAll[k];
      return '<div class="bar-row"><div>' + levelBadge(k) + '</div><div class="bar-track"><div class="bar-fill bf-' + k + '" style="width:' + (n / max * 100) + '%"></div></div><div class="num"><b>' + n + '</b></div></div>';
    }).join('') + '<p class="hint">Total: ' + s.totalPatients + ' patients. Waiting right now by level: ' +
      LEVEL_ORDER.map(function (k) { return LEVELS[k].label + ' ' + s.byLevelWaiting[k]; }).join(', ') + '.</p>';

    const total = Math.max(1, s.totalPatients);
    const parts = [['WAITING', s.waiting], ['IN_TREATMENT', s.inTreatment], ['COMPLETED', s.completed]];
    document.getElementById('statusBar').innerHTML = '<div class="stack" role="img" aria-label="Status distribution">' +
      parts.map(function (p) { return '<div style="width:' + (p[1] / total * 100) + '%;background:' + COLORS[p[0]] + '" title="' + STATUS_LABEL[p[0]] + ': ' + p[1] + '"></div>'; }).join('') + '</div>' +
      '<div style="margin-top:12px">' + parts.map(function (p) {
        return '<div style="margin-bottom:6px"><span class="dot" style="background:' + COLORS[p[0]] + '"></span>' + STATUS_LABEL[p[0]] + ': <b>' + p[1] + '</b></div>';
      }).join('') + '</div>';
  } catch (e) {
    showLoadError(document.getElementById('cards'), e);
  }
}
window.pageRefresh = refresh;
refresh();
setInterval(refresh, 15000);
