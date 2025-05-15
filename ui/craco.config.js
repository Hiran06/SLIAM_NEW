/* eslint-disable @typescript-eslint/no-var-requires */
const CracoLessPlugin = require('craco-less');

module.exports = ({ env }) => {
  return {
    devServer: {
      proxy: {
        '/api': {
          target: process.env.REACT_APP_API_URL,
          pathRewrite: { '^/api': '' },
          changeOrigin: true,
        },
      },
    },
    jest: {
      configure: {
        transformIgnorePatterns: [
          // Add this line to allow transforming react-leaflet
          '/node_modules/(?!react-leaflet)',
        ],
        globals: {
          'ts-jest': {
            useESM: true, // Enable ECMAScript Modules support
          },
        },
        transform: {
          '^.+\\.(js|jsx|ts|tsx)$': 'babel-jest',
        },
        preset: 'ts-jest',
        testEnvironment: 'jest-environment-jsdom',
      },
    },
    webpack: {
      configure: (webpackConfig) => {
        webpackConfig.module.rules.push({
          test: /\.csv$/,
          use: [
            {
              loader: 'csv-loader',
              options: {
                dynamicTyping: true,
                header: true,
                skipEmptyLines: true,
              },
            },
          ],
        });
        return webpackConfig;
      },
    },
    plugins: [
      {
        plugin: CracoLessPlugin,
        options: {
          lessLoaderOptions: {
            lessOptions: {
              modifyVars: {
                '@primary-color': '#004E42',
                '@heading-color': '#0a0a0a',
                '@menu-highlight-color': '#004E42',
              },
              javascriptEnabled: true,
            },
          },
        },
      },
    ],
  };
};
