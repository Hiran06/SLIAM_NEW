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
  Input,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';
import './NCRClientTable.scss';

interface CustomerType {
  customerNo: string;
  customerName: string;
  id: number;
  contactName: string;
  primaryEmail: string;
  primaryPhone: string;
  hqAddressLine1: string;
  hqAddressLine2: string;
  hqState: string;
  hqCity: string;
  hqCountry: string;
  createdAt: string;
  updatedAt: string;
  isactive: boolean;
}
interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

const customerData: CustomerType[] = [
  {
    customerNo: '123123',
    customerName: 'Bank of America',
    id: -49335600,
    contactName: 'James Smith',
    primaryEmail: 'james@boa.com',
    primaryPhone: '+353829288902',
    hqAddressLine1: '123 street name',
    hqAddressLine2: '',
    hqState: 'GA',
    hqCity: 'Atlanta',
    hqCountry: 'US',
    createdAt: '21/01/2022',
    updatedAt: '8/02/2023',
    isactive: false,
  },
  {
    customerNo: '5345345',
    customerName: 'Wells Fargo',
    id: -49335600,
    contactName: 'James Smith',
    primaryEmail: 'james@wf.com',
    primaryPhone: '+353829288902',
    hqAddressLine1: '123 street name',
    hqAddressLine2: '',
    hqState: 'CA',
    hqCity: 'Los Angeles',
    hqCountry: 'US',
    createdAt: '21/01/2022',
    updatedAt: '8/02/2023',
    isactive: false,
  },
];

const NCRClientTable = () => {
  const [data, setData] = useState<CustomerType[]>();
  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();

  const getSingleContractView = (customerID: string) => {
    console.log('View Contract');
    navigate(`/ncr/clients/${customerID}`);
  };

  const columns: ColumnsType<CustomerType> = [
    {
      title: 'Customer No',
      dataIndex: 'customerNo',
      key: 'customerNo',
    },
    {
      title: 'Customer Name',
      dataIndex: 'customerName',
      key: 'customerName',
    },
    {
      title: 'Contact Name',
      dataIndex: 'contactName',
      key: 'contactName',
    },
    {
      title: 'Primary Email',
      dataIndex: 'primaryEmail',
      key: 'primaryEmail',
    },
    {
      title: 'Primary Phone',
      dataIndex: 'primaryPhone',
      key: 'primaryPhone',
    },
    {
      title: 'HQ Address Line 1',
      dataIndex: 'hqAddressLine1',
      key: 'hqAddressLine1',
    },
    {
      title: 'HQ Address Line 2',
      dataIndex: 'hqAddressLine2',
      key: 'hqAddressLine2',
    },
    {
      title: 'HQ State',
      dataIndex: 'hqState',
      key: 'hqState',
    },
    {
      title: 'HQ City',
      dataIndex: 'hqCity',
      key: 'hqCity',
    },
    {
      title: 'HQ Country',
      dataIndex: 'hqCountry',
      key: 'hqCountry',
    },
    {
      title: 'Created At',
      dataIndex: 'createdAt',
      key: 'createdAt',
    },
    {
      title: 'Updated At',
      dataIndex: 'updatedAt',
      key: 'updatedAt',
    },
    {
      title: 'Active',
      dataIndex: 'isactive',
      key: 'isactive',
      render: (isactive: boolean) => {
        return isactive ? (
          <Tag color="green">Active</Tag>
        ) : (
          <Tag color="red">Inactive</Tag>
        );
      },
    },
    {
      title: 'Action',
      key: 'action',
      render: (text, record) => (
        <Space size="middle">
          <Button
            type="primary"
            onClick={() => getSingleContractView(record.customerNo)}
            size="small"
          >
            View
          </Button>
        </Space>
      ),
    },
  ];

  const fetchData = () => {
    setLoading(true);
    setTimeout(() => {
      setData(customerData);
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

  const [tableSpan, setSpan] = useState<number>(24);
  const [showAddContract, setShowAdd] = useState<boolean>(false);
  if (showAddContract) {
    document.getElementById('addContract')!.style.display = 'block';
  } else {
    document.getElementById('addContract')!.style.display = 'none';
  }

  const toggleAddCustomer = (showAdd: boolean) => {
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
    <Row className="h-full">
      <Col span={tableSpan}>
        <Card className="h-full">
          <div className="gridHeader">
            <h1 className="customersTitle">Customers</h1>
            <div className="AddContractButton">
              <Button type="primary" onClick={() => toggleAddCustomer(true)}>
                Add Customer
              </Button>
            </div>
          </div>
          <Table
            columns={columns}
            rowKey={(record) => record.customerNo}
            dataSource={data}
            pagination={tableParams.pagination}
            loading={loading}
          />
        </Card>
      </Col>
      <Col span={6} className="addContract" id="addContract">
        <Card className="h-full">
          <div className="gridHeader">
            <h1 className="contractsTitle">Add Contract</h1>
            <div className="AddContractButton">
              <button
                className="xButton"
                onClick={() => toggleAddCustomer(false)}
              >
                ⨉
              </button>
            </div>
          </div>
          <ul className="UpdatePropsList">
            <li>Quote ID</li>
            <li>
              <Input placeholder="Quote ID" />
            </li>
            <li>Contract Number</li>
            <li>
              <Input placeholder="Contract Number" />
            </li>
            <li>Customer ID</li>
            <li>
              <Input placeholder="Customer ID" />
            </li>
            <li>Category</li>
            <li>
              <Input placeholder="Category" />
            </li>
            <li>Customer</li>
            <li>
              <Input placeholder="Customer" />
            </li>
            <li>NCR ID</li>
            <li>
              <Input placeholder="NCR ID" />
            </li>
            <li>Status</li>
            <li>
              <Input placeholder="Status" />
            </li>
            <li>Start Date</li>
            <li>
              <Input placeholder="Start Date" />
            </li>
            <li>End Date</li>
            <li>
              <Input placeholder="End Date" />
            </li>
            <li>Active</li>
          </ul>
          <button
            className="saveButton"
            onClick={() => toggleAddCustomer(false)}
          >
            Save
          </button>
        </Card>
      </Col>
    </Row>
  );
};

export default NCRClientTable;
