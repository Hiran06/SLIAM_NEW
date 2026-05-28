import React, { createContext, useEffect, useState } from 'react';

import { ErrorHandler } from '../models/ErrorHandler';
import { useNotificationWithIcon } from '../hooks/useNotificationWithIcon';

export type ErrorContextType = {
  error: ErrorHandler;
  setError: (value: ErrorHandler | undefined) => void;
};
export const ErrorHandlerContext = createContext<ErrorContextType | any>(
  undefined
);
type ErrorProps = {
  children: React.ReactNode;
};

export const ErrorHandlerProvider: React.FC<ErrorProps> = ({ children }) => {
  const [error, setError] = useState<ErrorHandler>();
  const { openNotificationWithIcon } = useNotificationWithIcon();
  const { message } = error?.response?.data?.error || {};

  useEffect(() => {
    if (error?.response?.data.error?.message !== undefined) {
      openNotificationWithIcon(
        'error',
        'Failed',
        `${`${message} ${
          error?.response?.status === 401
            ? 'Please try again later or contact support.'
            : ''
        }`}`
      );
    } else {
      openNotificationWithIcon(
        'error',
        'Failed',
        'Something went wrong, please try again later or contact support.'
      );
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [error]);

  return (
    // eslint-disable-next-line react/jsx-no-constructed-context-values
    <ErrorHandlerContext.Provider value={{ setError }}>
      {children}
    </ErrorHandlerContext.Provider>
  );
};
