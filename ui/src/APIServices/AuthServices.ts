/* eslint-disable no-useless-catch */
import { axiosDefault } from '../api/axios';
import { TokenExchangeRequestType } from '../utils/types';

export const tokenExchange = async (data: TokenExchangeRequestType) => {
  try {
    const response = await axiosDefault.post(`/token-exchange`, data);
    return response;
  } catch (error) {
    throw error;
  }
};
