import React from 'react';

import { render } from '@testing-library/react';
import { BrowserRouter } from 'react-router-dom';

import App from './App';

test('renders <App/>', () => {
  render(
    <BrowserRouter basename="/">
      <App />
    </BrowserRouter>
  );
  const appContainer = document.querySelector('.app');
  expect(appContainer).toBeInTheDocument();
});
