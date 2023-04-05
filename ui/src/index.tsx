import React from 'react';

import { ConfigProvider } from 'antd';
import ReactDOM from 'react-dom';

import App from './App';
import { AuthProvider } from './auth/AuthProvider';
import reportWebVitals from './reportWebVitals';
import './index.scss';

ReactDOM.render(
  <React.StrictMode>
    <ConfigProvider
      theme={{
        token: {
          colorPrimary: '#2c9912',
          colorLink: '#2c9912',
          colorPrimaryTextHover: '#00b96b',
        },
      }}
    >
      <AuthProvider>
        <App />
      </AuthProvider>
    </ConfigProvider>
  </React.StrictMode>,
  document.getElementById('root')
);

// If you want to start measuring performance in your app, pass a function
// to log results (for example: reportWebVitals(console.log))
// or send to an analytics endpoint. Learn more: https://bit.ly/CRA-vitals
reportWebVitals();
