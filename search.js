/* Search page: HashMap lookup by Patient ID */
const input = document.getElementById('searchId');
const resultEl = document.getElementById('result');
const traceEl = document.getElementById('lookupTrace');
let lastId = '';

async function search(id) {
  id = (id || '').trim();
  if (!id) {
    toast('Enter a Patient ID to search.', 'error');
    return;
  }
  lastId = id;
  try {
    const r = await api('/hashmap/lookup/' + encodeURIComponent(id));
    traceEl.innerHTML = '<ol class="lookup-steps">' +
      '<li>Key: <code>' + esc(r.key) + '</code></li>' +
      '<li><code>hashCode()</code> = <code>' + r.keyHash + '</code></li>' +
      '<li>Spread: <code>h ^ (h &gt;&gt;&gt; 16)</code> = <code>' + r.spreadHash + '</code></li>' +
      '<li>Bucket = hash &amp; (capacity-1) = <code>' + r.spreadHash + ' &amp; ' + (r.capacity - 1) + '</code> = <b>' + r.bucket + '</b> (table size ' + r.capacity + ', ' + r.mapSize + ' records)</li>' +
      '<li>' + (r.found ? 'Key found in that bucket: <b>one lookup</b>' : 'Key not present in that bucket') + '</li>' +
      '<li>Time taken: <b>' + (r.nanoseconds / 1000).toFixed(1) + ' &micro;s</b></li></ol>';
    if (!r.found) {
      resultEl.innerHTML = '<div class="card"><div class="empty"><b>No patient found</b> with ID <code>' + esc(r.key) + '</code>.</div></div>';
      return;
    }
    const p = r.patient;
    resultEl.innerHTML = '<div class="card"><div class="card-head"><h2>' + esc(p.name) + ' (' + esc(p.id) + ')</h2>' + statusBadge(p.status) + '</div>' + detailsHtml(p) +
      '<div class="btn-row" style="margin-top:16px" id="resultActions"></div></div>';
    const actions = document.getElementById('resultActions');
    actions.innerHTML = rowButtons(p, { edit: true });
    bindRowActions(actions, indexById([p]));
  } catch (e) {
    resultEl.innerHTML = '<div class="card"><div class="error-box">' + esc(e.message) + '</div></div>';
  }
}
window.pageRefresh = function () { if (lastId) search(lastId); };
document.getElementById('searchForm').addEventListener('submit', function (e) { e.preventDefault(); search(input.value); });
