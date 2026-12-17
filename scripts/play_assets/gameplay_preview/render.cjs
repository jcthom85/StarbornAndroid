const fs = require('node:fs/promises');
const path = require('node:path');
const { chromium } = require('playwright');

const project = path.resolve(__dirname, '../../..');
const assets = path.join(project, 'scripts/play_assets');
const scenes = [
  { name: 'exploration', title: 'Exploration', file: 'screenshot3_exploration.png' },
  { name: 'combat', title: 'Combat', file: 'screenshot4_combat.png' },
  { name: 'crew-story', title: 'Crew & story', file: 'screenshot_astra_crew.png' },
];

async function dataUrl(file, type) {
  return `data:${type};base64,${(await fs.readFile(file)).toString('base64')}`;
}

async function main() {
  const logo = await dataUrl(path.join(project, 'app/src/main/res/drawable-nodpi/title_logo_starborn.webp'), 'image/webp');
  const font = await dataUrl(path.join(project, 'app/src/main/res/font/source_sans3_regular.ttf'), 'font/ttf');
  const heading = await dataUrl(path.join(project, 'app/src/main/res/font/oxanium_bold.ttf'), 'font/ttf');
  for (const scene of scenes) {
    scene.image = await dataUrl(path.join(assets, scene.file), 'image/png');
  }
  const styles = `
    @font-face { font-family: Source; src: url('${font}'); }
    @font-face { font-family: Oxanium; src: url('${heading}'); }
    * { box-sizing: border-box; }
    html, body { margin: 0; }
    body { color: #f6edd4; font-family: Source, sans-serif; background: #07121e; }
    .poster { width: 1800px; height: 1800px; padding: 60px; background: radial-gradient(ellipse at 12% 0%, #183748 0%, #0b1c2c 34%, #07121e 73%); }
    header { height: 300px; display: flex; align-items: center; justify-content: space-between; padding-right: 18px; margin-bottom: 32px; }
    .logo { width: 490px; height: 300px; object-fit: contain; }
    .heading { text-align: right; }
    .eyebrow { color: #e4b65c; font-size: 32px; letter-spacing: 4px; margin-bottom: 16px; }
    h1 { font: 64px Oxanium, sans-serif; margin: 0; }
    .grid { display: grid; grid-template-columns: repeat(3, 540px); gap: 30px; }
    h2 { margin: 0 0 20px; font: 44px Oxanium, sans-serif; }
    .capture { display: block; width: 540px; height: 1200px; object-fit: contain; outline: 2px solid #3e6776; outline-offset: 0; }
    footer { margin-top: 35px; display: flex; justify-content: space-between; align-items: center; font-size: 32px; color: #b3c6cd; }
    footer .invite { color: #e9c478; }
    .single { width: 1200px; height: 2880px; }
    .single header { height: 250px; margin-bottom: 30px; padding: 0; }
    .single .logo { width: 340px; height: 230px; }
    .single h1 { font-size: 56px; }
    .single .eyebrow { font-size: 26px; }
    .single .capture { width: 1080px; height: 2400px; }
    .single footer { font-size: 29px; margin-top: 34px; }
  `;
  const browser = await chromium.launch({ executablePath: '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome', headless: true });
  try {
    const page = await browser.newPage({ deviceScaleFactor: 1 });
    const overview = `<main class="poster"><header><img class="logo" src="${logo}" alt="Starborn"><div class="heading"><div class="eyebrow">PRIVATE BETA</div><h1>Gameplay preview</h1></div></header><section class="grid">${scenes.map(scene => `<article><h2>${scene.title}</h2><img class="capture" src="${scene.image}" alt="${scene.title} screenshot"></article>`).join('')}</section><footer><span>Captured in-game on Android</span><span class="invite">You’re invited.</span></footer></main>`;
    const pages = [{ name: 'starborn-gameplay-overview', width: 1800, height: 1800, body: overview }];
    for (const scene of scenes) {
      pages.push({ name: `starborn-${scene.name}`, width: 1200, height: 2880, body: `<main class="poster single"><header><img class="logo" src="${logo}" alt="Starborn"><div class="heading"><div class="eyebrow">PRIVATE BETA</div><h1>${scene.title}</h1></div></header><img class="capture" src="${scene.image}" alt="${scene.title} screenshot"><footer><span>Captured in-game on Android</span><span class="invite">You’re invited.</span></footer></main>` });
    }
    for (const item of pages) {
      await page.setViewportSize({ width: item.width, height: item.height });
      await page.setContent(`<!doctype html><html><head><meta charset="utf-8"><style>${styles}</style></head><body>${item.body}</body></html>`);
      await page.evaluate(async () => {
        await document.fonts.ready;
        await Promise.all(Array.from(document.images, image => image.decode()));
      });
      await page.screenshot({ path: path.join(__dirname, `${item.name}.jpg`), type: 'jpeg', quality: 90 });
      console.log(`Rendered ${item.name}.jpg (${item.width} × ${item.height})`);
    }
  } finally {
    await browser.close();
  }
}

main().catch(error => { console.error(error); process.exitCode = 1; });
