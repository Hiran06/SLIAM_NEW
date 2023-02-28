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
import './NCRContracts.scss';

import ContractsService from '../../../APIServices/ContractsService';
import { ContractType } from '../../../models/ContractType';
import NCRContractsTable from '../NCRContractsTable/NCRContractsTable';

type NotificationType = 'success' | 'info' | 'warning' | 'error';
const ClientContracts: React.FC = () => {
  const [addNewContractOpen, setAddNewContractOpen] = useState(false);
  const [newContract, setNewContract] = useState<ContractType>();
  const [successfulContractCreation, setSuccessfulContractCreation] =
    useState(false);
  const [errorContractCreation, setErrorContractCreation] = useState(false);
  const [createLoading, setCreateLoading] = useState(false);
  const [loading, setLoading] = useState(false);
  const [data, setData] = useState<ContractType[]>();
  const [form] = Form.useForm();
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

  const onReset = () => {
    form.resetFields();
  };

  const fetchAssetTableData = async () => {
    setLoading(true);
    try {
      const response = await ContractsService.getContracts();
      setData(response.data);
      setLoading(false);
    } catch (error: any) {
      console.log(error);
      setLoading(false);
    }
  };

  const onCreateContract = async () => {
    setCreateLoading(true);
    try {
      const response = await ContractsService.createNewContract(newContract!);
      setSuccessfulContractCreation(true);
      openNotificationWithIcon(
        'success',
        'Success',
        'Contract created successfully'
      );
      setAddNewContractOpen(false);
      setCreateLoading(false);
      fetchAssetTableData();
      return response;
    } catch (error) {
      setErrorContractCreation(true);
      openNotificationWithIcon('error', 'Failed', 'Contract creation failed');
      setCreateLoading(false);
    }
  };

  const [tableSpan, setSpan] = useState<number>(24);
  const [showAddContract, setShowAdd] = useState<boolean>(false);
  if (showAddContract) {
    document.getElementById('addContract')!.style.display = 'block';
  } else {
    document.getElementById('addContract')!.style.display = 'none';
  }

  const toggleAddContract = (showAdd: boolean) => {
    const addContract = document.getElementById('addContract')!;
    if (showAdd) {
      addContract.style.display = 'block';
      setShowAdd(true);
      setSpan(18);
    } else {
      addContract.style.display = 'none';
      setShowAdd(false);
      setSpan(24);
    }
  };

  return (
    <Row gutter={16}>
      <Col span={24}>
        <div className="cta-toolbar">
          <Button
            type="primary"
            onClick={() => setAddNewContractOpen(!addNewContractOpen)}
          >
            Create New Contract
          </Button>
        </div>
      </Col>

      <Col span={24}>
        <NCRContractsTable tableData={data!} />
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

        <Form>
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
                    id: e.target.value,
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
              placeholder="Enter Status"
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
              newContract?.customer.id === '' &&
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
