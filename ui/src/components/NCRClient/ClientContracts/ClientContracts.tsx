import React, { useEffect, useState } from 'react';

import {
  Button,
  Card,
  Col,
  DatePicker,
  Drawer,
  Form,
  Input,
  Radio,
  Row,
  Select,
  Space,
  Table,
  TablePaginationConfig,
  Tag,
  notification,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import ClientContractsTable from './ClientContractsTable';
import ContractsService from '../../../APIServices/ContractsService';
import { ContractType } from '../../../models/ContractType';
import NCRContractsTable from '../../NCR/NCRContractsTable/NCRContractsTable';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const ClientContracts: React.FC = () => {
  const [addNewContractOpen, setAddNewContractOpen] = useState(false);
  const [newContract, setNewContract] = useState<ContractType>();
  const [successfulContractCreation, setSuccessfulContractCreation] =
    useState(false);
  const [errorContractCreation, setErrorContractCreation] = useState(false);
  const [loading, setLoading] = useState(false);
  const [data, setData] = useState<ContractType[]>();
  const [form] = Form.useForm();
  const customerID: string = window.location.pathname.split('/').slice(-2)[0];
  const [api, contextHolder] = notification.useNotification();
  const [createLoading, setCreateLoading] = useState(false);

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

  const fetchContractTableData = async () => {
    setLoading(true);
    try {
      const response = await ContractsService.getContracts(
        `?customerId=${customerID}`
      );
      setData(response.data);
      setLoading(false);
    } catch (error: any) {
      console.log(error);
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchContractTableData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const onCreateContract = async () => {
    setCreateLoading(true);
    try {
      const response = await ContractsService.createNewContract(newContract!);
      setSuccessfulContractCreation(true);
      setAddNewContractOpen(false);
      openNotificationWithIcon(
        'success',
        'Success',
        'Contract created successfully'
      );
      setCreateLoading(false);
      fetchContractTableData();
      form.resetFields();
    } catch (error: any) {
      setErrorContractCreation(true);
      openNotificationWithIcon(
        'error',
        'Failed',
        `${error?.response.data.message} : Contract created failed`
      );
      setCreateLoading(false);
    }
  };

  return (
    <Row gutter={16}>
      <Col span={24}>
        <NCRContractsTable
          tableData={data!}
          isCustomer
          searchFields={[
            { id: 'status', value: 'Status' },
            { id: 'contractNbr', value: 'Contract Number' },
          ]}
        />
      </Col>
      <Drawer
        title="Create New Contract"
        placement="right"
        closable
        onClose={() => setAddNewContractOpen(!addNewContractOpen)}
        size="large"
        open={addNewContractOpen}
      >
        {contextHolder}

        <Form initialValues={{ remember: true }}>
          <Form.Item label="Contract Number">
            <Input
              placeholder="Enter Contract Number"
              value={newContract?.contractNbr}
              onChange={(e) => {
                setNewContract({
                  ...newContract!,
                  contractNbr: e.target.value,
                });
              }}
            />
          </Form.Item>
          <Form.Item label="Category">
            <Input
              placeholder="Enter Category"
              value={newContract?.category}
              onChange={(e) => {
                setNewContract({ ...newContract!, category: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Customer">
            <Input
              placeholder="Enter Customer Number"
              value={newContract?.customer?.id}
              onChange={(e) => {
                setNewContract({
                  ...newContract!,
                  customer: {
                    ...newContract?.customer,
                    id: customerID,
                  },
                });
              }}
            />
          </Form.Item>
          <Form.Item label="NCR ID">
            <Input
              placeholder="Enter NCR ID"
              value={newContract?.ncrId}
              onChange={(e) => {
                setNewContract({ ...newContract!, ncrId: e.target.value });
              }}
            />
          </Form.Item>

          <Form.Item label="Status">
            <Input
              placeholder="Enter status"
              value={newContract?.status}
              onChange={(e) => {
                setNewContract({ ...newContract!, status: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Start Date">
            <DatePicker
              onChange={(date, dateString) =>
                setNewContract({ ...newContract!, startDate: dateString })
              }
            />
          </Form.Item>
          <Form.Item label="End Date">
            <DatePicker
              onChange={(date, dateString) =>
                setNewContract({ ...newContract!, endDate: dateString })
              }
            />
          </Form.Item>
          <br />
          <Button
            onClick={() => onCreateContract()}
            loading={createLoading}
            type="primary"
            disabled={
              newContract?.contractNbr === ' ' &&
              newContract?.category === '' &&
              newContract?.customer?.id === '' &&
              newContract?.ncrId === '' &&
              newContract?.status === '' &&
              newContract?.startDate === '' &&
              newContract?.endDate === ''
            }
          >
            Initialize Contract
          </Button>
        </Form>
      </Drawer>
    </Row>
  );
};

export default ClientContracts;
