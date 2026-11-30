import { launch } from 'cloakbrowser';

// const browser = await launch(license_key="cb_df9c6391785343b2b548f995479a724f", humanize=True);
const browser = await launch({
  humanize: true,
  headless: false,
  licenseKey: "cb_df9c6391785343b2b548f995479a724f"
});
const page = await browser.newPage();
await page.goto('https://www.baidu.com');
await browser.close();