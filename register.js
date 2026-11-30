/* Register page */
const host = document.getElementById('regForm');
const result = document.getElementById('regResult');
let form = null;

function mountForm() {
  const fresh = buildPatientForm('create');
  host.innerHTML = '';
  while (fresh.firstChild) host.appendChild(fresh.firstChild);
  host.className = 'form-grid';
  host.noValidate = true;
  form = host;
}

async function register() {
  const btn = document.getElementById('btnRegister');
  btn.disabled = true;
  try {
    const created = await api('/patients', { method: 'POST', body: readPatientForm(form) });
    const queue = await api('/queue');
    const entry = queue.find(function (e) { return e.patient.id === created.id; });
    toast('Patient ' + created.id + ' registered successfully.', 'success');
    result.innerHTML = '<div class="note"><b>' + esc(created.name) + '</b> (' + esc(created.id) + ') is stored in the HashMap and inserted into the heap as ' +
      levelBadge(created.emergencyLevel) + '. Queue position: <b>#' + (entry ? entry.position : '?') + '</b> of ' + queue.length +
      ' (heap index ' + (entry ? entry.heapIndex : '?') + '). <a href="queue.html">View queue</a> &middot; <a href="visualization.html">View heap</a></div>';
    mountForm();
  } catch (e) {
    showFormErrors(form, e.errors);
    result.innerHTML = '';
    toast(Object.keys(e.errors).length ? 'Please fix the highlighted fields.' : e.message, 'error');
  } finally {
    btn.disabled = false;
  }
}

mountForm();
document.getElementById('btnRegister').addEventListener('click', register);
host.addEventListener('submit', function (e) { e.preventDefault(); register(); });
document.getElementById('btnClear').addEventListener('click', function () { mountForm(); result.innerHTML = ''; });
window.pageRefresh = function () {};
