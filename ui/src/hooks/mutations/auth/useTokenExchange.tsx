import React from 'react';

import { useMutation } from '@tanstack/react-query';

import { tokenExchange } from '../../../APIServices/AuthServices';
import { TokenExchangeRequestType } from '../../../utils/types';

export const useTokenExchange = () => {
  return useMutation({
    mutationKey: ['auth-token-exchange'],
    mutationFn: (data: TokenExchangeRequestType) => tokenExchange(data),
  });
};
