// eslint-disable-next-line import/no-extraneous-dependencies, @typescript-eslint/no-var-requires
const { createProxyMiddleware } = require('http-proxy-middleware');

export default function (app) {
  app.use(
    '/api',
    createProxyMiddleware({
      target: 'http://localhost:8080',
      changeOrigin: true,
    })
  );
}
