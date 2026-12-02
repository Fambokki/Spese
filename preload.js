const { contextBridge, ipcRenderer } = require('electron');
contextBridge.exposeInMainWorld('speseFS', {
  load: () => ipcRenderer.invoke('spese:load'),
  save: (text) => ipcRenderer.invoke('spese:save', text),
  openFolder: () => ipcRenderer.invoke('spese:folder'),
  version: () => ipcRenderer.invoke('spese:version')
});
