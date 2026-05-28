import React, { createContext, useContext, useEffect, useState } from 'react';

import { useQuery } from '@tanstack/react-query';

import useAxiosPrivate from '../hooks/useAxiosPrivate';
import { CustomerType } from '../models/CustomerType';

export type ClientContextType = {
  singleClient?: CustomerType | undefined;
  setSingleClient: (value: CustomerType | undefined) => void;
  redirectHome: () => void;
  refetch: () => void;
  setId: React.Dispatch<React.SetStateAction<string>>;
  id: string;
  isFetching: boolean;
};

export const ClientContext = createContext<ClientContextType | undefined>(
  undefined
);

export const ClientProvider = ({ children }: any) => {
  const [id, setId] = useState('');

  const [singleClient, setSingleClient] = useState<CustomerType>();
  const token = localStorage.getItem('accessToken');

  const axiosPrivate = useAxiosPrivate();

  const {
    data: singleClientResponse,
    refetch,
    isFetching,
  } = useQuery({
    queryKey: ['getClientById', id],
    queryFn: () => axiosPrivate.get(`/customers/${id}`),
    enabled: !!id && !!token,
  });

  useEffect(() => {
    if (singleClientResponse) {
      setSingleClient(singleClientResponse.data);
    }
  }, [singleClientResponse]);

  const redirectHome = () => {
    window.location.assign('/');
  };

  const safeFetch = () => {
    if (id) refetch();
  };

  return (
    <ClientContext.Provider
      // eslint-disable-next-line react/jsx-no-constructed-context-values
      value={{
        singleClient,
        setSingleClient,
        redirectHome,
        refetch: safeFetch,
        setId,
        id,
        isFetching,
      }}
    >
      {children}
    </ClientContext.Provider>
  );
};

export const useClient = () => {
  const context = useContext(ClientContext);

  if (context === undefined) {
    throw new Error('useClient must be used within a Client Provider');
  }
  return context;
};
