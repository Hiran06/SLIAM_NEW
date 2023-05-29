import React, { useEffect, useState } from 'react';

import {
  DollarCircleOutlined,
  ExclamationCircleOutlined,
  RightSquareOutlined,
} from '@ant-design/icons';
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
  Select,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { CustomerType } from '../../../models/CustomerType';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableData {
  searchFields?: { id: string; value: string }[];
}

const NCRCustomerTable: React.FC<tableData> = ({ searchFields }) => {
  const [data, setData] = useState<CustomerType[]>();
  const [loadingTable, setLoadingTable] = useState<boolean>(false);
  const [searchField, setSearchField] = useState<string>('Select Field');
  const [searchValue, setSearchValue] = useState<string>('');
  const { Search } = Input;
  const { Option } = Select;
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();
  const axiosPrivate = useAxiosPrivate();
  const getSingleCustomerView = (customerID: string) => {
    navigate(`/ncr/customers/${customerID}/overview`);
    sessionStorage.setItem('customer', customerID);
  };

  const columns: ColumnsType<CustomerType> = [
    {
      title: 'Customer No',
      dataIndex: 'customerNbr',
      key: 'customerNbr',
    },
    {
      title: 'Customer Name',
      dataIndex: 'customerName',
      key: 'customerName',
    },
    {
      title: 'Revenue Leakage',
      dataIndex: 'serviceMismatchAssetCount',
      key: 'serviceMismatchAssetCount',
      sortDirections: ['descend', 'ascend'],
      sorter: (a, b) =>
        a.serviceMismatchAssetCount! - b.serviceMismatchAssetCount!,
      render: (_, record: any) => {
        if (record.serviceMismatchAssetCount >= 1) {
          return (
            <Tag color="volcano" key={record.serviceMismatch}>
              {record.serviceMismatchAssetCount} <DollarCircleOutlined />
            </Tag>
          );
        }
        return (
          <Tag color="green" key={record.serviceMismatch}>
            0
          </Tag>
        );
      },
    },
    {
      title: 'Action Required',
      dataIndex: 'actionRequiredAssetCount',
      key: 'actionRequiredAssetCount',
      sortDirections: ['descend', 'ascend'],
      sorter: (a, b) =>
        a.actionRequiredAssetCount! - b.actionRequiredAssetCount!,
      render: (_, record: any) => {
        if (record.actionRequiredAssetCount >= 1) {
          return (
            <Tag color="volcano" key={record.actionRequired}>
              {record.actionRequiredAssetCount} <ExclamationCircleOutlined />
            </Tag>
          );
        }
        return (
          <Tag color="green" key={record.actionRequired}>
            0
          </Tag>
        );
      },
    },
    {
      title: 'Auto Moved',
      dataIndex: 'autoMovedAssetCount',
      key: 'autoMovedAssetCount',
      sortDirections: ['descend', 'ascend'],
      sorter: (a, b) => a.autoMovedAssetCount! - b.autoMovedAssetCount!,
      render: (_, record: any) => {
        return (
          <Tag color="blue" key={record.autoMovedAssetCount}>
            {record.autoMovedAssetCount}
          </Tag>
        );
      },
    },
    {
      title: 'Contract Count',
      dataIndex: 'contractCount',
      key: 'contractCount',
      sortDirections: ['descend', 'ascend'],
      sorter: (a, b) => a.contractCount! - b.contractCount!,
    },
    {
      title: 'Asset Count',
      dataIndex: 'assetCount',
      key: 'assetCount',
      sortDirections: ['descend', 'ascend'],
      sorter: (a, b) => a.assetCount! - b.assetCount!,
    },
    {
      title: 'Site Count',
      dataIndex: 'siteCount',
      key: 'siteCount',
      sortDirections: ['descend', 'ascend'],
      sorter: (a, b) => a.siteCount! - b.siteCount!,
    },
    {
      title: 'Action',
      key: 'action',
      render: (text, record) => (
        <Space size="middle">
          <Button
            type="primary"
            onClick={() => getSingleCustomerView(record.id!)}
            size="small"
          >
            View
          </Button>
        </Space>
      ),
    },
  ];

  const fetchCustomerTableData = async (
    pageParams: TablePaginationConfig,
    filters?: string
  ) => {
    setLoadingTable(true);
    axiosPrivate({
      method: 'GET',
      url: `/customers${filters ? `?${filters}` : ''}`,
      params: {
        page: pageParams.current! - 1,
        size: pageParams.pageSize,
      },
    })
      .then((response) => {
        setData(response.data);
        setLoadingTable(false);
        setTableParams({
          pagination: {
            current: pageParams.current,
            pageSize: pageParams.pageSize,
            total: Number(response.headers['x-total-count']),
          },
        });
      })
      .catch((error) => {
        console.log(error);
        setLoadingTable(false);
      });
  };

  useEffect(() => {
    fetchCustomerTableData(tableParams.pagination!);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleTableChange = (pagination: TablePaginationConfig) => {
    fetchCustomerTableData(
      {
        current: pagination.current,
        pageSize: pagination.pageSize,
      },
      searchValue
    );
  };

  const onSearch = async (value: string, pageParams: TablePaginationConfig) => {
    setLoadingTable(true);
    const encodedValue = encodeURIComponent(value.trim());
    setSearchValue(`${searchField}=${encodedValue}`);
    axiosPrivate({
      method: 'GET',
      url: `/customers?${searchField}=${encodedValue}`,
      params: {
        page: pageParams.current! - 1,
        size: pageParams.pageSize,
      },
    })
      .then((response) => {
        setData(response.data);
        setLoadingTable(false);
        setTableParams({
          pagination: {
            current: pageParams.current,
            pageSize: pageParams.pageSize,
            total: Number(response.headers['x-total-count']),
          },
        });
      })
      .catch((error) => {
        console.log(error);
        setData([]);
        setLoadingTable(false);
      });
  };

  const selectBefore = (
    <Select
      defaultValue="Select Field"
      placeholder="Select Field"
      value={searchField}
      onChange={(e) => setSearchField(e)}
      style={{ width: 200 }}
    >
      {searchFields?.map((item: { id: string; value: string }) => {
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
        <Card title="Customers" className="h-full">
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
            rowKey={(record) => record.customerNbr!}
            dataSource={data}
            loading={loadingTable}
            onChange={handleTableChange}
            pagination={{
              defaultPageSize: 10,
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

export default NCRCustomerTable;
