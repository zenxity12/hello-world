
const dateInput = document.getElementById('date');
const unitSelect = document.getElementById('unit');
const goBtn = document.getElementById('go');
const placeInput = document.getElementById('place');
const suggestions = document.getElementById('suggestions');
const barsEl = document.getElementById('bars');
const resultsEl = document.getElementById('results');

const today = new Date();
const isoToday = today.toISOString().slice(0,10);
dateInput.value = isoToday;

let map = L.map('map', { zoomControl: false }).setView([0,0], 2);
L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
  attribution: '© OpenStreetMap contributors'
}).addTo(map);
let marker = L.marker([0,0]).addTo(map);

let selected = { lat: 0, lon: 0, label: 'Choose a place' };

function choose(lat, lon, label) {
  selected = { lat, lon, label };
  marker.setLatLng([lat, lon]);
  map.setView([lat, lon], 11);
}

map.on('click', (e) => choose(e.latlng.lat, e.latlng.lng, `Lat ${e.latlng.lat.toFixed(3)}, Lon ${e.latlng.lng.toFixed(3)}`));

let searchTimer;
placeInput.addEventListener('input', () => {
  clearTimeout(searchTimer);
  const q = placeInput.value.trim();
  if (!q) { suggestions.innerHTML = ''; suggestions.style.display='none'; return; }
  searchTimer = setTimeout(async () => {
    const resp = await fetch(`/api/geocode?q=${encodeURIComponent(q)}`);
    if (!resp.ok) return;
    const data = await resp.json();
    suggestions.innerHTML = '';
    (data.results || []).slice(0,6).forEach(r => {
      const div = document.createElement('div');
      div.textContent = r.displayName;
      div.onclick = () => { choose(r.lat, r.lon, r.displayName); suggestions.style.display='none'; };
      suggestions.appendChild(div);
    });
    suggestions.style.display = 'block';
  }, 300);
});

function meter(label, value) {
  const pct = Math.round(value * 100);
  return `<div class="bar"><h3>${label} <span style="float:right;color:#94a3b8">${pct}%</span></h3><div class="meter"><span style="width:${pct}%;"></span></div></div>`;
}

async function run() {
  const payload = {
    latitude: selected.lat,
    longitude: selected.lon,
    isoDate: dateInput.value,
    unit: unitSelect.value,
    timezone: Intl.DateTimeFormat().resolvedOptions().timeZone
  };
  const resp = await fetch('/api/likelihood', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload)});
  const data = await resp.json();
  resultsEl.classList.remove('hidden');
  barsEl.innerHTML = '' +
    meter('Very hot', data.likelihoods.very_hot) +
    meter('Very cold', data.likelihoods.very_cold) +
    meter('Very wet', data.likelihoods.very_wet) +
    meter('Very windy', data.likelihoods.very_windy) +
    meter('Very uncomfortable', data.likelihoods.very_uncomfortable);

  const t = data.thresholds;
  document.getElementById('notes').textContent = `Thresholds: hot ${t.very_hot}, cold ${t.very_cold}, wet ${t.very_wet}, windy ${t.very_windy}.`;
}

goBtn.onclick = run;

