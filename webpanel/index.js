const { createServer } = require('http');
const { parse } = require('url');
const next = require('next');
const { loadEnvConfig } = require('@next/env');

// Boost stack size for memory-limited environments
if (process.env.NODE_OPTIONS === undefined) {
  process.env.NODE_OPTIONS = '--stack-size=10000';
}

const { execSync } = require('child_process');
const fs = require('fs');
const path = require('path');

loadEnvConfig(process.cwd());

const dev = false;
const port = process.env.PORT || 25598;

// --- PTERODACTYL AUTO-BUILD LOGIC ---
const nextDir = path.join(process.cwd(), '.next');
if (!fs.existsSync(nextDir)) {
  console.log('\n========================================');
  console.log('🥭 MANGO DASHBOARD: INITIAL SETUP');
  console.log('First-time run detected. Building dashboard...');
  console.log('This may take a minute... please wait.');
  console.log('========================================\n');
  try {
    execSync('npm run build', { stdio: 'inherit' });
    console.log('\n✅ Build complete! Starting server...\n');
  } catch (err) {
    console.error('\n❌ Build failed! Please check your memory limits.\n');
    process.exit(1);
  }
}

const app = next({ dev });
const handle = app.getRequestHandler();

app.prepare().then(() => {
  createServer((req, res) => {
    const parsedUrl = parse(req.url, true);
    const { pathname } = parsedUrl;

    // --- MANGO CONSOLE MONITORING ---
    const timestamp = new Date().toLocaleTimeString();
    
    // Log sensitive or important actions
    if (pathname.includes('/api/auth')) {
      console.log(`[${timestamp}] 🔐 AUTH ACTION: ${req.method} ${pathname}`);
    } else if (pathname === '/login') {
      console.log(`[${timestamp}] 👤 LOGIN PAGE ACCESSED`);
    } else if (pathname.startsWith('/api/')) {
      console.log(`[${timestamp}] 📡 API CALL: ${pathname}`);
    } else if (!pathname.startsWith('/_next') && !pathname.includes('.')) {
      console.log(`[${timestamp}] 📄 PAGE LOAD: ${pathname}`);
    }

    // Handle the request
    handle(req, res, parsedUrl);
  }).listen(port, '0.0.0.0', (err) => {
    if (err) throw err;
    console.log(`\n========================================`);
    console.log(`🥭 MANGO DASHBOARD ONLINE`);
    console.log(`📍 URL: http://0.0.0.0:${port}`);
    console.log(`⏰ Started: ${new Date().toLocaleString()}`);
    console.log(`========================================\n`);
  });
}).catch(err => {
  console.error('> Startup Error:', err);
  process.exit(1);
});
