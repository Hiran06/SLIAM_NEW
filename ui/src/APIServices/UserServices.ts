/* eslint-disable no-useless-catch */
import { axiosPrivate } from '../api/axios';
import { UserType } from '../models/UserType';

const UserServices = {
  getUser: async (accessToken: string): Promise<UserType> => {
    try {
      axiosPrivate.defaults.headers.common.Authorization = `Bearer ${accessToken}`;
      const response = await axiosPrivate.get<UserType>(`/userinfo`);
      return response.data;
    } catch (error) {
      throw error; // Re-throw the error for handling in the calling function
    }
  },
};

export default UserServices;
