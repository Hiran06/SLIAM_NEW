/* eslint-disable react/no-unused-prop-types */
import React, { useEffect, useState } from 'react';

import {
  Button,
  Row,
  Col,
  Card,
  Space,
  Table,
  TablePaginationConfig,
  Tag,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import ContractService from '../../../APIServices/ContractsService';
import { useClient } from '../../../Context/ClientContextProvider';
import { ContractType } from '../../../models/ContractType';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  tableData: ContractType[];
}

const ClientContractsTable: React.FC<tableDataProps> = ({ tableData }) => {
  const { singleClient } = useClient();
  const [data, setData] = useState<ContractType[]>(tableData!);
  const [addNewContractOpen, setAddNewContractOpen] = useState(false);
  const [dropdownItems, setDropdownItems] = useState([
    'Initialized',
    'Active',
    'Pending Approval',
    'Issue',
  ]);

  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });

  const navigate = useNavigate();

  const getSingleContractView = (contractID: string) => {
    navigate(contractID);
  };

  const fetchAssetTableData = async () => {
    setLoading(true);
    try {
      const response = await ContractService.getAllContractsByCustomer(
        singleClient?.id as string
      );
      setData(response.data);
      setTableParams({
        ...tableParams,
        pagination: {
          ...tableParams.pagination,
          total: 10,
          // 200 is mock data, you should read it from server
          // total: data.totalCount,
        },
      });
      setLoading(false);
    } catch (error: any) {
      setData([]);
      console.log(error);
      setLoading(false);
    }
  };
  useEffect(() => {
    fetchAssetTableData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tableData]);

  const convertDate = (d: string) => {
    const p = d.split('/');
    return +(p[2] + p[1] + p[0]);
  };

  const columns: ColumnsType<ContractType> = [
    {
      title: 'Contract Number',
      dataIndex: 'contractNbr',
      key: 'contractNbr',
      render: (text) => <span>{text}</span>,
    },
    {
      title: 'Category',
      dataIndex: 'category',
      key: 'category',
    },
    {
      title: 'Customer',
      dataIndex: 'customer',
      key: 'customer',
      render: (customer) => <span>{customer.customerName}</span>,
    },
    {
      title: 'NCR ID',
      dataIndex: 'ncrId',
      key: 'ncrId',
    },
    {
      title: 'Start Date',
      dataIndex: 'startDate',
      key: 'startDate',
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
      sorter: (a, b) => convertDate(a.startDate!) - convertDate(b.startDate!),
    },
    {
      title: 'End Date',
      dataIndex: 'endDate',
      key: 'endDate',
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
      sorter: (a, b) => convertDate(a.endDate!) - convertDate(b.endDate!),
    },
    {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      filters: [
        ...dropdownItems.map((item) => ({
          text: item,
          value: item,
        })),
      ],
      filterMode: 'menu',
      // eslint-disable-next-line @typescript-eslint/ban-ts-comment
      // @ts-ignore
      onFilter: (value: string, record) => record.status.startsWith(value),
      render: (text, { status }) => {
        let color = 'green';
        if (status === 'Rejected') {
          color = 'volcano';
        }
        if (status === 'Pending') {
          color = 'yellow';
        }
        if (status === 'service change') {
          color = 'blue';
        }
        if (status === 'Initialized') {
          color = 'cyan';
        }
        return (
          <Tag color={color} key={status}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Action',
      key: 'action',
      render: (_, record) => (
        <Button
          type="primary"
          onClick={() => getSingleContractView(record.id!)}
          size="small"
        >
          View
        </Button>
      ),
    },
  ];
  return (
    <Row className="h-full">
      <Col span={24}>
        <Card title="Contracts" className="h-full">
          <Table
            columns={columns}
            rowKey={(record) => record.id!}
            dataSource={data}
            pagination={tableParams.pagination}
            loading={loading}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default ClientContractsTable;
