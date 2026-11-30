/* DSA Visualization: draws the REAL heap array as a tree + array, and the HashMap table */
const LEVEL_COLORS = {
  CRITICAL: ['#fde8ea', '#d62839'], EMERGENCY: ['#fff0e6', '#e8590c'], URGENT: ['#fff6d6', '#b88700'],
  SEMI_URGENT: ['#e7f1fc', '#1c7ed6'], NORMAL: ['#e6f5ea', '#2b8a3e']
};
let highlight = [];        // keys to glow after an operation
let rootGlow = false;      // peek highlight

/* ---------- pipeline explanation ---------- */
function renderFlow() {
  const steps = [
    ['Patient Registration', 'form + validation', ''],
    ['Patient Record', 'Patient object', ''],
    ['HashMap', 'ID &rarr; record, O(1)', 'ds'],
    ['Priority Assignment', 'level &rarr; 1..5', ''],
    ['Custom Priority Queue', 'PatientPriorityQueue', 'ds'],
    ['Custom Heap', 'MinHeap, insert O(log n)', 'ds'],
    ['Highest Priority Patient', 'root, peek O(1)', 'hot'],
    ['Treatment', 'extractMin O(log n)', 'hot']
  ];
  document.getElementById('flow').innerHTML = steps.map(function (s, i) {
    return (i ? '<div class="flow-arrow" aria-hidden="true">&rarr;</div>' : '') +
      '<div class="flow-step ' + s[2] + '"><strong>' + s[0] + '</strong><span>' + s[1] + '</span></div>';
  }).join('');
}

/* ---------- heap tree (SVG) ---------- */
function drawTree(nodes) {
  const box = document.getElementById('tree');
  if (!nodes.length) {
    box.innerHTML = '<div class="empty">The heap is empty. Use <b>Insert Patient</b> or <b>Load Demo Data</b>.</div>';
    return;
  }
  const levels = Math.floor(Math.log2(nodes.length)) + 1;
  const NODE_W = 78, NODE_H = 46, GAP_Y = 84;
  const width = Math.max(560, Math.pow(2, levels - 1) * (NODE_W + 14));
  const height = (levels - 1) * GAP_Y + NODE_H + 40;
  const pos = function (i) {
    const depth = Math.floor(Math.log2(i + 1));
    const first = Math.pow(2, depth) - 1;
    const k = i - first;
    return { x: (k + 0.5) * width / Math.pow(2, depth), y: 24 + depth * GAP_Y };
  };
  let edges = '', shapes = '';
  nodes.forEach(function (n) {
    if (n.parentIndex >= 0) {
      const a = pos(n.parentIndex), b = pos(n.index);
      edges += '<line class="tedge" x1="' + a.x + '" y1="' + (a.y + NODE_H / 2) + '" x2="' + b.x + '" y2="' + (b.y - NODE_H / 2) + '"/>';
    }
  });
  nodes.forEach(function (n) {
    const p = pos(n.index);
    const c = LEVEL_COLORS[n.emergencyLevel];
    const cls = 'tnode' + (highlight.indexOf(n.patientId) >= 0 ? ' touched' : '') + (rootGlow && n.index === 0 ? ' root-hl' : '');
    shapes += '<g class="' + cls + '" data-id="' + esc(n.patientId) + '" tabindex="0" role="button" aria-label="' + esc(n.patientId + ', priority ' + n.priority + ', index ' + n.index) + '">' +
      '<title>' + esc(n.name + ' - ' + LEVELS[n.emergencyLevel].label + ' (index ' + n.index + '). Click to change priority.') + '</title>' +
      '<rect x="' + (p.x - NODE_W / 2) + '" y="' + (p.y - NODE_H / 2) + '" width="' + NODE_W + '" height="' + NODE_H + '" rx="10" fill="' + c[0] + '" stroke="' + c[1] + '"/>' +
      '<text x="' + p.x + '" y="' + (p.y - 3) + '" font-size="13" font-weight="700" fill="#14213d">' + esc(n.patientId.length > 9 ? n.patientId.slice(0, 8) + '..' : n.patientId) + '</text>' +
      '<text x="' + p.x + '" y="' + (p.y + 13) + '" font-size="11.5" font-weight="700" fill="' + c[1] + '">Priority ' + n.priority + '</text>' +
      '<text x="' + (p.x - NODE_W / 2 + 4) + '" y="' + (p.y - NODE_H / 2 - 5) + '" font-size="10" fill="#667085" style="text-anchor:start">[' + n.index + ']' + (n.index === 0 ? ' ROOT = next' : '') + '</text>' +
      '</g>';
  });
  box.innerHTML = '<svg width="' + width + '" height="' + height + '" viewBox="0 0 ' + width + ' ' + height + '" role="img" aria-label="Heap drawn as a binary tree">' + edges + shapes + '</svg>';
  box.querySelectorAll('.tnode').forEach(function (g) {
    const open = function () { openPriorityFor(g.dataset.id); };
    g.addEventListener('click', open);
    g.addEventListener('keydown', function (e) { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); open(); } });
  });
}

async function openPriorityFor(id) {
  try {
    openPriorityModal(await api('/patients/' + encodeURIComponent(id)));
  } catch (e) { toast(e.message, 'error'); }
}

function drawArray(nodes) {
  const el = document.getElementById('array');
  if (!nodes.length) { el.innerHTML = '<span class="hint">[ ] (empty array)</span>'; return; }
  el.innerHTML = nodes.map(function (n) {
    const c = LEVEL_COLORS[n.emergencyLevel];
    return '<div class="cell' + (highlight.indexOf(n.patientId) >= 0 ? ' touched' : '') + '" style="border-color:' + c[1] + '"><div class="c-val" style="background:' + c[0] + '">' +
      esc(n.patientId) + '<br><span style="font-size:.72rem;color:' + c[1] + '">P' + n.priority + '</span></div><div class="c-idx">' + n.index + '</div></div>';
  }).join('');
}

