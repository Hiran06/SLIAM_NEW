import React, { useEffect, useState } from 'react';

import FallOutlined from '@ant-design/icons/FallOutlined';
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
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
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
  tableData?: CustomerType[];
  searchFields?: { id: string; value: string }[];
}

const NCRCustomerTable: React.FC<tableData> = ({ tableData, searchFields }) => {
  const [data, setData] = useState<CustomerType[]>();
  const [loading, setLoading] = useState(false);
  const [loadingTable, setLoadingTable] = useState(false);
  const [searchField, setSearchField] = useState('Select Field');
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
      dataIndex: 'actionRequired',
      key: 'actionRequired',
      render: (_, record: any) => {
        if (record.actionRequiredCount <= 1) {
          return (
            <Tag
              color="volcano"
              key={record.actionRequired}
              className="asset-approval-link"
            >
              {record.actionRequiredCount} <FallOutlined />
            </Tag>
          );
        }
        return (
          <Tag
            color="green"
            key={record.actionRequired}
            className="asset-approval-link"
          >
            0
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

  const fetchCustomerTableData = async (pageParams: any, filters?: any) => {
    setLoadingTable(true);
    axiosPrivate({
      method: 'GET',
      url: '/customers',
      params: {
        filters,
        page: pageParams.current - 1,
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
    fetchCustomerTableData(tableParams.pagination);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleTableChange = (pagination: any) => {
    fetchCustomerTableData({
      current: pagination.current,
      pageSize: pagination.pageSize,
    });
  };

  const onSearch = async (value: string, pageParams: any) => {
    setLoadingTable(true);

    axiosPrivate({
      method: 'GET',
      url: `/customers?${searchField}=${value}`,
      params: {
        page: pageParams.current - 1,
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
