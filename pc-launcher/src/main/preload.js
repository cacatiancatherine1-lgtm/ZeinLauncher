const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('zeinAPI', {
  getVersions: () => ipcRenderer.invoke('get-versions'),
  launchGame: (cfg) => ipcRenderer.invoke('launch-game', cfg),
  getDefaultPaths: () => ipcRenderer.invoke('get-default-paths'),
  searchModrinth: (q, type, mcVer) => ipcRenderer.invoke('search-modrinth', { q, type, mcVer }),
  installModrinth: (profileId, projectId, type, mcVer) => ipcRenderer.invoke('install-modrinth', { profileId, projectId, type, mcVer }),
  listInstalled: (profileId, type) => ipcRenderer.invoke('list-installed', { profileId, type }),
  deleteInstalled: (profileId, type, fileName) => ipcRenderer.invoke('delete-installed', { profileId, type, fileName }),
  importFile: (profileId, type) => ipcRenderer.invoke('import-file', { profileId, type }),
  pickSkinPng: (accountId) => ipcRenderer.invoke('pick-skin-png', accountId),
  getSkinDataUrl: (accountId) => ipcRenderer.invoke('get-skin-data-url', accountId),
  authElyBy: (username, password, twoFactor) => ipcRenderer.invoke('auth-elyby', { username, password, twoFactor }),
  authMsDeviceCode: (clientId) => ipcRenderer.invoke('auth-ms-device', clientId),
  authMsPoll: (clientId, deviceCode, interval, accountId) => ipcRenderer.invoke('auth-ms-poll', { clientId, deviceCode, interval, accountId }),
  onLog: (cb) => ipcRenderer.on('launcher-log', (_, msg) => cb(msg)),
  onProgress: (cb) => ipcRenderer.on('launcher-progress', (_, data) => cb(data)),
  windowControl: (action) => ipcRenderer.send('window-control', action)
});
