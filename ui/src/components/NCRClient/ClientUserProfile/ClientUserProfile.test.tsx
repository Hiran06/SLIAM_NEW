import React from 'react';

import { render, fireEvent } from '@testing-library/react';

import ClientUserProfile from './ClientUserProfile';

describe('Client User Profile', () => {
  it('should render User Info and Update Info sections', () => {
    const { getByText } = render(<ClientUserProfile />);
    const userInfoTitle = getByText('User Info');
    const updateInfoTitle = getByText('Update Info');
    expect(userInfoTitle).toBeInTheDocument();
    expect(updateInfoTitle).toBeInTheDocument();
  });

  it('should toggle the edit mode when clicking the Update Info button', () => {
    const { getByText, getByLabelText } = render(<ClientUserProfile />);
    const updateInfoButton = getByText('Update Info');
    const nameInput = getByLabelText('Name') as HTMLInputElement;
    fireEvent.click(updateInfoButton);
    expect(nameInput.disabled).toBe(false);
    fireEvent.click(updateInfoButton);
    expect(nameInput.disabled).toBe(true);
  });
});
