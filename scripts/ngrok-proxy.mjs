import http from 'node:http';

const PORT = Number(process.env.NGROK_PROXY_PORT || 3000);
const FRONTEND_TARGET = new URL(process.env.FRONTEND_TARGET || 'http://127.0.0.1:8081');
const BACKEND_TARGET = new URL(process.env.BACKEND_TARGET || 'http://127.0.0.1:9090');

process.on('uncaughtException', (error) => {
  console.error('proxy uncaught exception:', error.message);
});

process.on('unhandledRejection', (error) => {
  console.error('proxy unhandled rejection:', error);
});

function proxyRequest(req, res) {
  const isBackend = req.url?.startsWith('/api') || req.url?.startsWith('/ws');
  const target = isBackend ? BACKEND_TARGET : FRONTEND_TARGET;
  const options = {
    hostname: target.hostname,
    port: target.port,
    protocol: target.protocol,
    method: req.method,
    path: req.url,
    headers: {
      ...req.headers,
      host: target.host
    }
  };

  const proxy = http.request(options, (proxyRes) => {
    res.writeHead(proxyRes.statusCode || 502, proxyRes.headers);
    proxyRes.on('error', () => {
      if (!res.destroyed) {
        res.destroy();
      }
    });
    proxyRes.pipe(res);
  });

  proxy.on('error', () => {
    if (!res.headersSent) {
      res.writeHead(502, { 'Content-Type': 'text/plain' });
    }
    res.end(`Proxy target is not ready: ${target.origin}`);
  });

  req.on('error', () => proxy.destroy());
  res.on('error', () => proxy.destroy());
  res.on('close', () => {
    if (!proxy.destroyed) {
      proxy.destroy();
    }
  });
  req.pipe(proxy);
}

const server = http.createServer(proxyRequest);

server.on('upgrade', (req, socket, head) => {
  const target = req.url?.startsWith('/api') || req.url?.startsWith('/ws') ? BACKEND_TARGET : FRONTEND_TARGET;
  const proxy = http.request({
    hostname: target.hostname,
    port: target.port,
    protocol: target.protocol,
    method: req.method,
    path: req.url,
    headers: {
      ...req.headers,
      host: target.host
    }
  });

  proxy.on('upgrade', (proxyRes, proxySocket) => {
    proxySocket.on('error', () => socket.destroy());
    socket.on('error', () => proxySocket.destroy());
    socket.write(`HTTP/${proxyRes.httpVersion} ${proxyRes.statusCode} ${proxyRes.statusMessage}\r\n`);
    for (const [key, value] of Object.entries(proxyRes.headers)) {
      if (value !== undefined) {
        socket.write(`${key}: ${Array.isArray(value) ? value.join(', ') : value}\r\n`);
      }
    }
    socket.write('\r\n');
    proxySocket.pipe(socket);
    socket.pipe(proxySocket);
  });

  proxy.on('error', () => socket.destroy());
  socket.on('error', () => proxy.destroy());
  proxy.end(head);
});

server.listen(PORT, '127.0.0.1', () => {
  console.log(`ngrok proxy ready on http://localhost:${PORT}`);
  console.log(`frontend -> ${FRONTEND_TARGET.origin}`);
  console.log(`backend  -> ${BACKEND_TARGET.origin}`);
});
