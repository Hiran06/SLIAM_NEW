/* eslint-disable @typescript-eslint/no-shadow */
/* eslint-disable import/no-extraneous-dependencies */
import React, { LegacyRef, useEffect, useRef, useState } from 'react';

import {
  ExclamationCircleOutlined,
  FileExclamationOutlined,
  RedoOutlined,
  RightSquareOutlined,
} from '@ant-design/icons';
import { useQuery } from '@tanstack/react-query';
import {
  Button,
  Row,
  Col,
  Card,
  Space,
  Table,
  Tag,
  Input,
  Select,
  Empty,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import CustomerService from '../../../APIServices/CustomerService';
import { useClient } from '../../../Context/ClientContextProvider';
import { useUserPreferences } from '../../../Context/UserPreferencesProvider';
import { CustomerType } from '../../../models/CustomerType';
import ClearFilter from '../../ClearFilter';
import TableCustomSorter from '../../comman/TableCustomSorter';

interface tableData {
  searchFields?: { id: string; value: string }[];
}

const NCRCustomerTable: React.FC<tableData> = ({ searchFields }) => {
  const [searchField, setSearchField] = useState<string>('Select Field');
  const [searchValue, setSearchValue] = useState<string>('');
  const { setId } = useClient();
  const { Search } = Input;
  const { Option } = Select;
  const navigate = useNavigate();
  const getSingleCustomerView = (customerID: string) => {
    setId(customerID);
    navigate(`/ncr/customers/${customerID}/overview`, {
      replace: true,
      state: { customerID },
    });
  };
  const { pageSize: defaultPageSize, setPageSize: setDefaultPageSize } =
    useUserPreferences();
  const [page, setPage] = React.useState(0);
  const [pageSize, setPageSize] = React.useState(defaultPageSize);
  useEffect(() => {
    setPageSize(defaultPageSize);
  }, [defaultPageSize]);
  const [filters, setFilters] = React.useState('');
  const [sortBy, setSortBy] = useState<string>('');
  const [sortOrder, setSortOrder] = useState<string>('');

  const tableRefresh = () => {
    setPage(0);
    setPageSize(defaultPageSize);
  };

  const handleSort = (column: string) => {
    if (sortBy === column && sortOrder === '') {
      setSortOrder('desc');
      return;
    }
    if (sortBy === column && sortOrder === 'desc') {
      setSortOrder('asc');
      return;
    }
    if (sortBy === column && sortOrder === 'asc') {
      setSortBy('');
      setSortOrder('');
      return;
    }
    if (sortBy !== column) {
      setSortBy(column);
      setSortOrder('desc');
      return;
    }
    if (filters === '') {
      tableRefresh();
    }
  };

  const columns: ColumnsType<CustomerType> = [
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('customerNbr')}
        >
          <TableCustomSorter
            title="Customer No"
            sortOrder={sortOrder}
            column="customerNbr"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'customerNbr',
      key: 'customerNbr',
    },
    {
      title: (
        <div
          role="button"
          tabIndex={1}
          onClick={() => handleSort('customerName')}
        >
          <TableCustomSorter
            title="Customer Name"
            sortOrder={sortOrder}
            column="customerName"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'customerName',
      key: 'customerName',
    },
    {
      title: (
        <div
          role="button"
          tabIndex={2}
          onClick={() => handleSort('actionRequiredAssetCount')}
        >
          <TableCustomSorter
            title="Action Required"
            sortOrder={sortOrder}
            column="actionRequiredAssetCount"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'actionRequiredAssetCount',
      key: 'actionRequiredAssetCount',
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
      title: (
        <div
          role="button"
          tabIndex={3}
          onClick={() => handleSort('autoMovedAssetCount')}
        >
          <TableCustomSorter
            title="Auto Moved"
            sortOrder={sortOrder}
            column="autoMovedAssetCount"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'autoMovedAssetCount',
      key: 'autoMovedAssetCount',
      render: (_, record: any) => {
        if (record.autoMovedAssetCount >= 1) {
          return (
            <Tag
              color="blue"
              key={`${record.autoMovedAssetCount}-autoMovedAssetCount`}
            >
              {record.autoMovedAssetCount} <RightSquareOutlined />
            </Tag>
          );
        }
        return (
          <Tag color="green" key={record.autoMoved}>
            0
          </Tag>
        );
      },
    },

    {
      title: (
        <div
          role="button"
          tabIndex={4}
          onClick={() => handleSort('requireContractAssetCount')}
        >
          <TableCustomSorter
            title="Require Contract"
            sortOrder={sortOrder}
            column="requireContractAssetCount"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'requireContractAssetCount',
      key: 'requireContractAssetCount',
      render: (_, record: any) => {
        if (record.requireContractAssetCount >= 1) {
          return (
            <Tag
              color="volcano"
              key={`${record.requireContractAssetCount}-requireContractAssetCount`}
            >
              {record.requireContractAssetCount} <FileExclamationOutlined />
            </Tag>
          );
        }
        return (
          <Tag
            color="green"
            key={`${record.requireContractAssetCount}-requireContractAssetCount`}
          >
            0
          </Tag>
        );
      },
    },

    {
      title: (
        <div
          role="button"
          tabIndex={5}
          onClick={() => handleSort('autoUpdatedAssetCount')}
        >
          <TableCustomSorter
            title="Updated Asset"
            sortOrder={sortOrder}
            column="autoUpdatedAssetCount"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'autoUpdatedAssetCount',
      key: 'autoUpdatedAssetCount',
      render: (_, record: any) => {
        if (record.autoUpdatedAssetCount >= 1) {
          return (
            <Tag color="blue" key={record.autoUpdatedAssetCount}>
              {record.autoUpdatedAssetCount} <RedoOutlined />
            </Tag>
          );
        }
        return (
          <Tag color="green" key={record.autoUpdatedAssetCount}>
            0
          </Tag>
        );
      },
    },
    {
      title: (
        <div
          role="button"
          tabIndex={6}
          onClick={() => handleSort('assetCount')}
        >
          <TableCustomSorter
            title="Asset Count"
            sortOrder={sortOrder}
            column="assetCount"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'assetCount',
      key: 'assetCount',
    },
    {
      title: (
        <div
          role="button"
          tabIndex={6}
          onClick={() => handleSort('contractCount')}
        >
          <TableCustomSorter
            title="Contract Count"
            sortOrder={sortOrder}
            column="contractCount"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'contractCount',
      key: 'contractCount',
    },
    {
      title: (
        <div role="button" tabIndex={6} onClick={() => handleSort('siteCount')}>
          <TableCustomSorter
            title="Site Count"
            sortOrder={sortOrder}
            column="siteCount"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'siteCount',
      key: 'siteCount',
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

  const { data: customers, isLoading } = useQuery({
    queryKey: ['customers', page, pageSize, filters, sortBy, sortOrder],
    queryFn: () =>
      CustomerService.getCustomers(page, pageSize, filters, sortBy, sortOrder),
  });

  const handleSearch = (e: any) => {
    setPage(0);
    setPageSize(defaultPageSize);
    const encodedValue = encodeURIComponent(e.trim());
    setFilters(`${searchField}=${encodedValue}`);
  };

  const handleChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
    if (pagination.pageSize !== pageSize) {
      setDefaultPageSize(pagination.pageSize);
    }
  };

  const selectBefore = (
    <div>
      <Select
        defaultValue="Select Field"
        placeholder="Select Field"
        value={searchField}
        onChange={(e) => setSearchField(e)}
        style={{ width: 200 }}
        getPopupContainer={(trigger) => trigger.parentElement}
      >
        {searchFields?.map((item: { id: string; value: string }) => {
          return (
            <Option key={item.id} value={item.id}>
              {item.value}
            </Option>
          );
        })}
      </Select>
    </div>
  );

  const clearFilters = () => {
    setSearchField('Select Field');
    setSearchValue('');
    setFilters('');
  };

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
              onSearch={(e) => handleSearch(e)}
              value={searchValue}
              prefix={
                searchField !== 'Select Field' && (
                  <ClearFilter clearFilters={clearFilters} />
                )
              }
              onChange={(e) => setSearchValue(e.target.value)}
            />
          </div>
          <Table
            rowHoverable={false}
            columns={columns}
            rowKey={(record) => record.customerNbr!}
            dataSource={customers?.data}
            loading={isLoading}
            onChange={handleChange}
            locale={{
              emptyText: <Empty description="No customers" />,
            }}
            className="customer-table mt-8"
            pagination={{
              defaultPageSize,
              current: page + 1,
              pageSize,
              total: Number(customers?.headers['x-total-count']),
              pageSizeOptions: ['20', '50', '100'],
              showSizeChanger: {
                showSearch: false,
              },
              hideOnSinglePage: false,
            }}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default NCRCustomerTable;
