const { app, BrowserWindow, ipcMain, dialog, shell } = require('electron');
const fs = require('fs');
const path = require('path');
const store = require('./store');

let win;
let state;
let running = false;

const gameDir = () => path.join(app.getPath('appData'), '.ranul');
const bundledMods = () =>
  app.isPackaged ? path.join(process.resourcesPath, 'mods') : path.join(__dirname, '..', '..', 'mods-dist');

const persist = () => store.save(state);
const send = (msg) => win && !win.isDestroyed() && win.webContents.send('launch', msg);
const publicState = () => ({
  accounts: state.accounts.map(({ id, name, uuid }) => ({ id, name, uuid })),
  selected: state.selected,
  settings: state.settings,
});

function createWindow() {
  win = new BrowserWindow({
    width: 1100,
    height: 680,
    minWidth: 960,
    minHeight: 600,
    frame: false,
    transparent: true,
    backgroundColor: '#00000000',
    title: 'ranuL Client',
    icon: path.join(__dirname, '..', '..', 'assets', 'icon.png'),
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: false,
    },
  });
  win.loadFile(path.join(__dirname, '..', 'renderer', 'index.html'));
}

// ---------- Microsoft accounts (official sign-in only) ----------
// msmc opens Microsoft's own login window; ranuL never sees your password.
async function microsoftAuth() {
  const { Auth } = require('msmc');
  return new Auth('select_account');
}

async function resolveAuth(account) {
  const auth = await microsoftAuth();
  const xbox = await auth.refresh(account.refresh);
  const mc = await xbox.getMinecraft();
  account.refresh = xbox.save(); // refresh tokens rotate
  persist();
  return mc;
}

ipcMain.handle('state', () => publicState());

ipcMain.handle('versions', async () => {
  try {
    const res = await fetch('https://launchermeta.mojang.com/mc/game/version_manifest_v2.json');
    const json = await res.json();
    return json.versions.filter((v) => v.type === 'release').map((v) => v.id);
  } catch {
    return ['1.21.4', '1.20.4', '1.19.4', '1.16.5', '1.12.2', '1.8.9'];
  }
});

ipcMain.handle('account:add', async () => {
  try {
    const auth = await microsoftAuth();
    const xbox = await auth.launch('electron');
    const mc = await xbox.getMinecraft();
    if (!mc.profile) throw new Error('This Microsoft account does not own Minecraft: Java Edition.');
    const id = mc.profile.id;
    state.accounts = state.accounts.filter((a) => a.id !== id);
    state.accounts.push({ id, uuid: id, name: mc.profile.name, refresh: xbox.save() });
    state.selected = id;
    persist();
    return { ok: true, state: publicState() };
  } catch (e) {
    return { ok: false, error: String(e && e.message ? e.message : e) };
  }
});

ipcMain.handle('account:remove', (_e, id) => {
  state.accounts = state.accounts.filter((a) => a.id !== id);
  if (state.selected === id) state.selected = state.accounts[0] ? state.accounts[0].id : null;
  persist();
  return publicState();
});

ipcMain.handle('account:select', (_e, id) => {
  state.selected = id;
  persist();
  return publicState();
});

ipcMain.handle('settings:set', (_e, patch) => {
  state.settings = { ...state.settings, ...patch, mods: { ...state.settings.mods, ...(patch.mods || {}) } };
  persist();
  return publicState();
});

ipcMain.handle('settings:pickForge', async () => {
  const r = await dialog.showOpenDialog(win, { properties: ['openFile'], filters: [{ name: 'Forge jar', extensions: ['jar'] }] });
  if (r.canceled || !r.filePaths[0]) return publicState();
  state.settings.forgeJar = r.filePaths[0];
  persist();
  return publicState();
});

ipcMain.handle('openGameFolder', () => {
  fs.mkdirSync(gameDir(), { recursive: true });
  shell.openPath(gameDir());
});

ipcMain.handle('win:min', () => win.minimize());
ipcMain.handle('win:close', () => win.close());

// ---------- Launch ----------
function installMods() {
  const src = bundledMods();
  const dest = path.join(gameDir(), 'mods');
  fs.mkdirSync(dest, { recursive: true });
  if (!fs.existsSync(src)) return;
  for (const f of fs.readdirSync(src).filter((n) => n.endsWith('.jar'))) {
    const key = f.toLowerCase().startsWith('mclib') ? 'mclib' : f.toLowerCase().startsWith('emoticons') ? 'emoticons' : null;
    const target = path.join(dest, f);
    if (key && state.settings.mods[key]) fs.copyFileSync(path.join(src, f), target);
    else if (key && fs.existsSync(target)) fs.unlinkSync(target);
  }
}

ipcMain.handle('launch', async () => {
  if (running) return { ok: false, error: 'Already running.' };
  const account = state.accounts.find((a) => a.id === state.selected);
  if (!account) return { ok: false, error: 'Add a Microsoft account first.' };
  const s = state.settings;
  running = true;
  try {
    send({ type: 'status', text: 'Signing in…' });
    const mc = await resolveAuth(account);
    const { Client } = require('minecraft-launcher-core');
    const launcher = new Client();
    launcher.on('progress', (e) => send({ type: 'progress', task: e.type, current: e.task, total: e.total }));
    launcher.on('debug', (m) => send({ type: 'log', text: String(m) }));
    launcher.on('data', (m) => send({ type: 'log', text: String(m) }));
    launcher.on('close', (code) => {
      running = false;
      send({ type: 'closed', code });
    });

    const opts = {
      authorization: mc.mclc(),
      root: gameDir(),
      version: { number: s.version, type: 'release' },
      memory: { max: `${s.ram}G`, min: '1G' },
      customArgs: [`-Dranul.nametagLogo=${s.nametagLogo}`],
    };
    if (s.forgeJar) {
      opts.forge = s.forgeJar;
      installMods();
    }
    send({ type: 'status', text: `Launching ${s.version}…` });
    const proc = await launcher.launch(opts);
    if (!proc) throw new Error('Launch failed. Check the log.');
    send({ type: 'started' });
    return { ok: true };
  } catch (e) {
    running = false;
    return { ok: false, error: String(e && e.message ? e.message : e) };
  }
});

app.whenReady().then(() => {
  state = store.load();
  createWindow();
});
app.on('window-all-closed', () => app.quit());
