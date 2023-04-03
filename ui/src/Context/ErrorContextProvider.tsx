import React, { createContext, useEffect, useState } from 'react';

import { notification } from 'antd';

import { ErrorHandler } from '../models/ErrorHandler';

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
type NotificationType = 'success' | 'info' | 'warning' | 'error';

export const ErrorHandlerProvider: React.FC<ErrorProps> = ({ children }) => {
  const [error, setError] = useState<ErrorHandler>();
  const [api, contextHolder] = notification.useNotification();

  const { message } = error?.response?.data?.error || {};

  const openNotificationWithIcon = (
    type: NotificationType,
    title: string,
    description: string
  ) => {
    api[type]({
      message: title,
      description,
    });
  };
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
      console.log(error, 'error');
    } else {
      openNotificationWithIcon(
        'error',
        'Failed',
        'Something went wrong, please try again later or contact support.'
      );

      console.log(error, 'error');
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
