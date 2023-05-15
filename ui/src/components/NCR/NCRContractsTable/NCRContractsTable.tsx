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
  Select,
  Input,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate, useLocation } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import useAuth from '../../../hooks/useAuth';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { ContractType } from '../../../models/ContractType';
import { CustomerType } from '../../../models/CustomerType';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  tableData?: ContractType[];
  searchFields?: { id: string; value: string }[];
  isCustomer?: boolean;
}

const NCRContractsTable: React.FC<tableDataProps> = ({
  tableData,
  searchFields,
  isCustomer,
}) => {
  const [data, setData] = useState<ContractType[]>(tableData!);
  const [addNewContractOpen, setAddNewContractOpen] = useState(false);
  const location = useLocation();
  const [searchField, setSearchField] = useState('Select Field');
  const [loadingTable, setLoadingTable] = useState(false);
  const { Search } = Input;
  const { Option } = Select;
  const axiosPrivate = useAxiosPrivate();
  const dashboard = location.pathname.split('/')[1];
  const lastSegment = location.pathname.split('/').pop();
  const clientID = sessionStorage.getItem('customer');
  const { auth } = useAuth();
  const [dropdownItems, setDropdownItems] = useState([
    'Initialized',
    'Active',
    'PendingApproval',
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
  const { singleClient } = useClient();

  const getSingleContractView = (contractID: string, customerID: string) => {
    if (isCustomer && auth.roles.includes('ncr-admin')) {
      navigate(`/ncr/customers/${clientID}/contracts/${contractID}`);
    } else if (auth.roles.includes('ncr-admin')) {
      navigate(`/ncr/contracts/${contractID}`);
    } else if (auth.roles.includes('ncr-client')) {
      navigate(`/dashboard/contracts/${contractID}`);
    }
  };

  const fetchContractTableData = async (pageParams: any, filters?: any) => {
    setLoading(true);
    let apiPath: string;
    if (isCustomer) {
      apiPath = `?customerId=${clientID}`;
    } else {
      apiPath = ``;
    }
    try {
      axiosPrivate({
        method: 'GET',
        url: `contracts${apiPath}`,
        params: {
          filters,
          page: pageParams.current - 1,
          size: pageParams.pageSize,
        },
      }).then((response) => {
        setData(response.data);
        setLoading(false);
        setTableParams({
          pagination: {
            current: pageParams.current,
            pageSize: pageParams.pageSize,
            total: Number(response.headers['x-total-count']),
          },
        });
      });
    } catch (error: any) {
      console.log(error);
      setLoadingTable(false);
    }
  };

  useEffect(() => {
    fetchContractTableData(tableParams.pagination);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleTableChange = (pagination: any) => {
    fetchContractTableData({
      current: pagination.current,
      pageSize: pagination.pageSize,
    });
  };

  const convertDate = (d: string) => {
    const p = d.split('/');
    return +(p[2] + p[1] + p[0]);
  };

  const columns: ColumnsType<ContractType> = [
    {
      title: 'Contract Number',
      dataIndex: 'contractNbr',
      key: 'contractNbr',
      render: (text) => <p>{text}</p>,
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
      render: (customer: CustomerType) => <span>{customer?.customerName}</span>,
    },
    {
      title: 'Start Date',
      dataIndex: 'startDate',
      key: 'startDate',
      sortDirections: ['descend', 'ascend'],
      responsive: ['lg'],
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
      sortDirections: ['descend', 'ascend'],
      responsive: ['lg'],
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
        text = 'Active';
        if (status === 'Expired') {
          color = 'volcano';
        }
        if (status === 'PendingApproval') {
          color = 'yellow';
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
      render: (_, record: any) => (
        <Button
          type="primary"
          onClick={() => getSingleContractView(record.id!, clientID!)}
          size="small"
        >
          View
        </Button>
      ),
    },
  ];

  const onSearch = async (value: string, pageParams: TablePaginationConfig) => {
    setLoadingTable(true);
    let apiPath: string;
    if (isCustomer) {
      apiPath = `?customerId=${
        singleClient?.id
      }&${searchField}=${value.trim()}`;
    } else {
      apiPath = `?${searchField}=${value.trim()}`;
    }
    try {
      axiosPrivate({
        method: 'GET',
        url: `contracts${apiPath}`,
        params: {
          page: pageParams!.current! - 1,
          size: pageParams?.pageSize,
        },
      }).then((response) => {
        setData(response.data);
        setLoadingTable(false);
        setTableParams({
          pagination: {
            current: tableParams.pagination!.current! - 1,
            pageSize: tableParams.pagination?.pageSize,
            total: Number(response.headers['x-total-count']),
          },
        });
      });
    } catch (error: any) {
      console.log(error);
      setLoadingTable(false);
    }
  };

  const selectBefore = (
    <Select
      defaultValue="Select Field"
      placeholder="Select Field"
      value={searchField}
      onChange={(e) => setSearchField(e)}
      style={{ width: 200 }}
    >
      {searchFields?.map((item) => {
        return (
          <Option key={item.id} value={item.id}>
            {item.value}
          </Option>
        );
      })}
    </Select>
  );
  return (
    <Row className="h-full">
      <Col span={24}>
        <Card title="Contracts" className="h-full">
          <div className="search-bar">
            <Search
              addonBefore={selectBefore}
              placeholder="Search"
              enterButton="Search"
              size="large"
              allowClear
              onSearch={(e) => onSearch(e, tableParams.pagination!)}
            />
          </div>
          <br />
          <Table
            columns={columns}
            rowKey={(record) => record.id!}
            dataSource={data}
            loading={loading}
            onChange={handleTableChange}
            pagination={{
              total: tableParams.pagination?.total,
              pageSizeOptions: ['10', '20', '50', '100'],
              showSizeChanger: true,
            }}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default NCRContractsTable;
