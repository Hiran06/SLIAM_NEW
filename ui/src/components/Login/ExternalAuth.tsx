import React from 'react';

import { Button } from 'antd';

import useAzureB2C from '../../hooks/useAzureB2C';

const ExternalAuth = () => {
  const {
    isFetchingUserInfo,
    tokenExchange,
    isProcessingToken,
    contextHolder,
    handleLogin,
  } = useAzureB2C();
  return (
    <>
      {contextHolder}
      <Button
        type="primary"
        htmlType="submit"
        size="large"
        className="w-full"
        loading={
          isFetchingUserInfo || tokenExchange.isPending || isProcessingToken
        }
        onClick={() => handleLogin()}
      >
        Sign In External User
      </Button>
    </>
  );
};

export default ExternalAuth;
