const fs = require('fs');
const path = require('path');

function walk(dir, files = []) {
  const entries = fs.readdirSync(dir, { withFileTypes: true });
  for (const e of entries) {
    if (e.name === 'node_modules' || e.name === '.next' || e.name === 'scripts') continue;
    const res = path.resolve(dir, e.name);
    if (e.isDirectory()) walk(res, files);
    else if (/\.(tsx|ts|jsx|js)$/i.test(e.name)) files.push(res);
  }
  return files;
}

const root = path.resolve(__dirname, '..');
const files = walk(root);
const missing = [];
for (const file of files) {
  // skip test helpers and test files
  if (file.includes('/__tests__/') || file.endsWith('jest.setup.js')) continue;
  const src = fs.readFileSync(file, 'utf8');
  const imageRegex = /<Image\b[\s\S]*?>/g;
  const imgRegex = /<img\b[\s\S]*?>/g;
  let m;
  while ((m = imageRegex.exec(src)) !== null) {
    const tag = m[0];
    if (!/\balt\s*=/.test(tag)) {
      const line = src.slice(0, m.index).split('\n').length;
      missing.push({ file, line, tag: tag.replace(/\n/g, ' ') });
    }
  }
  while ((m = imgRegex.exec(src)) !== null) {
    const tag = m[0];
    if (!/\balt\s*=/.test(tag)) {
      const line = src.slice(0, m.index).split('\n').length;
      missing.push({ file, line, tag: tag.replace(/\n/g, ' ') });
    }
  }
}

if (missing.length === 0) {
  console.log('OK: no image tags missing alt attributes (heuristic scan).');
  process.exit(0);
}

for (const it of missing) {
  console.log(`${it.file}:${it.line}: ${it.tag}`);
}
process.exit(1);
