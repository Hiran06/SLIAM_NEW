import React, { useEffect, useState } from 'react';

import {
  Button,
  Card,
  Col,
  Input,
  Row,
  Space,
  Table,
  TablePaginationConfig,
  Tag,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';
import './NCRContracts.scss';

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
    <Row gutter={20} className="h-full">
      <Col span={24}>
        <Row gutter={25}>
          <Col span={tableSpan}>
            <Card className="h-full">
              <div className="gridHeader">
                <h1 className="contractsTitle">Contracts</h1>
                <div className="AddContractButton">
                  <Button
                    type="primary"
                    onClick={() => toggleAddContract(true)}
                  >
                    Add Contract
                  </Button>
                </div>
              </div>
              <Table
                columns={columns}
                rowKey={(record) => record.key}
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
                    onClick={() => toggleAddContract(false)}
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
                onClick={() => toggleAddContract(false)}
              >
                Save
              </button>
            </Card>
          </Col>
        </Row>
      </Col>
    </Row>
  );
};

export default ClientContracts;
