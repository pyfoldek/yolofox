/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

"use strict";

// Settings: { darkAll: bool, dark: { host: bool }, erased: { host: [css selector] } }
// Helpers: { cookies, background, place: bool }, all on by default.
// Reading positions: { places: [{ page: hash, sites: [hash], ratio, time }] }. Addresses are kept only as hashes.
// Everything stays on the device.

const MAX_PLACES = 300;
const PLACE_LIFE = 60 * 24 * 3600 * 1000;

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

async function hash(value) {
  const bytes = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value)));
  return Array.from(bytes.slice(0, 12), (b) => b.toString(16).padStart(2, "0")).join("");
}

/** Hashes of a host and of every domain above it, so that a whole site can be forgotten later. */
function siteHashes(url) {
  const parts = new URL(url).hostname.split(".");
  return Promise.all(parts.map((_, i) => hash(parts.slice(i).join("."))));
}

const loadPlaces = async () => (await browser.storage.local.get({ places: [] })).places;

async function savePlace(url, ratio) {
  const page = await hash(url);
  const sites = await siteHashes(url);
  const places = (await loadPlaces()).filter((p) => p.page !== page && Date.now() - p.time < PLACE_LIFE);
  if (ratio) {
    places.push({ page, sites, ratio, time: Date.now() });
  }
  await browser.storage.local.set({ places: places.slice(-MAX_PLACES) });
}

async function getPlace(url) {
  const page = await hash(url);
  return (await loadPlaces()).find((p) => p.page === page)?.ratio ?? 0;
}

browser.runtime.onMessage.addListener(async (message, sender) => {
  switch (message.cmd) {
    case "speed":
      browser.tabs.sendMessage(sender.tab.id, message).catch(() => {});
      break;
    case "savePlace": {
      const { place } = await browser.storage.local.get({ place: true });
      if (place && !sender.tab.incognito) {
        await savePlace(message.url, message.ratio);
      }
      break;
    }
    case "getPlace":
      return sender.tab.incognito ? 0 : getPlace(message.url);
  }
  return undefined;
});

port.onMessage.addListener(async (message) => {
  const state = await load();
  switch (message.cmd) {
    case "erase":
    case "speedPanel":
    case "darkSite": {
      const tab = await activeTab();
      if (tab) {
        browser.tabs.sendMessage(tab.id, { cmd: message.cmd }, { frameId: 0 }).catch(() => {});
      }
      break;
    }
    case "flag":
      await browser.storage.local.set({ [message.key]: message.on });
      tellAll({ cmd: "flag", key: message.key, on: message.on });
      break;
    case "forgetPlaces":
      await browser.storage.local.remove("places");
      break;
    case "darkAll":
      // Sent on every start as well: only a real change resets the choices made for single sites.
      if (state.darkAll === message.on) {
        break;
      }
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
      {
        const site = await hash(message.host);
        const places = (await loadPlaces()).filter((p) => !p.sites.includes(site));
        await browser.storage.local.set({ dark: state.dark, erased: state.erased, places });
      }
      break;
  }
});
