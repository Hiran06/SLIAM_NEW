import React from 'react';

import { Button, Result } from 'antd';
import { FallbackProps } from 'react-error-boundary';

const ErrorFallback: React.FC<FallbackProps> = ({
  error,
  resetErrorBoundary,
}) => {
  return (
    <div
      style={{
        display: 'flex',
        justifyContent: 'center',
        alignItems: 'center',
        minHeight: '100vh',
      }}
    >
      <Result
        status="error"
        title="Something went wrong"
        subTitle={
          error instanceof Error
            ? error.message
            : 'An unexpected error occurred.'
        }
        extra={[
          <Button type="primary" key="retry" onClick={resetErrorBoundary}>
            Try Again
          </Button>,
          <Button
            key="home"
            onClick={() => {
              window.location.href = '/';
            }}
          >
            Go Home
          </Button>,
        ]}
      />
    </div>
  );
};

export default ErrorFallback;
