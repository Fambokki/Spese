const { app, BrowserWindow, ipcMain, shell, Menu } = require('electron');
const path = require('path');
const fs = require('fs');

const DIR = () => path.join(app.getPath('documents'), 'Le mie spese');
const FILE = () => path.join(DIR(), 'spese.json');
let win = null;

if (!app.requestSingleInstanceLock()) app.quit();
app.on('second-instance', () => { if (win) { if (win.isMinimized()) win.restore(); win.focus(); } });

function createWindow() {
  win = new BrowserWindow({
    width: 1280, height: 860, minWidth: 420, minHeight: 520,
    title: 'Le mie spese', backgroundColor: '#f3f5f7', show: false,
    autoHideMenuBar: true,
    icon: path.join(__dirname, 'build', 'icon.ico'),
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true, nodeIntegration: false, sandbox: true }
  });
  Menu.setApplicationMenu(null);
  win.once('ready-to-show', () => win.show());
  win.webContents.setWindowOpenHandler(({ url }) => {
    if (url.startsWith('https://')) shell.openExternal(url);
    return { action: 'deny' };
  });
  win.webContents.on('will-navigate', (e, url) => { if (!url.startsWith('file://')) e.preventDefault(); });
  win.loadFile(path.join(__dirname, 'app', 'index.html'));
}

ipcMain.handle('spese:load', async () => {
  try { return await fs.promises.readFile(FILE(), 'utf8'); }
  catch (e) { if (e.code === 'ENOENT') return null; throw e; }
});

ipcMain.handle('spese:save', async (_e, text) => {
  if (typeof text !== 'string' || text.length > 50 * 1024 * 1024) throw new Error('Dati non validi');
  JSON.parse(text); // non scrivere mai un file rotto
  await fs.promises.mkdir(DIR(), { recursive: true });
  const tmp = FILE() + '.tmp';
  await fs.promises.writeFile(tmp, text, 'utf8');
  // una copia di sicurezza al giorno
  const bak = path.join(DIR(), 'backup', `spese-${new Date().toISOString().slice(0, 10)}.json`);
  if (fs.existsSync(FILE()) && !fs.existsSync(bak)) {
    await fs.promises.mkdir(path.dirname(bak), { recursive: true });
    await fs.promises.copyFile(FILE(), bak);
  }
  await fs.promises.rename(tmp, FILE());
  return true;
});

ipcMain.handle('spese:folder', async () => {
  await fs.promises.mkdir(DIR(), { recursive: true });
  if (fs.existsSync(FILE())) shell.showItemInFolder(FILE()); else shell.openPath(DIR());
  return true;
});

ipcMain.handle('spese:version', () => app.getVersion());

app.whenReady().then(() => {
  createWindow();
  if (app.isPackaged) {
    try {
      const { autoUpdater } = require('electron-updater');
      autoUpdater.checkForUpdatesAndNotify().catch(() => {});
    } catch (e) { /* aggiornamenti non disponibili */ }
  }
});
app.on('window-all-closed', () => app.quit());
