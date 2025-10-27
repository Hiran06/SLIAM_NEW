/* eslint-disable no-useless-catch */
import { axiosPrivate } from '../api/axios';
import { UserType } from '../models/UserType';

const UserServices = {
  getUser: async (accessToken: string): Promise<UserType> => {
    try {
      if (!accessToken) {
        throw new Error('Access token empty');
      }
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
