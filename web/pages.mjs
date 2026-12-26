import {cp, mkdir, readFile, writeFile} from 'node:fs/promises';
import {join, resolve} from 'node:path';
import {fileURLToPath} from 'node:url';

// Only public assets enter the Pages artifact. Persistent storage stays in the separate local app.
const web = fileURLToPath(new URL('.', import.meta.url));
const dest = resolve(process.argv[2] || '_site');
await mkdir(dest, {recursive: false});
await cp(join(web, '../site'), dest, {recursive: true});
const session = join(dest, 'app/session');
await mkdir(session);
for (const name of ['app.css', 'app.js', 'core.mjs', 'journal.mjs', 'session.mjs', 'icon-192.png']) {
  await cp(join(web, name), join(session, name));
}
await cp(join(web, '../LICENSE'), join(session, 'LICENSE.txt'));
const template = await readFile(join(web, 'index.html'), 'utf8');
const body = template.match(/<template id="calendar-template">[\s\S]*?<\/template>/)[0];
await writeFile(join(session, 'index.html'), `<!doctype html>
<html lang="cs"><head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="referrer" content="no-referrer">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'self'; style-src 'self'; img-src 'self'; connect-src 'none'; base-uri 'none'; form-action 'none'; worker-src 'none'">
<link rel="stylesheet" href="app.css">
<title>Selia Cycles</title>
<script type="module" src="app.js"></script>
</head><body>
<main id="origin-notice">Kalendář se nepodařilo otevřít. Použij aktuální prohlížeč a otevři hlavní stránku kalendáře přes HTTPS.</main>
${body}
</body></html>`);
