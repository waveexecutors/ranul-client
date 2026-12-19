const { contextBridge, ipcRenderer } = require('electron');

const call = (ch, ...a) => ipcRenderer.invoke(ch, ...a);

contextBridge.exposeInMainWorld('ranul', {
  state: () => call('state'),
  versions: () => call('versions'),
  addAccount: () => call('account:add'),
  removeAccount: (id) => call('account:remove', id),
  selectAccount: (id) => call('account:select', id),
  setSettings: (patch) => call('settings:set', patch),
  pickForge: () => call('settings:pickForge'),
  launch: () => call('launch'),
  openGameFolder: () => call('openGameFolder'),
  onLaunch: (cb) => ipcRenderer.on('launch', (_e, msg) => cb(msg)),
  win: { minimize: () => call('win:min'), close: () => call('win:close') },
});
