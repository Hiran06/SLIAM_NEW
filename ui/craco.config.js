const CracoLessPlugin = require('craco-less');

module.exports = ({ env }) => {
  return {
    devServer: {
      proxy: {
        '/': {
          target: process.env.REACT_APP_API_URL,
          pathRewrite: { '^/': '' },
          changeOrigin: true,
        },
      },
    },
    plugins: [
      {
        plugin: CracoLessPlugin,
        options: {
          lessLoaderOptions: {
            lessOptions: {
              modifyVars: {
                '@primary-color': '#54b948',
                '@heading-color': '#0a0a0a',
              },
              javascriptEnabled: true,
            },
          },
        },
      },
    ],
  };
};
