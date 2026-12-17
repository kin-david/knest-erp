// =============================================================================
// BOX OF ART ERP: Local Development Preview Server
// =============================================================================

const http = require('http');
const fs = require('fs');
const path = require('path');

const PORT = 3000;
const SPRING_BOOT_PORT = 8080;

const MIME_TYPES = {
  '.html': 'text/html; charset=UTF-8',
  '.css': 'text/css; charset=UTF-8',
  '.js': 'application/javascript; charset=UTF-8',
  '.json': 'application/json; charset=UTF-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon'
};

function dashboardPreviewPath(urlPath) {
  // Map application dashboard URLs to their templates in static preview mode.
  const dashboardPages = {
    'ict-department': 'ict-dashboard.html',
    'finance-department': 'finance-dashboard.html',
    'research-and-strategy-department': 'research-dashboard.html',
    'supply-chain-department': 'supply-chain-dashboard.html',
    'human-resource-department': 'hr-dashboard.html',
    'marketing-department': 'marketing-dashboard.html',
    'corporation-secretary-and-legal-department': 'legal-dashboard.html',
    'fund-management-department': 'investment-dashboard.html'
  };
  const dashboardMatch = urlPath.match(/^\/departments\/([^/]+)\/dashboard\/?$/);
  if (dashboardMatch && dashboardPages[dashboardMatch[1]]) {
    return '/department/' + dashboardPages[dashboardMatch[1]];
  }
  return urlPath;
}

function serveStatic(req, res, requestedPath) {
  const urlPath = dashboardPreviewPath(requestedPath);
  // Handle route aliases for previewing without Spring Boot
  let filePath = path.join(__dirname, urlPath);

  if (!fs.existsSync(filePath)) {
    // Check in src/main/resources/static or templates
    const staticPath = path.join(__dirname, 'src', 'main', 'resources', 'static', urlPath);
    const templatePath = path.join(__dirname, 'src', 'main', 'resources', 'templates', urlPath + (urlPath.endsWith('.html') ? '' : '.html'));

    if (fs.existsSync(staticPath)) {
      filePath = staticPath;
    } else if (fs.existsSync(templatePath)) {
      filePath = templatePath;
    } else {
      res.writeHead(404, { 'Content-Type': 'text/plain' });
      res.end('404 Not Found: ' + urlPath);
      return;
    }
  }

  if (fs.statSync(filePath).isDirectory()) {
    filePath = path.join(filePath, 'landing-page.html');
  }

  const ext = path.extname(filePath).toLowerCase();
  const contentType = MIME_TYPES[ext] || 'application/octet-stream';

  fs.readFile(filePath, (err, data) => {
    if (err) {
      res.writeHead(500, { 'Content-Type': 'text/plain' });
      res.end('Server Error: ' + err.message);
      return;
    }
    res.writeHead(200, { 'Content-Type': contentType });
    res.end(data);
  });
}

function backendUnavailable(res) {
  if (res.headersSent) { return; }
  res.writeHead(503, { 'Content-Type': 'text/html; charset=UTF-8' });
  res.end('<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>ERP login unavailable</title><body style="font:16px system-ui;max-width:640px;margin:12vh auto;padding:24px;color:#1d2b22"><h1>ERP login service is unavailable</h1><p>The static preview server cannot authenticate department accounts by itself. Start the Spring Boot application on port 8080, then return to this page and try again.</p><p><a href="http://localhost:8080/">Open the ERP application</a></p></body></html>');
}

const server = http.createServer((req, res) => {
  const rawPath = (req.url || '/').split('?')[0];
  let requestedPath = rawPath;
  try {
    requestedPath = decodeURIComponent(rawPath);
  } catch (_) {
    requestedPath = rawPath;
  }
  const urlPath = (requestedPath === '/' || requestedPath === '/index.html')
    ? '/landing-page.html'
    : requestedPath;

  // Authentication and protected dashboard routes belong to Spring Security.
  // Proxy them so the static preview can use the real login/session flow.
  if (/^\/(auth|developer|departments)(\/|$)/.test(urlPath)) {
    const proxy = http.request({
      hostname: '127.0.0.1',
      port: SPRING_BOOT_PORT,
      path: req.url,
      method: req.method,
      // Keep the preview origin's Host so Spring Security redirects (login,
      // dashboards, logout) stay on the same host and keep the session cookie.
      headers: { ...req.headers, host: req.headers.host || `localhost:${SPRING_BOOT_PORT}` }
    }, backendRes => {
      // Rewrite absolute backend redirects (e.g. http://localhost:8080/...) to
      // path-only so the browser follows them through this preview server.
      const headers = { ...backendRes.headers };
      if (typeof headers.location === 'string') {
        try {
          const target = new URL(headers.location, 'http://localhost');
          headers.location = target.pathname + target.search + target.hash;
        } catch (_) {
          /* leave the location header unchanged */
        }
      }
      res.writeHead(backendRes.statusCode || 502, headers);
      backendRes.pipe(res);
    });

    proxy.on('error', () => {
      if (req.method === 'GET' && /^\/departments\/[^/]+\/dashboard\/?$/.test(urlPath)) {
        serveStatic(req, res, urlPath);
      } else {
        backendUnavailable(res);
      }
    });
    req.pipe(proxy);
    return;
  }

  serveStatic(req, res, urlPath);
});

server.listen(PORT, '127.0.0.1', () => {
  console.log(`\n=======================================================`);
  console.log(`  BOX OF ART ERP Preview Server Running`);
  console.log(`  URL: http://localhost:${PORT}/`);
  console.log(`=======================================================\n`);
});

