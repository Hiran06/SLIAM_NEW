/* eslint-disable react/jsx-props-no-spreading */
import React, { useState, useEffect } from 'react';

import { InboxOutlined } from '@ant-design/icons';
import type { UploadProps } from 'antd';
import {
  Row,
  Col,
  Button,
  Drawer,
  Select,
  Form,
  Input,
  Radio,
  Alert,
  Divider,
  Upload,
  message,
  notification,
  Space,
} from 'antd';

import CustomerService from '../../../APIServices/CustomerService';
import states from '../../../assets/dataStates';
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

  // const fetchCustomerTableData = async () => {
  //   try {
  //     const response = await CustomerService.getCustomers();
  //     setData(response.data);
  //   } catch (error: any) {
  //     console.log(error);
  //   }
  // };

  const setUserDetails = () => {
    setNewCustomer({ ...newCustomer!, createdBy: '0' });
    setNewCustomer({ ...newCustomer!, updatedBy: '0' });
  };

  useEffect(() => {
    setUserDetails();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // useEffect(() => {
  //   fetchCustomerTableData();
  // }, [successfulCustomerCreation]);

  const onCreateCustomer = async () => {
    setCreateLoading(true);
    try {
      const response = await CustomerService.createNewCustomer(newCustomer!);
      setSuccessfulCustomerCreation(true);
      openNotificationWithIcon(
        'success',
        'Success',
        'Customer created successfully'
      );
      setCreateLoading(false);
      setAddNewCustomerOpen(false);
      // fetchCustomerTableData();
      return response;
    } catch (error: any) {
      console.log(error?.response.data);
      setErrorCustomerCreation(true);
      openNotificationWithIcon(
        'error',
        `${error?.response.data.message}`,
        'Customer creation failed'
      );
      setCreateLoading(false);
      return error;
    }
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
              onClick={() => onCreateCustomer()}
              loading={createLoading}
              type="primary"
              style={{ marginLeft: '10px' }}
            >
              Create Customer
            </Button>
          </>
        }
      >
        {contextHolder}

        <Form>
          <Form.Item label="Customer Number">
            <Input
              placeholder="Enter Customer Number"
              value={newCustomer?.customerNbr}
              onChange={(e) => {
                setNewCustomer({
                  ...newCustomer!,
                  customerNbr: e.target.value,
                });
              }}
            />
          </Form.Item>
          <Form.Item label="Customer Name">
            <Input
              placeholder="Enter Customer Name"
              value={newCustomer?.customerName}
              onChange={(e) => {
                setNewCustomer({
                  ...newCustomer!,
                  customerName: e.target.value,
                });
              }}
            />
          </Form.Item>

          <Form.Item label="Contact Person">
            <Input
              placeholder="Enter Contact Person"
              value={newCustomer?.contactPerson}
              onChange={(e) => {
                setNewCustomer({
                  ...newCustomer!,
                  contactPerson: e.target.value,
                });
              }}
            />
          </Form.Item>
          <Form.Item label="Primary Email">
            <Input
              placeholder="Enter Primary Email"
              value={newCustomer?.primaryEmail}
              onChange={(e) => {
                setNewCustomer({
                  ...newCustomer!,
                  primaryEmail: e.target.value,
                });
              }}
            />
          </Form.Item>
          <Form.Item label="Primary Phone">
            <Input
              placeholder="Enter Primary Phone"
              value={newCustomer?.primaryPhone}
              onChange={(e) => {
                setNewCustomer({
                  ...newCustomer!,
                  primaryPhone: e.target.value,
                });
              }}
            />
          </Form.Item>

          <Form.Item label="Headquarters Address">
            <Input
              placeholder="Address 1"
              value={newCustomer?.hqAddressline1}
              onChange={(e) =>
                setNewCustomer({
                  ...newCustomer!,
                  hqAddressline1: e.target.value,
                })
              }
            />
            <Input
              placeholder="Address 2"
              value={newCustomer?.hqAddressline2}
              onChange={(e) =>
                setNewCustomer({
                  ...newCustomer!,
                  hqAddressline2: e.target.value,
                })
              }
            />
            <Input
              placeholder="State"
              value={newCustomer?.hqState}
              onChange={(e) =>
                setNewCustomer({
                  ...newCustomer!,
                  hqState: e.target.value,
                })
              }
            />
            {/* <Select
              placeholder="State"
              value={newCustomer?.hqState}
              onChange={(e) =>
                setNewCustomer({
                  ...newCustomer!,
                  hqState: e,
                })
              }
            >
              {states.map((state: any) => (
                <Select.Option
                  key={state.abbreviation}
                  value={state.abbreviation}
                >
                  {state.name}
                </Select.Option>
              ))}
            </Select> */}
            <Input
              placeholder="City"
              value={newCustomer?.hqCity}
              onChange={(e) =>
                setNewCustomer({
                  ...newCustomer!,
                  hqCity: e.target.value,
                })
              }
            />

            <Input
              placeholder="Zip Code"
              value={newCustomer?.hqPostalcode}
              onChange={(e) =>
                setNewCustomer({
                  ...newCustomer!,
                  hqPostalcode: e.target.value,
                })
              }
            />
            <Input
              placeholder="Country"
              value={newCustomer?.hqCountry}
              onChange={(e) =>
                setNewCustomer({
                  ...newCustomer!,
                  hqCountry: e.target.value,
                })
              }
            />
            {/* <Input
              placeholder="Country"
              value={newCustomer?.createdBy}
              onLoad={(e) =>
                setNewCustomer({
                  ...newCustomer!,
                  createdBy: e.target.value,',
                })
              }
            />
            <Input
              placeholder="Country"
              value={newCustomer?.hqCountry}
              onLoad={(e) =>
                setNewCustomer({
                  ...newCustomer!,
                  hqCountry: 'US',
                })
              }
            /> */}
          </Form.Item>
        </Form>
      </Drawer>
    </Row>
  );
};

export default NCRCustomers;
