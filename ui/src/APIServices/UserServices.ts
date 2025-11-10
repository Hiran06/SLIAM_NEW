/* eslint-disable no-useless-catch */
import { axiosPrivate } from '../api/axios';
import { UserType } from '../models/UserType';

const UserServices = {
  getUser: async (accessToken: string): Promise<UserType> => {
    try {
      if (!accessToken) {
        throw new Error('Access token empty');
      }
      axiosPrivate.defaults.baseURL =
        localStorage.getItem('authType') === 'internal'
          ? `${import.meta.env.VITE_APP_INTERNAL_API_URL}`
          : `${import.meta.env.VITE_APP_EXTERNAL_API_URL}`;
      const response = await axiosPrivate.get<UserType>(`/userinfo`, {
        headers: {
          Authorization: `Bearer ${accessToken}`,
        },
      });
      return response.data;
    } catch (error) {
      throw error;
    }
  },
};

export default UserServices;
