# Selia Cycles web

[Open the Czech calendar](https://majkey25.github.io/SeliaCycles/app/) in a modern mobile or desktop browser. The public edition uses an isolated frame with an opaque origin. It keeps records in memory only. Reloading, leaving the page or losing the tab can erase the diary. Use **Záloha** to download an encrypted .scycles file. Check the download before leaving and restore it in a later session. A file provider can sync files according to the device settings.

The Pages workflow runs `node web/pages.mjs` to package the site and only the session assets in a new `_site` directory. The shared host cannot read the frame's DOM. The frame sends no messages to its parent, has no form submission or network API access and does not request persistent storage. The host still serves the code and must be trusted. The [web privacy notice](https://majkey25.github.io/SeliaCycles/#web) explains host access and file handling. The Play policy pages keep their existing addresses.

Run `node web/test/pages.cjs _site` with Playwright available for a synthetic browser check of the built artifact. The test intercepts the production URL and serves local files with the Pages CORS header. Set `MOBILE_WEBKIT=1` to test downloads and restore in mobile WebKit. Set `LIVE_PAGES=1` for the public deployment. The session edition omits offline installation and printing. The remaining setup instructions cover the separate persistent edition.

## Try the persistent edition locally

From the repository root run `python3 -m http.server 8765 --bind 127.0.0.1 --directory web` and open http://localhost:8765/. Node 22+ runs `node --test web/test/core.test.mjs` without packages. The app has no build step. Test it on iPhone using a trusted HTTPS origin and Safari → Share → Add to Home Screen; wait for the offline-ready notice before disconnecting. For production, publish only the app assets (not test or documentation files), with the page, manifest and worker at the same path level. Bump the worker cache version whenever its assets change. A device's clock and local timezone determine “today”.

## Included

Monthly calendar, explicit period start, daily bleeding/spotting, mood, pain, temperature, free-text symptoms and notes, editing/deleting, a simple next-start estimate using the median of the last six observed start-to-start intervals, and a print-friendly summary excluding free text. Empty/unknown days are not interpolated. No clinical conclusions, fertility or contraceptive claims. Wrong or missed starts skew estimates. Entries are stored in IndexedDB. Built-in native features not in the web edition include multi-profile, biometrics, widgets, native notifications, Android calendar mirroring, richer fertility modelling and native backup compatibility. No accounts, telemetry, APIs or third-party assets.

## Local data and deployment boundary

Use a **dedicated HTTPS origin**. Do not deploy sensitive records alongside unrelated projects on the same origin: subdirectories, separate IndexedDB names and service worker scopes are not origin isolation. The public page runs only the memory edition. Only public, local static application resources are fetched; opening or updating the web app exposes ordinary request metadata such as IP and time to the hosting provider. App code does not upload diary data. The document explicitly denies network connections, forms, plugins and remote scripts; for production also serve CSP as an HTTP header, including `frame-ancestors 'none'`, and `Referrer-Policy: no-referrer`. Do not add analytics, CDNs, remote fonts or widgets, and control origin updates. Legal/privacy and device review are required before public deployment.

IndexedDB is **not separately encrypted**; someone who controls the unlocked browser/device, same-origin code, OS backups, or a malicious browser extension may access it. Use a device lock and do not rely on browser storage alone. Browser data eviction, clearing website data, private browsing and reinstalling may lose records. Print and file-share destinations are user-controlled: select local storage if you don't want an OS cloud drive to sync them. Prefer a single editing window; simultaneous edits of the same day are last-write-wins.

## Portable backup

The web-only `.scycles` envelope contains version, random 16-byte salt, random 12-byte IV and ciphertext with its GCM authentication tag. Web Crypto performs PBKDF2-SHA-256 (600,000 iterations) and AES-256-GCM. The format identifier is authenticated as additional data. Use a strong unique passphrase of 12 or more characters. The password/key is never persisted. Restore authenticates, validates the entire file and asks before replacing data in one IndexedDB transaction. It will not read Android `.pc` or `.selia`. Forgotten passwords cannot be recovered. Backups and printed reports that were already shared are not erased by the in-app delete function.

## Manual acceptance checks

Use only invented dates and symptoms. Save and reopen a record, edit or remove it, mark two starts and inspect the estimate, cancel a restore, and try a wrong password before restoring successfully. Confirm the network log has no diary data while saving or exporting; test a cold reload offline after installation and test a real iPhone before claiming iOS support. The persistent edition is excluded from GitHub Pages.

The optional browser smoke test uses Playwright Chromium with synthetic records: with Playwright available on Node's module path and its browser installed, run `node web/test/browser.cjs`. Set `CHROMIUM_PATH` to an existing Chromium executable or `QA_SCREENSHOT` for an optional local capture. Neither dependency ships to users.

## Origin setup for persistent storage

Default: only exact loopback names (`localhost`, `127.0.0.1`, `[::1]`) are allowed. A shared `majkey25.github.io` production origin is always denied. The app mounts its editor, opens IndexedDB and registers its service worker only on an approved, secure, top-level origin. A subpath is not an origin, and neither a URL parameter nor user-controlled hostname can turn this gate on.

1. Choose a **separate HTTPS hostname** under your control, used only for the diary. Do not change the existing Pages site's domain, canonical policy URL, or Android listing. Verify DNS ownership and hosting configuration before publishing a link.
2. On the separate hosting project/origin, make `dedicatedOrigin` in `origin.js` the exact scheme and hostname (with port only if non-default), no path or trailing slash. Do not accept wildcards or embed this app in other pages. Bump the service-worker cache version when application files change.
3. Deploy the static assets from `web/`, except tests and the README, to the dedicated origin. Ensure JavaScript modules use a JS MIME type and HTTPS works. Rerun tests; on an actual iPhone verify install, restart offline, backup, restore and absence of diary data in network traffic.
4. Keep the public session separate. Preserve the existing privacy and legal URLs and the Android store links. Do not enable IndexedDB on the shared Pages origin.

## Journal workflow

Calendar, history and privacy are separate views. The day counter always uses the last explicitly marked start on or before today. History lists observed intervals and the number of recorded/bleeding days, not assumed duration. Bulk entry edits only confirmed dates: select a range, choose an intensity for previously unmarked days and confirm how many records will change. Entries with known flow retain their intensity. Clearing a range removes the flow and start flags only; other daily data survives. Last-range undo works in the same open session; conflict-aware transactions refuse to overwrite altered days. No fertility probabilities, medical diagnosis, automatic population of future days, or cloud sync. The v1 IndexedDB records and .scycles envelope remain unchanged. Run all tests with `node --test web/test/*.test.mjs`.

[Mobile calendar and history screenshots (synthetic data, Chromium)](test/evidence/journal-mobile.webp)
