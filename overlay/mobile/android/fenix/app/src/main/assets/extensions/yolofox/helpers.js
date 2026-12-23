/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

"use strict";

// Runs in every frame: refuses cookies, keeps sound playing in the background, sets the video speed.
// The speed panel and the "continue reading" button live in the top frame only.
(() => {
  if (!location.hostname) {
    return;
  }

  const ru = navigator.language.startsWith("ru");
  const text = ru
    ? { speed: "Скорость видео", done: "Готово", resume: "Продолжить с", close: "Закрыть" }
    : { speed: "Video speed", done: "Done", resume: "Continue from", close: "Close" };

  const top = window === window.top;
  // Everything is off until the settings are read.
  const flags = { cookies: false, background: false, place: false };

  // --- Sound in the background ---

  const allMedia = () => [...document.querySelectorAll("video, audio")];
  const isPlaying = () => allMedia().some((m) => !m.paused && !m.ended && !m.muted && m.volume > 0);
  let masked = false;

  // Sites pause the video when they learn that the page is hidden. They are not told while something plays.
  window.addEventListener(
    "visibilitychange",
    (event) => {
      if (document.hidden) {
        masked = flags.background && isPlaying();
      }
      if (masked) {
        event.stopImmediatePropagation();
        masked = document.hidden;
      }
    },
    true
  );
  try {
    const page = document.wrappedJSObject;
    const define = (name, get) => Object.defineProperty(page, name, { configurable: true, get: exportFunction(get, window) });
    define("hidden", () => !masked && document.hidden);
    define("visibilityState", () => (masked ? "visible" : document.visibilityState));
  } catch (e) {
    console.warn("YoloFox: background sound is not available here", e);
  }

  // --- Video speed ---

  let rate = 0;
  const speedUp = (media) => {
    if (rate && media.playbackRate !== rate) {
      media.playbackRate = rate;
    }
  };
  for (const type of ["play", "loadedmetadata"]) {
    document.addEventListener(type, (event) => event.target instanceof HTMLMediaElement && speedUp(event.target), true);
  }

  // --- Cookie notices ---

  // Buttons that refuse, never ones that agree or open settings.
  const REFUSE = [
    "#onetrust-reject-all-handler",
    "#CybotCookiebotDialogBodyButtonDecline",
    "#CybotCookiebotDialogBodyLevelButtonLevelOptinDeclineAll",
    "#didomi-notice-disagree-button",
    ".didomi-continue-without-agreeing",
    "#truste-consent-required",
    ".cky-btn-reject",
    ".cmplz-deny",
    ".osano-cm-denyAll",
    ".cm-btn-decline",
    ".iubenda-cs-reject-btn",
    "#axeptio_btn_dismiss",
    "[data-tid='banner-decline']",
    "[data-cookiefirst-action='reject']",
    "button.sp_choice_type_13",
    ".moove-gdpr-infobar-reject-btn",
    "#tarteaucitronAllDenied2",
    "#cn-refuse-cookie",
    "#cc-main [data-role='necessary']",
    "#shopify-pc__banner__btn-decline",
    "#ccc-notify-reject",
    "#W0wltc",
  ].join(",");
  const REFUSE_IN_SHADOW = [
    ["#usercentrics-root", "[data-testid='uc-deny-all-button']"],
    ["#usercentrics-cmp-ui", "#deny"],
  ];

  function refuseCookies() {
    const inShadow = REFUSE_IN_SHADOW.map(([host, button]) => document.querySelector(host)?.openOrClosedShadowRoot?.querySelector(button));
    const button = [...document.querySelectorAll(REFUSE), ...inShadow].find((b) => b?.getClientRects().length);
    button?.click();
    return Boolean(button);
  }

  function watchCookies() {
    if (refuseCookies()) {
      return;
    }
    let waiting = 0;
    const stop = () => {
      observer.disconnect();
      clearTimeout(waiting);
      clearTimeout(limit);
    };
    const observer = new MutationObserver(() => {
      waiting ||= setTimeout(() => {
        waiting = 0;
        if (refuseCookies()) {
          stop();
        }
      }, 300);
    });
    const limit = setTimeout(stop, 15000);
    observer.observe(document.documentElement, { childList: true, subtree: true });
  }

  // --- Panels ---

  let closePanel = null;

  function panel(html, onReady) {
    closePanel?.();
    const holder = document.createElement("div");
    holder.style.cssText = "all: initial; position: fixed; left: 12px; right: 12px; bottom: 16px; z-index: 2147483647;";
    if (globalThis.yoloIsDarkened?.()) {
      holder.style.filter = "invert(1) hue-rotate(180deg)";
    }
    const root = holder.attachShadow({ mode: "closed" });
    root.innerHTML = `<style>
      .bar { padding: 14px; border-radius: 28px; background: #201e29; color: #e6e1ee; font: 500 15px/20px system-ui, sans-serif;
             box-shadow: 0 8px 32px #0008; animation: in .42s cubic-bezier(.3, 1.4, .5, 1); }
      @keyframes in { from { transform: translateY(28px); opacity: 0; } }
      @media (prefers-reduced-motion: reduce) { .bar { animation: none; } }
      .hint { text-align: center; margin-bottom: 12px; }
      .row { display: flex; gap: 4px; }
      button { flex: 1; min-height: 52px; padding: 0 4px; border: 0; border-radius: 12px; font: inherit; color: #e6e1ee; background: #343140; }
      button:first-child { border-radius: 26px 12px 12px 26px; }
      button:last-child { border-radius: 12px 26px 26px 12px; }
      button.main { background: #c9bbfe; color: #2b1b52; }
      button.wide { flex: 4; }
    </style><div class="bar">${html}</div>`;
    closePanel = () => {
      holder.remove();
      closePanel = null;
    };
    onReady(root);
    document.documentElement.append(holder);
  }

  function speedPanel() {
    const speeds = [0.5, 1, 1.25, 1.5, 2, 3];
    panel(`<div class="hint"></div><div class="row">${speeds.map((s) => `<button data-speed="${s}">${s}×</button>`).join("")}</div>`, (root) => {
      root.querySelector(".hint").textContent = text.speed;
      const buttons = [...root.querySelectorAll("button")];
      const mark = () => buttons.forEach((b) => b.classList.toggle("main", Number(b.dataset.speed) === (rate || 1)));
      for (const button of buttons) {
        button.addEventListener("click", () => {
          rate = Number(button.dataset.speed);
          mark();
          browser.runtime.sendMessage({ cmd: "speed", value: rate });
          setTimeout(() => closePanel?.(), 450);
        });
      }
      mark();
    });
  }

  // --- Reading position ---

  const pageHeight = () => document.documentElement.scrollHeight;
  const isLong = () => pageHeight() > 3 * innerHeight;

  async function watchPlace() {
    const url = () => location.href.split("#")[0];
    let waiting = 0;
    addEventListener(
      "scroll",
      () => {
        clearTimeout(waiting);
        waiting = setTimeout(() => {
          if (flags.place && isLong()) {
            const read = (scrollY + innerHeight) / pageHeight();
            // The first screen keeps the old place, the end of the page forgets it.
            if (scrollY > innerHeight) {
              const ratio = read < 0.95 ? scrollY / pageHeight() : 0;
              browser.runtime.sendMessage({ cmd: "savePlace", url: url(), ratio }).catch(() => {});
            }
          }
        }, 1000);
      },
      { passive: true }
    );

    const arrival = performance.getEntriesByType("navigation")[0]?.type;
    if (location.hash || (arrival && arrival !== "navigate")) {
      return;
    }
    const ratio = await browser.runtime.sendMessage({ cmd: "getPlace", url: url() }).catch(() => 0);
    if (!ratio || !isLong() || scrollY > innerHeight) {
      return;
    }
    panel(`<div class="row"><button class="main wide" id="go"></button><button id="no">✕</button></div>`, (root) => {
      root.querySelector("#go").textContent = `${text.resume} ${Math.round(ratio * 100)}%`;
      root.querySelector("#no").setAttribute("aria-label", text.close);
      const mine = closePanel;
      const close = () => closePanel === mine && mine();
      root.querySelector("#go").addEventListener("click", () => {
        scrollTo({ top: ratio * pageHeight(), behavior: "smooth" });
        close();
      });
      root.querySelector("#no").addEventListener("click", close);
      setTimeout(close, 8000);
    });
  }

  // --- Start ---

  browser.runtime.onMessage.addListener((message) => {
    switch (message.cmd) {
      case "speedPanel":
        if (top) {
          speedPanel();
        }
        break;
      case "speed":
        rate = message.value;
        allMedia().forEach(speedUp);
        break;
      case "flag":
        flags[message.key] = message.on;
        break;
    }
  });

  const loaded = new Promise((resolve) => {
    if (document.readyState === "loading") {
      addEventListener("DOMContentLoaded", resolve, { once: true });
    } else {
      resolve();
    }
  });
  browser.storage.local.get({ cookies: true, background: true, place: true }).then(async (saved) => {
    Object.assign(flags, saved);
    await loaded;
    if (flags.cookies) {
      watchCookies();
    }
    if (top && flags.place) {
      watchPlace();
    }
  });
})();
