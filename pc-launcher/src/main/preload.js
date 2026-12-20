const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('zeinAPI', {
  getVersions: () => ipcRenderer.invoke('get-versions'),
  launchGame: (config) => ipcRenderer.invoke('launch-game', config),
  getDefaultPaths: () => ipcRenderer.invoke('get-default-paths'),
  onLog: (cb) => ipcRenderer.on('launcher-log', (_, msg) => cb(msg)),
  onProgress: (cb) => ipcRenderer.on('launcher-progress', (_, data) => cb(data)),
  windowControl: (action) => ipcRenderer.send('window-control', action)
});
