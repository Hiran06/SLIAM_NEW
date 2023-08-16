/* eslint-disable jest/no-conditional-expect */
/* eslint-disable import/no-extraneous-dependencies */
import React from 'react';

import { render, screen, fireEvent } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';

import Login from './Login';
import { ClientProvider } from '../../Context/ClientContextProvider';

test('finds an element by its test ID', () => {
  render(
    <MemoryRouter>
      <ClientProvider>
        <Login />
      </ClientProvider>
    </MemoryRouter>
  );

  const headingElement = screen.getByTestId('login-page');
  if (headingElement) {
    // Stop the test since the element is found
    expect(headingElement).toBeInTheDocument();
    // Exit the test
  }
});
