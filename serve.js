// =============================================================================
// BOX OF ART ERP: Local Development Preview Server
// =============================================================================

const http = require('http');
const fs = require('fs');
const path = require('path');

const PORT = 3000;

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

const server = http.createServer((req, res) => {
  let urlPath = req.url.split('?')[0];
  if (urlPath === '/' || urlPath === '') {
    urlPath = '/landing-page.html';
  }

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
});

server.listen(PORT, '127.0.0.1', () => {
  console.log(`\n=======================================================`);
  console.log(`  BOX OF ART ERP Preview Server Running`);
  console.log(`  URL: http://localhost:${PORT}/`);
  console.log(`=======================================================\n`);
});

