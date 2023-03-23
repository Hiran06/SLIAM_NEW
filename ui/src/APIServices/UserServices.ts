/* eslint-disable no-useless-catch */
import { axiosDefault } from '../api/axios';
import { UserType } from '../models/UserType';

/**
 * @remarks
 * Used for getting list of Users.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const getUsers = async () => {
  try {
    const response = await axiosDefault.get(`users`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for creating a new User.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 *  */

const createNewUser = async (user?: UserType) => {
  try {
    const response = await axiosDefault.post(`users`, {
      email: 'john.depro@r3.com',
      firstName: 'John',
      lastName: 'Deprvkovitz',
      userType: 'ncr',
      password: 'password',
      phone: '214-214-252',
    });
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for getting a User Profile.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 *  */

const getUserProfile = async (user: UserType) => {
  try {
    const response = await axiosDefault.post(`users/profile`, user);
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for getting a new User by ID.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 *  */

const getUserByID = async (userID: UserType) => {
  try {
    const response = await axiosDefault.post(`users`, userID);
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for delete a User by ID.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 *  */

const deleteUser = async (userID: UserType) => {
  try {
    const response = await axiosDefault.delete(`users/${userID}`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

export default { getUsers, createNewUser, getUserProfile, getUserByID };
