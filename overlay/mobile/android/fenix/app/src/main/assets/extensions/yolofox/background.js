/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

"use strict";

// Settings: { darkAll: bool, dark: { host: bool }, erased: { host: [css selector] } }
// Everything stays on the device.

const port = browser.runtime.connectNative("yolofox");

const load = () => browser.storage.local.get({ darkAll: false, dark: {}, erased: {} });
const isOf = (host, domain) => host === domain || host.endsWith("." + domain);

async function activeTab() {
  const [tab] = await browser.tabs.query({ active: true });
  return tab;
}

async function tellAll(message) {
  for (const tab of await browser.tabs.query({})) {
    browser.tabs.sendMessage(tab.id, message).catch(() => {});
  }
}

port.onMessage.addListener(async (message) => {
  const state = await load();
  switch (message.cmd) {
    case "erase":
    case "darkSite": {
      const tab = await activeTab();
      if (tab) {
        browser.tabs.sendMessage(tab.id, { cmd: message.cmd }, { frameId: 0 }).catch(() => {});
      }
      break;
    }
    case "darkAll":
      await browser.storage.local.set({ darkAll: message.on, dark: {} });
      tellAll({ cmd: "refresh" });
      break;
    case "forget":
      for (const map of [state.dark, state.erased]) {
        for (const host of Object.keys(map)) {
          if (isOf(host, message.host)) {
            delete map[host];
          }
        }
      }
      await browser.storage.local.set({ dark: state.dark, erased: state.erased });
      break;
  }
});
