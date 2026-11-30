import { spawn } from 'node:child_process';
import { resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import net from 'node:net';

const root = resolve(fileURLToPath(new URL('.', import.meta.url)), '..');

function portInUse(port) {
  return new Promise((done) => {
    const socket = new net.Socket();
    socket.setTimeout(1000);
    socket.on('connect', () => { socket.destroy(); done(true); });
    socket.on('timeout', () => { socket.destroy(); done(false); });
    socket.on('error', () => { socket.destroy(); done(false); });
    socket.connect(port, '127.0.0.1');
  });
}

const parsedPort = Number(process.env.SERVER_PORT || 8080);
const backendPort = Number.isFinite(parsedPort) && parsedPort > 0 && parsedPort < 65536
  ? parsedPort
  : 8080;
const frontendPortRaw = Number(process.env.VITE_PORT || 5173);
const frontendPort = Number.isFinite(frontendPortRaw) && frontendPortRaw > 0 && frontendPortRaw < 65536
  ? frontendPortRaw
  : 5173;

const backendAlreadyRunning = await portInUse(backendPort);
const frontendPortInUse = await portInUse(frontendPort);

if (frontendPortInUse) {
  console.error(`frontend port ${frontendPort} is already in use`);
  process.exit(1);
}

let backend = null;
let frontend = null;
let shuttingDown = false;
let backendExited = false;

function shutdown() {
  if (shuttingDown) return;
  shuttingDown = true;
  if (backend) backend.kill();
  if (frontend) frontend.kill();
  process.exit();
}

process.on('SIGINT', shutdown);
process.on('SIGTERM', shutdown);

if (!backendAlreadyRunning) {
  backend = spawn('mvn', ['spring-boot:run'], {
    cwd: root,
    stdio: 'inherit',
    shell: true,
    env: { ...process.env, SERVER_PORT: String(backendPort) },
  });

  backend.on('error', (err) => {
    console.error(`failed to start backend: ${err.message}`);
    if (frontend) frontend.kill();
    process.exit(1);
  });

  backend.on('exit', (code) => {
    backendExited = true;
    if (shuttingDown) return;
    shuttingDown = true;
    if (code !== 0 && code !== null) console.error(`backend exited with code ${code}`);
    if (frontend) frontend.kill();
    process.exit(code === null ? 1 : (code ?? 0));
  });
}

async function waitForBackend(port, timeoutMs) {
  const start = Date.now();
  while (Date.now() - start < timeoutMs) {
    if (backendExited) return false;
    try {
      const res = await fetch(`http://127.0.0.1:${port}/actuator/health`, {
        signal: AbortSignal.timeout(1000),
      });
      if (res.ok) return true;
    } catch {
      // backend not ready yet
    }
    await new Promise((resolveTimer) => setTimeout(resolveTimer, 500));
  }
  return false;
}

const backendReady = await waitForBackend(backendPort, 120000);
if (!backendReady) {
  console.error('backend did not become ready in time');
  if (backend) backend.kill();
  process.exit(1);
}

frontend = spawn('npx', ['vite'], {
  cwd: resolve(root, 'frontend'),
  stdio: 'inherit',
  shell: true,
  env: {
    ...process.env,
    VITE_API_TARGET: `http://localhost:${backendPort}`,
    VITE_PORT: String(frontendPort),
  },
});

frontend.on('error', (err) => {
  console.error(`failed to start frontend: ${err.message}`);
  if (backend) backend.kill();
  process.exit(1);
});

frontend.on('exit', (code) => {
  if (shuttingDown) return;
  shuttingDown = true;
  if (backend && !backendAlreadyRunning) backend.kill();
  process.exit(code === null ? 1 : (code ?? 0));
});
