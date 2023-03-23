/* eslint-disable no-useless-catch */
import { axiosDefault } from '../api/axios';
import { CustomerType } from '../models/CustomerType';

/**
 * @remarks
 * Used for getting list of customer.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const getCustomers = async () => {
  try {
    const response = await axiosDefault.get(`customers`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for searching for a customer.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const getCustomerBySearchTerm = async (searchTerm?: string) => {
  try {
    const response = await axiosDefault.get(
      `customers?customerName=${searchTerm}`,
      {}
    );
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for creating a new Customer.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const createNewCustomer = async (customer: CustomerType) => {
  try {
    const response = await axiosDefault.post(`customers`, customer);
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for getting singular Asset.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const getCustomerByID = async (customerID: string) => {
  try {
    const response = await axiosDefault.get(`customers/${customerID}`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for deleting a selected Assets.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const deleteCustomer = async (customerID: string) => {
  try {
    const response = await axiosDefault.delete(`customers/${customerID}`, {});
    return response;
  } catch (error) {
    throw error;
  }
};

/**
 * @remarks
 * Used for updating a selected customer.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const updateCustomer = async (customerID: string, customer: CustomerType) => {
  try {
    const response = await axiosDefault.put(
      `customers/${customerID}`,
      customer
    );
    return response;
  } catch (error) {
    throw error;
  }
};

export default {
  getCustomers,
  createNewCustomer,
  getCustomerByID,
  deleteCustomer,
  updateCustomer,
  getCustomerBySearchTerm,
};
