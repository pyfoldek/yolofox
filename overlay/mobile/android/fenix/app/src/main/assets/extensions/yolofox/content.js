/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

"use strict";

(() => {
  const host = location.hostname;
  if (!host) {
    return;
  }

  const ru = navigator.language.startsWith("ru");
  const text = ru
    ? { hint: "Коснитесь лишнего на странице", wider: "Шире", hide: "Стереть", restore: "Вернуть всё", done: "Готово" }
    : { hint: "Tap anything you want gone", wider: "Wider", hide: "Erase", restore: "Restore all", done: "Done" };

  const defaults = { darkAll: false, dark: {}, erased: {} };
  const load = () => browser.storage.local.get(defaults);

  const eraseStyle = document.createElement("style");
  const darkStyle = document.createElement("style");
  darkStyle.textContent = `
    html { background: #fff !important; filter: invert(0.92) hue-rotate(180deg) !important; }
    img, video, picture > img, canvas, embed, object, svg image, [style*="background-image"] {
      filter: invert(1) hue-rotate(180deg) !important;
    }
    [style*="background-image"] :is(img, video, canvas) { filter: none !important; }`;

  // helpers.js asks whether its own panels have to be inverted back.
  globalThis.yoloIsDarkened = () => darkStyle.isConnected;

  const attach = (style) => (document.head || document.documentElement)?.append(style);

  function applyErased(selectors) {
    if (selectors.length) {
      // One rule per selector: a selector the page's engine rejects must not cancel the others.
      eraseStyle.textContent = selectors.map((s) => `${s} { display: none !important; }`).join("\n");
      attach(eraseStyle);
    } else {
      eraseStyle.remove();
    }
  }

  /** Whether the page already has a dark background of its own. */
  function alreadyDark() {
    for (const element of [document.body, document.documentElement]) {
      const parts = element && getComputedStyle(element).backgroundColor.match(/[\d.]+/g)?.map(Number);
      if (parts && (parts.length < 4 || parts[3] > 0.5)) {
        return 0.2126 * parts[0] + 0.7152 * parts[1] + 0.0722 * parts[2] < 100;
      }
    }
    return getComputedStyle(document.documentElement).colorScheme.trim() === "dark";
  }

  const wantsDark = (state) => state.dark[host] ?? state.darkAll;

  function applyDark(state) {
    darkStyle.remove();
    // A choice made for this very site wins; the global switch leaves dark pages alone.
    if (wantsDark(state) && (state.dark[host] || !alreadyDark())) {
      attach(darkStyle);
    }
  }

  async function refresh() {
    const state = await load();
    applyErased(state.erased[host] || []);
    if (window === window.top) {
      applyDark(state);
    }
  }

  /** The shortest selector that matches this element and nothing else, or a full path to it. */
  function selectorFor(element) {
    const only = (s) => document.querySelectorAll(s).length === 1;
    const stable = (name) => !/\d{3,}|^[a-z]{1,3}$/i.test(name);
    const path = [];
    for (let node = element; node && node !== document.documentElement; node = node.parentElement) {
      if (node.id && stable(node.id) && only("#" + CSS.escape(node.id))) {
        path.unshift("#" + CSS.escape(node.id));
        return path.join(" > ");
      }
      const tag = node.localName;
      const classes = [...node.classList].filter(stable).slice(0, 3).map((c) => "." + CSS.escape(c)).join("");
      if (node === element && classes && only(tag + classes)) {
        return tag + classes;
      }
      const twins = node.parentElement ? [...node.parentElement.children].filter((c) => c.localName === tag) : [];
      path.unshift(twins.length > 1 ? `${tag}:nth-of-type(${twins.indexOf(node) + 1})` : tag);
    }
    path.unshift("html");
    return path.join(" > ");
  }

  let closePicker = null;

  function openPicker() {
    closePicker?.();
    const holder = document.createElement("div");
    holder.style.cssText = "all: initial; position: fixed; inset: 0; z-index: 2147483647;";
    if (darkStyle.isConnected) {
      // The page is inverted as a whole: invert the panel once more so that it keeps its own colours.
      holder.style.filter = "invert(1) hue-rotate(180deg)";
    }
    const root = holder.attachShadow({ mode: "closed" });
    root.innerHTML = `<style>
      .touch { position: fixed; inset: 0; touch-action: pan-y; }
      .box { position: fixed; border-radius: 14px; background: #6750a455; outline: 3px solid #c9bbfe; display: none; pointer-events: none; }
      .bar { position: fixed; left: 12px; right: 12px; bottom: 16px; padding: 14px; border-radius: 28px; background: #201e29;
             color: #e6e1ee; font: 500 15px/20px system-ui, sans-serif; box-shadow: 0 8px 32px #0008; }
      .hint { text-align: center; margin-bottom: 12px; }
      .row { display: flex; gap: 6px; }
      button { flex: 1; min-height: 48px; padding: 0 6px; border: 0; border-radius: 12px; font: inherit; color: #e6e1ee; background: #343140; }
      button:first-child { border-radius: 24px 12px 12px 24px; }
      button:last-child { border-radius: 12px 24px 24px 12px; }
      button.main { background: #c9bbfe; color: #2b1b52; }
      button:disabled { opacity: .4; }
    </style>
    <div class="touch"></div><div class="box"></div>
    <div class="bar"><div class="hint"></div><div class="row">
      <button id="wider"></button><button id="hide" class="main"></button><button id="restore"></button><button id="done"></button>
    </div></div>`;
    const $ = (s) => root.querySelector(s);
    $(".hint").textContent = text.hint;
    for (const id of ["wider", "hide", "restore", "done"]) {
      $("#" + id).textContent = text[id];
    }
    let picked = null;

    const pickable = (e) => e && e !== document.body && e !== document.documentElement && e !== holder;

    function show(element) {
      picked = pickable(element) ? element : null;
      const box = $(".box");
      $("#hide").disabled = !picked;
      $("#wider").disabled = !picked || !pickable(picked.parentElement);
      box.style.display = picked ? "block" : "none";
      if (picked) {
        const r = picked.getBoundingClientRect();
        Object.assign(box.style, { left: r.left + "px", top: r.top + "px", width: r.width + "px", height: r.height + "px" });
      }
    }

    async function save(change) {
      const state = await load();
      const selectors = change(state.erased[host] || []);
      if (selectors.length) {
        state.erased[host] = selectors;
      } else {
        delete state.erased[host];
      }
      await browser.storage.local.set({ erased: state.erased });
      applyErased(selectors);
      show(null);
    }

    const follow = () => show(picked);
    $(".touch").addEventListener("click", (event) => {
      holder.style.display = "none";
      const element = document.elementFromPoint(event.clientX, event.clientY);
      holder.style.display = "";
      show(element);
    });
    $("#wider").addEventListener("click", () => show(picked.parentElement));
    $("#hide").addEventListener("click", () => {
      const selector = selectorFor(picked);
      save((list) => [...new Set([...list, selector])]);
    });
    $("#restore").addEventListener("click", () => save(() => []));
    $("#done").addEventListener("click", () => closePicker());
    addEventListener("scroll", follow, { passive: true, capture: true });
    closePicker = () => {
      removeEventListener("scroll", follow, { capture: true });
      holder.remove();
      closePicker = null;
    };
    show(null);
    document.documentElement.append(holder);
  }

  browser.runtime.onMessage.addListener(async (message) => {
    switch (message.cmd) {
      case "refresh":
        await refresh();
        break;
      case "erase":
        openPicker();
        break;
      case "darkSite": {
        const state = await load();
        state.dark[host] = !darkStyle.isConnected;
        await browser.storage.local.set({ dark: state.dark });
        applyDark(state);
        break;
      }
    }
  });

  refresh();
  // The page's own background is only known once it has loaded.
  addEventListener("DOMContentLoaded", refresh, { once: true });
})();
