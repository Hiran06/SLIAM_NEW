import React, {
  createContext,
  useContext,
  useLayoutEffect,
  useState,
} from 'react';

import { useNavigate } from 'react-router-dom';

import CustomerService from '../APIServices/CustomerService';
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
  const [singleClient, setSingleClient] = useState<CustomerType>();

  const getClientById = async (value: string) => {
    try {
      const response = await CustomerService.getCustomerByID(value);
      setSingleClient(response.data);
    } catch (error) {
      console.log(error, 'error');
    }
  };

  const redirect = () => {
    navigate('ncr/customers');
  };

  useLayoutEffect(() => {
    if (id !== null && id !== undefined) {
      getClientById(id);
    } else {
      console.log('no id');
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
