import { spawn } from 'node:child_process';
import { resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = resolve(fileURLToPath(new URL('.', import.meta.url)), '..');

const backend = spawn('mvn', ['spring-boot:run'], {
  cwd: root,
  stdio: 'inherit',
  shell: true,
});

const frontend = spawn('npx', ['vite'], {
  cwd: resolve(root, 'frontend'),
  stdio: 'inherit',
  shell: true,
});

function shutdown() {
  backend.kill();
  frontend.kill();
  process.exit();
}

process.on('SIGINT', shutdown);
process.on('SIGTERM', shutdown);

backend.on('exit', (code) => {
  if (code !== 0) console.error(`backend exited with code ${code}`);
  frontend.kill();
  process.exit(code ?? 0);
});

frontend.on('exit', (code) => {
  backend.kill();
  process.exit(code ?? 0);
});
