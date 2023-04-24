import React, { createContext, useContext, useEffect, useState } from 'react';

import { useKeycloak } from '@react-keycloak/web';
import { useNavigate } from 'react-router-dom';

import useAxiosPrivate from '../hooks/useAxiosPrivate';
import { CustomerType } from '../models/CustomerType';

export type ClientContextType = {
  singleClient?: CustomerType | undefined;
  setSingleClient: (value: CustomerType | undefined) => void;
  redirect: () => void;
};

export const ClientContext = createContext<ClientContextType | undefined>(
  undefined
);

export const ClientProvider = ({ children }: any) => {
  const navigate = useNavigate();
  const id = sessionStorage.getItem('customer');
  const token = sessionStorage.getItem('token');
  const [singleClient, setSingleClient] = useState<CustomerType>();
  const axiosPrivate = useAxiosPrivate();

  const getClientById = async (value: string) => {
    try {
      try {
        axiosPrivate({
          method: 'GET',
          url: `/customers/${value!}`,
        }).then((response) => {
          setSingleClient(response.data);
        });
      } catch (error: any) {
        console.log(error);
      }
    } catch (error) {
      console.log(error, 'error');
    }
  };

  const redirect = () => {
    navigate('/');
  };

  useEffect(() => {
    if ((id !== '' && token) || (id !== undefined && token)) {
      getClientById(id!);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id]);

  return (
    // eslint-disable-next-line react/jsx-no-constructed-context-values
    <ClientContext.Provider value={{ singleClient, setSingleClient, redirect }}>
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
