import React from 'react';

import { createRoot } from 'react-dom/client';

import App from './App';
import { AuthProvider } from './auth/AuthProvider';
import './index.scss';

// Create a root
const container = document.getElementById('root');
if (!container) throw new Error('Failed to find the root element');
const root = createRoot(container);

// Render app
root.render(
  <React.StrictMode>
    {/* eslint-disable-next-line @typescript-eslint/ban-ts-comment */}
    {/* @ts-ignore next-line */}
    <AuthProvider>
      <App />
    </AuthProvider>
  </React.StrictMode>
);
