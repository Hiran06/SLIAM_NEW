/* eslint-disable no-useless-catch */
import { axiosPrivate } from '../api/axios';
import { UserType } from '../models/UserType';

const UserServices = {
  getUser: async (accessToken: string): Promise<UserType> => {
    try {
      const response = await axiosPrivate.get<UserType>(`/userinfo`, {
        headers: {
          Authorization: `Bearer ${accessToken}`,
        },
      });
      return response.data;
    } catch (error) {
      throw error; // Re-throw the error for handling in the calling function
    }
  },
};

export default UserServices;
