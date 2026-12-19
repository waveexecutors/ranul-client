const { app } = require('electron');
const fs = require('fs');
const path = require('path');

const DEFAULTS = {
  accounts: [], // { id, name, uuid, refresh }
  selected: null,
  settings: {
    version: '1.8.9',
    ram: 4,
    forgeJar: '',
    nametagLogo: 'plus-pink',
    mods: { emoticons: true, mclib: true },
  },
};

const file = () => path.join(app.getPath('userData'), 'ranul.json');

function load() {
  try {
    const raw = JSON.parse(fs.readFileSync(file(), 'utf8'));
    return {
      ...DEFAULTS,
      ...raw,
      settings: { ...DEFAULTS.settings, ...(raw.settings || {}), mods: { ...DEFAULTS.settings.mods, ...((raw.settings || {}).mods || {}) } },
    };
  } catch {
    return JSON.parse(JSON.stringify(DEFAULTS));
  }
}

function save(state) {
  fs.mkdirSync(path.dirname(file()), { recursive: true });
  fs.writeFileSync(file(), JSON.stringify(state, null, 2));
}

module.exports = { load, save };
