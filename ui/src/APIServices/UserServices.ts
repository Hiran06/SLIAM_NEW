/* eslint-disable no-useless-catch */
import axios from '../api/axios';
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
    const response = await axios.get(`users`, {});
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

const createNewUser = async (user: UserType) => {
  try {
    const response = await axios.post(`users`, user);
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
    const response = await axios.post(`users/profile`, user);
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
    const response = await axios.post(`users`, userID);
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
    const response = await axios.delete(`users/${userID}`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

export { getUsers, createNewUser, getUserProfile, getUserByID };
