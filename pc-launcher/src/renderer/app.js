const navItems = document.querySelectorAll('.nav-item');
const tabs = document.querySelectorAll('.tab');
const versionSelect = document.getElementById('versionSelect');
const serverInput = document.getElementById('serverInput');
const launchBtn = document.getElementById('launchBtn');
const statusText = document.getElementById('statusText');
const percentText = document.getElementById('percentText');
const progressFill = document.getElementById('progressFill');
const ramSlider = document.getElementById('ramSlider');
const ramLabel = document.getElementById('ramLabel');
const javaPath = document.getElementById('javaPath');
const gameDirInput = document.getElementById('gameDirInput');
const playerName = document.getElementById('playerName');
const consoleBox = document.getElementById('consoleBox');
const modsList = document.getElementById('modsList');
const saveSettingsBtn = document.getElementById('saveSettingsBtn');
const saveMsg = document.getElementById('saveMsg');

document.getElementById('minBtn').onclick = () => window.zeinAPI.windowControl('minimize');
document.getElementById('maxBtn').onclick = () => window.zeinAPI.windowControl('maximize');
document.getElementById('closeBtn').onclick = () => window.zeinAPI.windowControl('close');

navItems.forEach((btn) => {
  btn.onclick = () => {
    navItems.forEach((b) => b.classList.remove('active'));
    tabs.forEach((t) => t.classList.remove('active'));
    btn.classList.add('active');
    document.getElementById(`tab-${btn.dataset.tab}`).classList.add('active');
  };
});

function appendLog(msg) {
  consoleBox.textContent += `${msg}\n`;
  consoleBox.scrollTop = consoleBox.scrollHeight;
}

document.getElementById('clearConsoleBtn').onclick = () => {
  consoleBox.textContent = '[ZEIN] Console cleared.\n';
};

// Load saved settings
playerName.value = localStorage.getItem('zein_player') || 'ZeinPlayer';
serverInput.value = localStorage.getItem('zein_server') || 'play.zeinmc.net:19132';
javaPath.value = localStorage.getItem('zein_java') || 'java';
const savedRam = localStorage.getItem('zein_ram') || '2048';
ramSlider.value = savedRam;
ramLabel.textContent = `${savedRam} MB`;
statusText.textContent = `Status: Ready to launch • RAM ${savedRam}MB`;

ramSlider.oninput = () => {
  ramLabel.textContent = `${ramSlider.value} MB`;
  statusText.textContent = `Status: Ready to launch • RAM ${ramSlider.value}MB`;
};

function saveAllSettings() {
  localStorage.setItem('zein_player', playerName.value.trim() || 'ZeinPlayer');
  localStorage.setItem('zein_server', serverInput.value.trim() || 'play.zeinmc.net:19132');
  localStorage.setItem('zein_ram', ramSlider.value);
  localStorage.setItem('zein_java', javaPath.value.trim() || 'java');
}

saveSettingsBtn.onclick = () => {
  saveAllSettings();
  saveMsg.textContent = 'Settings saved!';
  setTimeout(() => (saveMsg.textContent = ''), 2000);
};

// Render Zein Mods (Matches Android)
const MODS = [
  { key: 'mod_hud', title: 'Zein HUD', desc: 'FPS, Ping, at Coordinates display', def: true },
  { key: 'mod_keystrokes', title: 'Keystrokes', desc: 'WASD, Space, at CPS overlay', def: false },
  { key: 'mod_sprint', title: 'ToggleSprint', desc: 'Auto-sprint habang gumagalaw', def: true },
  { key: 'mod_fullbright', title: 'Fullbright', desc: 'Maliwanag kahit sa madilim na caves', def: false },
  { key: 'mod_zoom', title: 'Zein Zoom', desc: 'Smooth camera zoom shortcut', def: false }
];

MODS.forEach((m) => {
  const saved = localStorage.getItem(m.key);
  const checked = saved === null ? m.def : saved === 'true';

  const row = document.createElement('div');
  row.className = 'mod-row';
  row.innerHTML = `
    <div>
      <h4>${m.title}</h4>
      <p>${m.desc}</p>
    </div>
    <label class="switch">
      <input type="checkbox" ${checked ? 'checked' : ''} />
      <span class="slider"></span>
    </label>
  `;
  const input = row.querySelector('input');
  input.onchange = () => {
    localStorage.setItem(m.key, input.checked);
    appendLog(`[MOD] ${m.title} = ${input.checked ? 'ON' : 'OFF'}`);
  };
  modsList.appendChild(row);
});

window.zeinAPI.onLog(appendLog);
window.zeinAPI.onProgress(({ percent, status }) => {
  progressFill.style.width = `${percent}%`;
  percentText.textContent = `${percent}%`;
  statusText.textContent = `Status: ${status}`;
});

(async () => {
  const paths = await window.zeinAPI.getDefaultPaths();
  gameDirInput.value = paths.gameDir;
  try {
    const versions = await window.zeinAPI.getVersions();
    versions.forEach((v) => {
      const o = document.createElement('option');
      o.value = v.id;
      o.textContent = `Minecraft ${v.id}`;
      versionSelect.appendChild(o);
    });
    appendLog(`[ZEIN] Loaded ${versions.length} Mojang versions.`);
  } catch {
    statusText.textContent = 'Status: Failed to load Mojang versions';
  }
})();

launchBtn.onclick = async () => {
  if (!versionSelect.value) return;
  saveAllSettings();
  launchBtn.disabled = true;
  appendLog(`[ZEIN] Launching | Player=${playerName.value} | RAM=${ramSlider.value}MB | Server=${serverInput.value}`);
  await window.zeinAPI.launchGame({
    versionId: versionSelect.value,
    ramMB: Number(ramSlider.value),
    javaPath: javaPath.value.trim() || 'java',
    playerName: playerName.value.trim() || 'ZeinPlayer'
  });
  launchBtn.disabled = false;
};
