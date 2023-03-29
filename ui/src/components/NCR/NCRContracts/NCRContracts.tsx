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

  return (
    <Row gutter={16}>
      <Col span={24}>
        <NCRContractsTable
          tableData={data!}
          searchFields={[
            { id: 'status', value: 'Status' },
            { id: 'customerNbr', value: 'Customer Number' },
            { id: 'contractNbr', value: 'Contract Number' },
          ]}
        />
      </Col>
    </Row>
  );
};

export default ClientContracts;
