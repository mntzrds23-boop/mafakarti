import fs from 'node:fs';
import path from 'node:path';

const rootDir = process.cwd();
const outDir = path.join(rootDir, 'www');

const WEB_FILES = [
  'index.html',
  'styles.css',
  'app.js',
  'manifest.json',
  'sw.js',
  'icon-192.png',
  'icon-512.png'
];

fs.rmSync(outDir, { recursive: true, force: true });
fs.mkdirSync(outDir, { recursive: true });

for (const file of WEB_FILES) {
  const src = path.join(rootDir, file);
  const dest = path.join(outDir, file);
  if (!fs.existsSync(src)) {
    throw new Error(`Missing required web asset: ${file}`);
  }
  fs.copyFileSync(src, dest);
}

console.log(`Copied ${WEB_FILES.length} web assets to www/`);
