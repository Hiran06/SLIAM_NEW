import React, { createContext, useContext, useEffect, useState } from 'react';

import { useQuery } from '@tanstack/react-query';

import useAxiosPrivate from '../hooks/useAxiosPrivate';
import { CustomerType } from '../models/CustomerType';

export type ClientContextType = {
  singleClient?: CustomerType | undefined;
  setSingleClient: (value: CustomerType | undefined) => void;
  redirectHome: () => void;
  refetch: () => void;
  setId: React.Dispatch<React.SetStateAction<string | null>>;
  id: string | null;
};

export const ClientContext = createContext<ClientContextType | undefined>(
  undefined
);

export const ClientProvider = ({ children }: any) => {
  const [id, setId] = useState<string | null>(null);

  const [singleClient, setSingleClient] = useState<CustomerType>();
  const token = sessionStorage.getItem('accessToken');

  const axiosPrivate = useAxiosPrivate();

  const { data: singleClientResponse, refetch } = useQuery({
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

  return (
    <ClientContext.Provider
      // eslint-disable-next-line react/jsx-no-constructed-context-values
      value={{
        singleClient,
        setSingleClient,
        redirectHome,
        refetch,
        setId,
        id,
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
