import { launch } from 'cloakbrowser';

const licenseKey = process.env.CLOAKBROWSER_LICENSE_KEY;
if (!licenseKey) throw new Error('CLOAKBROWSER_LICENSE_KEY is not set (see .env.example)');

const browser = await launch({
  humanize: true,
  headless: false,
  licenseKey
});
const page = await browser.newPage();
await page.goto('https://www.baidu.com');
await browser.close();