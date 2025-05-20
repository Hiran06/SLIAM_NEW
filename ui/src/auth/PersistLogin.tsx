import React, { useEffect, useState } from 'react';

import { useIsAuthenticated } from '@azure/msal-react';
import { Spin } from 'antd';

import useRefreshToken from '../hooks/useRefreshToken';

const PersistLogin = ({ children }: any) => {
  const [isLoading, setIsLoading] = useState(true);
  const isAuthenticated = useIsAuthenticated();
  const refresh = useRefreshToken();

  useEffect(() => {
    let isMounted = true;

    const verifyRefreshToken = async () => {
      try {
        await refresh();
      } finally {
        isMounted && setIsLoading(false);
      }
    };

    if (!isAuthenticated) {
      verifyRefreshToken();
    } else {
      setIsLoading(false);
    }

    return () => {
      isMounted = false;
    };
  }, [isAuthenticated, refresh]);

  return (
    <>
      {isLoading ? (
        <div className="bg-[#eaebee] flex h-full w-full items-center justify-center">
          <Spin size="small" className="mr-4" />
          <span>Loading...</span>
        </div>
      ) : (
        <>{children}</>
      )}
    </>
  );
};

export default PersistLogin;
