const navItems = document.querySelectorAll('.nav-item');
const tabs = document.querySelectorAll('.tab');
const versionSelect = document.getElementById('versionSelect');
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

ramSlider.oninput = () => (ramLabel.textContent = `${ramSlider.value} MB`);
window.zeinAPI.onLog((m) => { consoleBox.textContent += `${m}\n`; consoleBox.scrollTop = consoleBox.scrollHeight; });
window.zeinAPI.onProgress(({ percent, status }) => {
  progressFill.style.width = `${percent}%`;
  percentText.textContent = `${percent}%`;
  statusText.textContent = status;
});

(async () => {
  const paths = await window.zeinAPI.getDefaultPaths();
  gameDirInput.value = paths.gameDir;
  const versions = await window.zeinAPI.getVersions();
  versions.forEach((v) => {
    const o = document.createElement('option');
    o.value = v.id;
    o.textContent = `Minecraft ${v.id}`;
    versionSelect.appendChild(o);
  });
})();

launchBtn.onclick = async () => {
  if (!versionSelect.value) return;
  launchBtn.disabled = true;
  await window.zeinAPI.launchGame({
    versionId: versionSelect.value,
    ramMB: Number(ramSlider.value),
    javaPath: javaPath.value.trim() || 'java',
    playerName: playerName.value.trim() || 'ZeinPlayer'
  });
  launchBtn.disabled = false;
};
