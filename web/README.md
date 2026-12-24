# Selia Cycles web

A Czech-language, dependency-free installable web edition, isolated from the Android build and existing website. It is not deployed by this branch. No original files are changed.

## Try it locally

From the repository root run `python3 -m http.server 8765 --bind 127.0.0.1 --directory web` and open http://localhost:8765/. Node 22+ runs `node --test web/test/core.test.mjs` without packages. The app has no build step. Test it on iPhone using a trusted HTTPS origin and Safari → Share → Add to Home Screen; wait for the offline-ready notice before disconnecting. For production, publish only the app assets (not test or documentation files), with the page, manifest and worker at the same path level. Bump the worker cache version whenever its assets change. A device's clock and local timezone determine “today”.

## Included

Monthly calendar, explicit period start, daily bleeding/spotting, mood, pain, temperature, free-text symptoms and notes, editing/deleting, a simple next-start estimate using the median of the last six observed start-to-start intervals, and a print-friendly summary excluding free text. Empty/unknown days are not interpolated. No clinical conclusions, fertility or contraceptive claims. Wrong or missed starts skew estimates. Entries are stored in IndexedDB. Built-in native features not in the web edition include multi-profile, biometrics, widgets, native notifications, Android calendar mirroring, richer fertility modelling and native backup compatibility. No accounts, telemetry, APIs or third-party assets.

## Local data and deployment boundary

Use a **dedicated HTTPS origin**. Do not deploy sensitive records alongside unrelated projects on the same origin: subdirectories, separate IndexedDB names and service worker scopes are not origin isolation. The existing Android project's Pages site and policies are unchanged. Only public, local static application resources are fetched; opening or updating the web app exposes ordinary request metadata such as IP and time to the hosting provider. App code does not upload diary data. The document explicitly denies network connections, forms, plugins and remote scripts; for production also serve CSP as an HTTP header, including `frame-ancestors 'none'`, and `Referrer-Policy: no-referrer`. Do not add analytics, CDNs, remote fonts or widgets, and control origin updates. Legal/privacy and device review are required before public deployment.

IndexedDB is **not separately encrypted**; someone who controls the unlocked browser/device, same-origin code, OS backups, or a malicious browser extension may access it. Use a device lock and do not rely on browser storage alone. Browser data eviction, clearing website data, private browsing and reinstalling may lose records. Print and file-share destinations are user-controlled: select local storage if you don't want an OS cloud drive to sync them. Prefer a single editing window; simultaneous edits of the same day are last-write-wins.

## Portable backup

The web-only `.scycles` envelope contains version, random 16-byte salt, random 12-byte IV and ciphertext with its GCM authentication tag. Web Crypto performs PBKDF2-SHA-256 (600,000 iterations) and AES-256-GCM. The format identifier is authenticated as additional data. Use a strong unique passphrase of 12 or more characters. The password/key is never persisted. Restore authenticates, validates the entire file and asks before replacing data in one IndexedDB transaction. It will not read Android `.pc` or `.selia`. Forgotten passwords cannot be recovered. Backups and printed reports that were already shared are not erased by the in-app delete function.

## Manual acceptance checks

Use only invented dates and symptoms. Save and reopen a record, edit or remove it, mark two starts and inspect the estimate, cancel a restore, and try a wrong password before restoring successfully. Confirm the network log has no diary data while saving or exporting; test a cold reload offline after installation and test a real iPhone before claiming iOS support. No Play/App Store publication or GitHub Pages configuration is included.

The optional browser smoke test uses Playwright Chromium with synthetic records: with Playwright available on Node's module path and its browser installed, run `node web/test/browser.cjs`. Set `CHROMIUM_PATH` to an existing Chromium executable or `QA_SCREENSHOT` for an optional local capture. Neither dependency ships to users.
