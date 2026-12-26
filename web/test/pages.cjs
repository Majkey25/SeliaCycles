// Run against the staged Pages artifact, or use LIVE_PAGES=1 after publication.
const {chromium, webkit} = require('playwright');
const mobileWebKit = process.env.MOBILE_WEBKIT === '1';
const assert = require('node:assert/strict');
const path = require('node:path');
const base = 'https://majkey25.github.io/SeliaCycles/';
const root = path.resolve(process.argv[2] || '_site');
const evidence = process.env.QA_DIR;
const live = process.env.LIVE_PAGES === '1';

(async () => {
  const browser = mobileWebKit ? await webkit.launch() :
    await chromium.launch({executablePath: process.env.CHROMIUM_PATH || undefined});
  try {
    const errors = [], requests = [];
    const context = await browser.newContext({locale: 'cs-CZ', timezoneId:'Europe/Prague', acceptDownloads:true,
      isMobile:mobileWebKit, hasTouch:mobileWebKit});
    context.on('request', r => requests.push([r.method(),r.url()]));
    if (!live) await context.route('**/*', route => {
      const url = route.request().url();
      if (!url.startsWith(base)) return route.abort();
      const file = url.slice(base.length) + (url.endsWith('/') ? 'index.html' : '');
      return route.fulfill({path:path.join(root,file),headers:{'Access-Control-Allow-Origin':'*'}});
    });
    const page = await context.newPage();
    page.on('pageerror', e => errors.push(e.message));
    page.on('console', m => { if (m.type()==='error') console.error(m.text()); });
    page.setDefaultTimeout(15000);
    for (const width of [1440,390,320,768]) {
      await page.setViewportSize({width,height:width===1440?920:844});
      if (evidence && [390,1440].includes(width)) {
        for(const [name,route] of [['privacy',''],['legal','legal.html'],['cs','legal-cs.html']]){
          assert.equal((await page.goto(base+route)).status(),200);
          await page.screenshot({path:path.join(evidence,'after-'+name+'-'+width+'.png')});
        }
      }
      assert.equal((await page.goto(base+'app/')).status(),200);
      const frame = page.frameLocator('iframe'), el = s => frame.locator(s);
      await el('#fields:enabled').waitFor();
      const doc = page.frames()[1];
      assert.equal(await doc.evaluate(() => window.origin), 'null');
      // WebKit emits a page error on the deliberate cross-origin access probe.
      if (!mobileWebKit) assert.equal(await page.evaluate(() => document.querySelector('iframe').contentDocument),null);
      assert.equal(await doc.evaluate(() => document.documentElement.scrollWidth>innerWidth),false);
      if (evidence && [390,1440].includes(width))
        await page.screenshot({path:path.join(evidence,'after-app-'+width+'.png')});
      if (width !== 390) continue;
      await el('#flow').selectOption('medium');
      await el('#start').check();
      await el('#note').fill('SYNTHETIC_120');
      await el('#entry button.primary').click();
      await el('#status').filter({hasText:'Den je zapsaný'}).waitFor();
      await el('#range-panel summary').click();
      await el('#range-mode').selectOption('clear');
      await el('#range-apply').click();
      await el('dialog button.primary').click();
      await el('#range-undo').click();
      await el('#start:checked').waitFor();
      assert.equal(await el('#note').inputValue(),'SYNTHETIC_120');
      await el('#save-copy').click();
      const password = 'Synthetic-example-726';
      await el('#password').fill(password);
      const downloaded = page.waitForEvent('download');
      await el('#backup').click();
      const file = await (await downloaded).path();
      await page.reload();
      await el('#fields:enabled').waitFor();
      assert.equal(await el('#note').inputValue(),'');
      await el('#save-copy').click();
      await el('#password').fill('wrong-password');
      await el('#file').setInputFiles(file);
      await el('#status').filter({hasText:'Chybné heslo'}).waitFor();
      await el('#password').fill(password);
      await el('#file').setInputFiles(file);
      await el('dialog button.primary').click();
      await el('[data-view=calendar]').click();
      assert.equal(await el('#note').inputValue(),'SYNTHETIC_120');
      await el('#remove').click();
      await el('dialog button:not(.primary)').click();
      assert.equal(await el('#note').inputValue(),'SYNTHETIC_120');
      await el('[data-view=history]').click();
      await el('.history-row').click();
      await el('#remove').click();
      await el('dialog button.primary').click();
      assert.equal(await el('#note').inputValue(),'');
    }
    assert.deepEqual(errors,[]);
    assert.deepEqual(await page.evaluate(async () => [localStorage.length,sessionStorage.length,(await indexedDB.databases()).length,(await navigator.serviceWorker.getRegistrations()).length]),[0,0,0,0]);
    assert.deepEqual(requests.filter(([method,url]) => method!=='GET'||(!url.startsWith(base)&&!url.startsWith('blob:'))||/[?#]|SYNTHETIC_120/.test(url)),[]);
    if (!live) {
      // Even if an unrelated site repeats the public authorization message, no controls mount.
      await page.route('https://unrelated.test/', route => route.fulfill({contentType:'text/html',
        body:'<iframe sandbox="allow-scripts" src="'+base+'app/session/index.html" onload="this.contentWindow.postMessage(\'selia:open\',\'*\')"></iframe>'}));
      await page.goto('https://unrelated.test/');
      const embedded = page.frameLocator('iframe');
      await embedded.locator('#origin-notice').waitFor();
      assert.equal(await embedded.locator('input,textarea,form').count(),0);
    }
    console.log({live, mobileWebKit, widths:[1440,390,320,768], staticRequests:requests.length, errors});
  } finally { await browser.close(); }
})().catch(error=>{console.error(error);process.exitCode=1;});