/* ---------- heap data ---------- */
async function loadHeap() {
  const h = await api('/heap');
  highlight = h.touched || [];
  drawTree(h.nodes);
  drawArray(h.nodes);
  document.getElementById('lastOp').innerHTML = '<b>' + esc(h.lastOperation) + '</b>';
  const traceEl = document.getElementById('trace');
  traceEl.innerHTML = h.trace.length ? h.trace.map(function (t) { return '<li>' + esc(t) + '</li>'; }).join('') : '<li class="hint">No heap steps recorded yet.</li>';
  const height = h.size ? Math.floor(Math.log2(h.size)) + 1 : 0;
  document.getElementById('heapFacts').innerHTML =
    '<div class="details"><dt>Size (n)</dt><dd>' + h.size + '</dd><dt>Tree height</dt><dd>' + height + ' level(s) = log&#8322;(n) + 1</dd>' +
    '<dt>Max swaps / op</dt><dd>' + Math.max(0, height - 1) + ' (so O(log n))</dd>' +
    '<dt>Root (next)</dt><dd>' + (h.nodes.length ? esc(h.nodes[0].patientId) + ' - ' + esc(LEVELS[h.nodes[0].emergencyLevel].label) : '-') + '</dd></div>';
}

/* ---------- hashmap data ---------- */
let hitKey = null;
async function loadMap() {
  const m = await api('/hashmap');
  document.getElementById('mapFacts').innerHTML =
    '<div class="details"><dt>Records (n)</dt><dd>' + m.size + '</dd><dt>Table size</dt><dd>' + m.capacity + ' buckets</dd>' +
    '<dt>Load factor</dt><dd>' + (m.size / m.capacity).toFixed(2) + ' (resizes above ' + m.loadFactor + ')</dd>' +
    '<dt>Average search</dt><dd><b>O(1)</b></dd></div>';
  const el = document.getElementById('mapTable');
  if (!m.entries.length) { el.innerHTML = '<div class="empty">The HashMap is empty.</div>'; return; }
  el.innerHTML = '<div class="table-wrap"><table><thead><tr><th>Bucket</th><th>Key (Patient ID)</th><th>&rarr; Patient record</th><th>Level</th><th>Status</th></tr></thead><tbody>' +
    m.entries.map(function (e) {
      return '<tr class="' + (e.key === hitKey ? 'hit' : '') + '"><td class="num">' + e.bucket + '</td><td><b>' + esc(e.key) + '</b></td><td>' + esc(e.name) +
        '</td><td>' + levelBadge(e.emergencyLevel) + '</td><td>' + statusBadge(e.status) + '</td></tr>';
    }).join('') + '</tbody></table></div>';
}

async function refresh() {
  try {
    await Promise.all([loadHeap(), loadMap()]);
  } catch (e) {
    toast(e.message, 'error');
  }
}
window.pageRefresh = refresh;

/* ---------- buttons ---------- */
document.getElementById('btnInsert').addEventListener('click', openInsertModal);

document.getElementById('btnExtract').addEventListener('click', async function () {
  await treatNext();   // extractMin() on the real heap (patient moves to IN_TREATMENT)
});

document.getElementById('btnPeek').addEventListener('click', async function () {
  try {
    const p = await api('/queue/next');
    toast('peek() -> ' + p.id + ' (' + p.emergencyLabel + ', priority ' + p.priority + '). O(1), the heap is unchanged.', 'info');
    rootGlow = true;
    await refresh();
    setTimeout(function () { rootGlow = false; refresh(); }, 2500);
  } catch (e) { toast(e.message, 'error'); }
});

document.getElementById('btnClearHeap').addEventListener('click', async function () {
  const ok = await confirmDialog('Clear heap', 'Empty the heap? All WAITING patients will be removed from the queue and deleted from the records.', 'Clear heap', true);
  if (!ok) return;
  try {
    const r = await api('/heap/clear', { method: 'POST' });
    toast(r.message, 'success');
    refresh();
  } catch (e) { toast(e.message, 'error'); }
});

document.getElementById('lookupForm').addEventListener('submit', async function (ev) {
  ev.preventDefault();
  const out = document.getElementById('lookupOut');
  const id = document.getElementById('lookupId').value.trim();
  if (!id) { toast('Enter a Patient ID to search.', 'error'); return; }
  try {
    const r = await api('/hashmap/lookup/' + encodeURIComponent(id));
    hitKey = r.found ? r.key : null;
    out.innerHTML = '<ol class="lookup-steps"><li>key = <code>' + esc(r.key) + '</code></li><li>hashCode = <code>' + r.keyHash + '</code>, spread = <code>' + r.spreadHash + '</code></li>' +
      '<li>bucket = spread &amp; ' + (r.capacity - 1) + ' = <b>' + r.bucket + '</b></li><li>' +
      (r.found ? '<b style="color:var(--normal)">Found:</b> ' + esc(r.patient.name) + ' (' + esc(r.patient.emergencyLabel) + ') - one bucket checked, <b>O(1)</b>' : '<b style="color:var(--danger)">Not found</b> - the bucket has no such key') +
      '</li><li>Time: ' + (r.nanoseconds / 1000).toFixed(1) + ' &micro;s with ' + r.mapSize + ' records</li></ol>';
    loadMap();
  } catch (e) {
    out.innerHTML = '<div class="error-box">' + esc(e.message) + '</div>';
  }
});

renderFlow();
refresh();
