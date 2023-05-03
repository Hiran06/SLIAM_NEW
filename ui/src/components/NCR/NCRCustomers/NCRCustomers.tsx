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
// eslint-disable-next-line import/no-extraneous-dependencies
import { useForm, Controller } from 'react-hook-form';

import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { CustomerType } from '../../../models/CustomerType';
import NCRClientTable from '../NCRCustomerTable/NCRCustomerTable';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const NCRCustomers = () => {
  const [addNewCustomerOpen, setAddNewCustomerOpen] = useState(false);
  const [successfulCustomerCreation, setSuccessfulCustomerCreation] =
    useState(false);
  const [errorCustomerCreation, setErrorCustomerCreation] = useState(false);
  const [loading, setLoading] = useState(false);
  const [createLoading, setCreateLoading] = useState(false);
  const [newCustomer, setNewCustomer] = useState<CustomerType>();
  const [data, setData] = useState<CustomerType[]>();
  const [api, contextHolder] = notification.useNotification();
  const [customers, setCustomers] = useState<any>();
  const axiosPrivate = useAxiosPrivate();
  const {
    handleSubmit,
    control,
    reset,
    formState: { errors, isSubmitSuccessful },
  } = useForm();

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

  const setUserDetails = () => {
    setNewCustomer({ ...newCustomer!, createdBy: '0' });
    setNewCustomer({ ...newCustomer!, updatedBy: '0' });
  };

  useEffect(() => {
    setUserDetails();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (isSubmitSuccessful) {
      reset({ data: '' });
    }
  }, [reset, isSubmitSuccessful]);

  const onCreateCustomer = async (formData: any) => {
    setCreateLoading(true);
    axiosPrivate({
      method: 'POST',
      url: '/customers',
      data: JSON.stringify(formData),
    })
      .then((response) => {
        setCreateLoading(false);
        openNotificationWithIcon(
          'success',
          'Success',
          'Customer created successfully'
        );
      })
      .catch((error) => {
        console.log(error?.response.data);
        openNotificationWithIcon(
          'error',
          `${error?.response.data.message}`,
          'Customer creation failed'
        );
        setCreateLoading(false);
      });
  };

  return (
    <Row gutter={16}>
      <Col span={24}>
        <div className="cta-toolbar">
          <Button
            type="primary"
            onClick={() => setAddNewCustomerOpen(!addNewCustomerOpen)}
          >
            Create New Customer
          </Button>
        </div>
      </Col>

      <Col span={24}>
        <NCRClientTable
          tableData={data!}
          searchFields={[
            { id: 'customerName', value: 'Customer Name' },
            { id: 'customerNbr', value: 'Customer Number' },
          ]}
        />
      </Col>
      <Drawer
        title="Create New Customer"
        placement="right"
        closable
        onClose={() => setAddNewCustomerOpen(!addNewCustomerOpen)}
        size="large"
        open={addNewCustomerOpen}
        footer={
          <>
            <Button
              onClick={() => setAddNewCustomerOpen(!addNewCustomerOpen)}
              type="default"
            >
              Cancel
            </Button>
            <Button
              type="primary"
              htmlType="submit"
              form="createCustomer"
              loading={createLoading}
              style={{ marginLeft: '10px' }}
            >
              Create Customer
            </Button>
          </>
        }
      >
        {contextHolder}

        <form id="createCustomer" onSubmit={handleSubmit(onCreateCustomer)}>
          <Form.Item label="Customer Number">
            <Controller
              name="customerNbr"
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Customer Number"
                  aria-required="true"
                />
              )}
            />
            {errors.customerNbr?.type === 'required' && (
              <p role="alert">Customer Number is required</p>
            )}
          </Form.Item>

          <Form.Item label="Customer Name">
            <Controller
              name="customerName"
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Customer Name"
                  aria-required="true"
                />
              )}
            />
            {errors.customerName?.type === 'required' && (
              <p role="alert">Customer Name is required</p>
            )}
          </Form.Item>

          <Form.Item label="Contact Person">
            <Controller
              name="contactPerson"
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Contact Person"
                  aria-required="true"
                />
              )}
            />
            {errors.contactPerson?.type === 'required' && (
              <p role="alert">Contact Person is required</p>
            )}
          </Form.Item>

          <Form.Item label="Primary Email">
            <Controller
              name="primaryEmail"
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Primary Email"
                  aria-required="true"
                />
              )}
            />
            {errors.primaryEmail?.type === 'required' && (
              <p role="alert">Primary Email is required</p>
            )}
          </Form.Item>

          <Form.Item label="Primary Phone">
            <Controller
              name="primaryPhone"
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Primary Phone"
                  aria-required="true"
                />
              )}
            />
            {errors.primaryPhone?.type === 'required' && (
              <p role="alert">Primary Phone is required</p>
            )}
          </Form.Item>

          <Form.Item label="Address Line 1">
            <Controller
              name="hqAddressline1"
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Address Line 1"
                  aria-required="true"
                />
              )}
            />
            {errors.hqAddressline1?.type === 'required' && (
              <p role="alert">Address Line 1 is required</p>
            )}
          </Form.Item>

          <Form.Item label="Address Line 2">
            <Controller
              name="hqAddressline2"
              control={control}
              rules={{ required: false }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Address Line 2"
                  aria-required="true"
                />
              )}
            />
            {errors.hqAddressline2?.type === 'required' && (
              <p role="alert">Address Line 2 is required</p>
            )}
          </Form.Item>

          <Form.Item label="City">
            <Controller
              name="hqCity"
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter City"
                  aria-required="true"
                />
              )}
            />
            {errors.hqCity?.type === 'required' && (
              <p role="alert">City is required</p>
            )}
          </Form.Item>

          <Form.Item label="State">
            <Controller
              name="hqState"
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter State"
                  aria-required="true"
                />
              )}
            />

            {errors.hqState?.type === 'required' && (
              <p role="alert">State is required</p>
            )}
          </Form.Item>

          <Form.Item label="Zip Code">
            <Controller
              name="hqPostalcode"
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Zip Code"
                  aria-required="true"
                />
              )}
            />
            {errors.hqPostalcode?.type === 'required' && (
              <p role="alert">Zip Code is required</p>
            )}
          </Form.Item>

          <Form.Item label="Country">
            <Controller
              name="hqCountry"
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Country"
                  aria-required="true"
                />
              )}
            />
            {errors.hqCountry?.type === 'required' && (
              <p role="alert">Country is required</p>
            )}
          </Form.Item>

          <Form.Item label="Province">
            <Controller
              name="hqProvince"
              control={control}
              rules={{ required: false }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Province"
                  aria-required="true"
                />
              )}
            />
            {errors.hqProvince?.type === 'required' && (
              <p role="alert">Province is required</p>
            )}
          </Form.Item>

          <Form.Item label="County">
            <Controller
              name="hqCounty"
              control={control}
              rules={{ required: false }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter County"
                  aria-required="true"
                />
              )}
            />
            {errors.hqCounty?.type === 'required' && (
              <p role="alert">County is required</p>
            )}
          </Form.Item>
        </form>
      </Drawer>
    </Row>
  );
};

export default NCRCustomers;
