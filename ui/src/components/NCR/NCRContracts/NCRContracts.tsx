import React, { useEffect, useState } from 'react';

import {
  Button,
  Card,
  Col,
  Drawer,
  Input,
  Radio,
  Row,
  Select,
  Form,
  Table,
  TablePaginationConfig,
  Tag,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

interface ContractType {
  key: string;
  quoteId: string;
  client: string;
  numberOfAssets: number;
  startDate: string;
  endDate: string;
  status: string;
}
interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

const contractData: ContractType[] = [
  {
    key: '1',
    client: 'Wells Fargo',
    quoteId: '649305',
    numberOfAssets: 10,
    startDate: '01/01/2021',
    endDate: '01/01/2024',
    status: 'Accepted',
  },
  {
    key: '2',
    client: 'Chase',
    quoteId: '12305',
    numberOfAssets: 55,
    startDate: '01/01/2021',
    endDate: '01/01/2024',
    status: 'Accepted',
  },
  {
    key: '3',
    client: 'Bank of America',
    quoteId: '344305',
    numberOfAssets: 12,
    startDate: '01/01/2022',
    endDate: '01/01/2024',
    status: 'Accepted',
  },
];

const ClientContracts: React.FC = () => {
  const [data, setData] = useState<ContractType[]>();
  const [addNewContractOpen, setAddNewContractOpen] = useState(false);
  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();

  const getSingleContractView = (customerID: string) => {
    navigate(`/ncr/contracts/${customerID}`);
  };
  const columns: ColumnsType<ContractType> = [
    {
      title: 'Quote ID',
      dataIndex: 'quoteId',
      key: 'quoteId',
      render: (text) => <p>{text}</p>,
    },
    {
      title: 'Client',
      dataIndex: 'client',
      key: 'client',
    },
    {
      title: 'Number of Assets',
      dataIndex: 'numberOfAssets',
      key: 'numberOfAssets',
    },

    {
      title: 'Start Date',
      dataIndex: 'startDate',
      key: 'startDate',
    },
    {
      title: 'End Date',
      dataIndex: 'endDate',
      key: 'endDate',
    },
    {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      render: (_, { status }) => {
        let color = 'green';
        if (status === 'loser') {
          color = 'volcano';
        }
        return (
          <Tag color={color} key={status}>
            {status.toUpperCase()}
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
          onClick={() => getSingleContractView(record.quoteId)}
          size="small"
        >
          View
        </Button>
      ),
    },
  ];

  const fetchData = () => {
    setLoading(true);
    setTimeout(() => {
      setData(contractData);
      setLoading(false);
      setTableParams({
        ...tableParams,
        pagination: {
          ...tableParams.pagination,
          total: 10,
          // 200 is mock data, you should read it from server
          // total: data.totalCount,
        },
      });
    }, 1000);
  };

  useEffect(() => {
    fetchData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  return (
    <>
      <Row gutter={25}>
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
      </Row>
      <Row gutter={25}>
        <Col span={24}>
          <Card title="Contracts" className="h-full">
            <Table
              columns={columns}
              rowKey={(record) => record.key}
              dataSource={data}
              pagination={tableParams.pagination}
              loading={loading}
            />
          </Card>
        </Col>
      </Row>
      <Drawer
        title="Create New Asset"
        placement="right"
        closable
        onClose={() => setAddNewContractOpen(!addNewContractOpen)}
        size="large"
        open={addNewContractOpen}
      >
        <Form>
          <Form.Item label="Manufacturer">
            <Input placeholder="Enter Manufacturer Name" />
          </Form.Item>
          <Form.Item label="Product ID">
            <Input placeholder="Product ID" />
          </Form.Item>
          <Form.Item label="Serial Number">
            <Input placeholder="Enter Serial Number" />
          </Form.Item>
          <Form.Item label="Service Provider">
            <Input placeholder="Enter Service Provider" />
          </Form.Item>
          <Form.Item label="Expected Address">
            <Input placeholder="Address 1" />
            <Input placeholder="Address 2" />
            <Input placeholder="City" />
            <Select placeholder="State">
              <Select.Option value="1">State</Select.Option>
              <Select.Option value="2">Option 2</Select.Option>
              <Select.Option value="3">Option 3</Select.Option>
            </Select>
            <Input placeholder="Zip" />
          </Form.Item>
          <Form.Item label="Currently at destination?">
            <Radio.Group>
              <Radio value="1">Yes</Radio>
              <Radio value="2">No</Radio>
            </Radio.Group>
          </Form.Item>
          <Button type="primary">Initialize ATM</Button>
        </Form>
      </Drawer>
    </>
  );
};

export default ClientContracts;
