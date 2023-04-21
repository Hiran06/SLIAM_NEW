/* eslint-disable no-useless-catch */
import { axiosPrivate } from '../api/axios';
import { CustomerType } from '../models/CustomerType';

/**
 * @remarks
 * Used for getting list of customer.
 *
 * @returns
 * AxiosResponse which resolves either in an error or response data
 */
const getCustomers = async (params?: string, pageNum = 0, pageSize = 10) => {
  if (!params) params = '';
  try {
    const response = await axiosPrivate.get(`customers${params}`, {});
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
    const response = await axiosPrivate.post(`customers`, customer);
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
    const response = await axiosPrivate.get(`customers/${customerID}`, {});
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
    const response = await axiosPrivate.delete(`customers/${customerID}`, {});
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
    const response = await axiosPrivate.put(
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
};
