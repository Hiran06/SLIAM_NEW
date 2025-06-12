/* eslint-disable react/jsx-props-no-spreading */
import React, { useState, useEffect } from 'react';

import { InboxOutlined } from '@ant-design/icons';
import type { UploadProps } from 'antd';
import {
  Row,
  Col,
  Button,
  Drawer,
  Form,
  Input,
  notification,
  Select,
} from 'antd';
import { useForm, Controller } from 'react-hook-form';
import { useMutation, useQuery, useQueryClient } from 'react-query';

import CustomerService from '../../../APIServices/CustomerService';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { CustomerType } from '../../../models/CustomerType';
import NCRClientTable from '../NCRCustomerTable/NCRCustomerTable';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const NCRCustomers = () => {
  const [addNewCustomerOpen, setAddNewCustomerOpen] = useState(false);
  const [api, contextHolder] = notification.useNotification();
  const queryClient = useQueryClient();
  const {
    handleSubmit,
    control,
    reset,
    formState: { errors, isSubmitSuccessful, isValid },
  } = useForm({
    defaultValues: {
      customerNbr: '',
      customerName: '',
      contactPerson: '',
      primaryEmail: '',
      primaryPhone: '',
      hqAddressline1: '',
      hqAddressline2: '',
      hqState: '',
      hqCity: '',
      hqProvince: '',
      hqPostalcode: '',
      hqCounty: '',
      hqCountry: '',
    },
  });

  const emptyFieldsOnCancel = () => {
    reset();
    setAddNewCustomerOpen(!addNewCustomerOpen);
  };

  const openNotificationWithIcon = (
    type: NotificationType,
    title: string,
    description: string
  ) => {
    api[type]({
      message: title,
      description,
    });
  };

  const onCreateCustomer = async (formData: CustomerType) => {
    const { data: response } = await CustomerService.createCustomer(formData);
    return response;
  };

  const mutation = useMutation(onCreateCustomer, {
    onSuccess: () => {
      openNotificationWithIcon(
        'success',
        'Success',
        'Customer created successfully'
      );
      queryClient.invalidateQueries('customers');
      setAddNewCustomerOpen(false);
    },
    onError: (error: any) => {
      openNotificationWithIcon(
        'error',
        `${error?.response.data.message}`,
        'Customer creation failed'
      );
    },
  });

  return (
    <Row gutter={16}>
      {contextHolder}
      <Col span={24}>
        <NCRClientTable
          searchFields={[
            { id: 'customerName', value: 'Customer Name' },
            { id: 'customerNbr', value: 'Customer Number' },
          ]}
        />
      </Col>
    </Row>
  );
};

export default NCRCustomers;
