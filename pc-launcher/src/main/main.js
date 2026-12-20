const { app, BrowserWindow, ipcMain } = require('electron');
const path = require('path');
const fs = require('fs/promises');
const os = require('os');
const { getReleaseVersions, prepareVersionFiles } = require('./mojang');
const { launchMinecraft } = require('./runner');

let mainWindow;
const getZeinDir = () => path.join(app.getPath('appData'), '.zein-launcher');

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1040,
    height: 640,
    frame: false,
    backgroundColor: '#0b0e14',
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false
    }
  });
  mainWindow.loadFile(path.join(__dirname, '../renderer/index.html'));
}

const sendLog = (msg) => mainWindow && !mainWindow.isDestroyed() && mainWindow.webContents.send('launcher-log', msg);
const sendProgress = (percent, status) => mainWindow && !mainWindow.isDestroyed() && mainWindow.webContents.send('launcher-progress', { percent, status });

app.whenReady().then(createWindow);
app.on('window-all-closed', () => process.platform !== 'darwin' && app.quit());

ipcMain.on('window-control', (_, action) => {
  if (!mainWindow) return;
  if (action === 'minimize') mainWindow.minimize();
  if (action === 'maximize') mainWindow.isMaximized() ? mainWindow.unmaximize() : mainWindow.maximize();
  if (action === 'close') mainWindow.close();
});

ipcMain.handle('get-default-paths', () => ({
  gameDir: getZeinDir(),
  totalRamMB: Math.floor(os.totalmem() / (1024 * 1024))
}));

ipcMain.handle('get-versions', async () => getReleaseVersions());

ipcMain.handle('launch-game', async (_, cfg) => {
  const gameDir = getZeinDir();
  try {
    await fs.mkdir(gameDir, { recursive: true });
    if (cfg.hudConfig) {
      await fs.writeFile(path.join(gameDir, 'zein-hud-config.json'), JSON.stringify(cfg.hudConfig, null, 2));
      sendLog('[ZEIN] Synced zein-hud-config.json');
    }
    const versionData = await prepareVersionFiles(cfg.versionId, gameDir, sendLog, sendProgress);
    sendProgress(100, 'Launching Minecraft with ZeinClient...');
    await launchMinecraft({
      versionData,
      gameDir,
      ramMB: cfg.ramMB || 2048,
      javaPath: cfg.javaPath || 'java',
      playerName: cfg.playerName || 'ZeinPlayer',
      onLog: sendLog
    });
    return { ok: true };
  } catch (e) {
    sendLog(`[ERROR] ${e.message}`);
    sendProgress(0, 'Failed');
    return { ok: false, error: e.message };
  }
});
