const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('meshfossDesktop', {
  getInfo: () => ipcRenderer.invoke('desktop:info'),
  windowControl: (action) => ipcRenderer.invoke('window:control', action),
});
