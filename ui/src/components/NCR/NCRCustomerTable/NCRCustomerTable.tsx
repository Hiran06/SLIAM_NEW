import { useRef, useState } from 'react';

import {
  ExclamationCircleOutlined,
  FileExclamationOutlined,
  RedoOutlined,
  RightSquareOutlined,
} from '@ant-design/icons';
import {
  Button,
  Card,
  Empty,
  Space,
  Tag,
  Input,
  Select,
  Typography,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import { useCustomers } from '../../../hooks/queries/customer/useCustomers';
import { useTableState } from '../../../hooks/useTableState';
import { CustomerType } from '../../../models/CustomerType';
import ClearFilter from '../../ClearFilter';
import GenericTable, { sortableTitle } from '../../comman/GenericTable';

interface tableData {
  searchFields?: { id: string; value: string }[];
}

const NCRCustomerTable = ({ searchFields }: tableData) => {
  const customersRef = useRef(null);
  const [searchField, setSearchField] = useState<string>('Select Field');
  const [searchValue, setSearchValue] = useState<string>('');
  const { setId } = useClient();
  const { Search } = Input;
  const navigate = useNavigate();
  const getSingleCustomerView = (customerID: string) => {
    setId(customerID);
    navigate(`/ncr/customers/${customerID}/overview`, {
      state: { customerID },
    });
  };
  const tableState = useTableState();
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;
  const [filters, setFilters] = useState('');

  const columns: ColumnsType<CustomerType> = [
    {
      title: sortableTitle(
        'Customer No',
        'customerNbr',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'customerNbr',
      key: 'customerNbr',
    },
    {
      title: sortableTitle(
        'Customer Name',
        'customerName',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'customerName',
      key: 'customerName',
      render: (text) => <span className=" whitespace-nowrap">{text}</span>,
    },
    {
      title: 'Action Required',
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
      title: 'Auto Moved',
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
      title: 'Require Contract',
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
      title: 'Updated Asset',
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
      title: 'Asset Count',
      dataIndex: 'assetCount',
      key: 'assetCount',
    },
    {
      title: 'Contract Count',
      dataIndex: 'contractCount',
      key: 'contractCount',
    },
    {
      title: 'Site Count',
      dataIndex: 'siteCount',
      key: 'siteCount',
    },
    {
      title: 'Action',
      key: 'action',
      render: (_, record) => (
        <Button
          type="primary"
          onClick={() => getSingleCustomerView(record.id!)}
          size="small"
        >
          View
        </Button>
      ),
    },
  ];

  const { data: customers, isLoading } = useCustomers(
    page,
    pageSize,
    filters,
    sortBy,
    sortOrder
  );

  const handleSearch = (e: any) => {
    tableState.tableRefresh();
    const encodedValue = encodeURIComponent(e.trim());
    setFilters(`${searchField}=${encodedValue}`);
  };

  const handleChange = (pagination: any) => {
    tableState.handlePageChange(pagination);
    //@ts-expect-error
    customersRef.current?.scrollIntoView({ behaviour: 'smooth' });
  };

  const selectBefore = (
    <Select
      variant="filled"
      defaultValue="Select Field"
      placeholder="Select Field"
      value={searchField}
      onChange={(e) => setSearchField(e)}
      style={{ width: 200, backgroundColor: '#fafafa' }}
      getPopupContainer={(trigger) => trigger.parentElement}
      className="border-ncr-brand-light-teal text-center"
      options={searchFields?.map((item: { id: string; value: string }) => {
        return { value: item.id, label: item.value };
      })}
    />
  );

  const clearFilters = () => {
    setSearchField('Select Field');
    setSearchValue('');
    setFilters('');
    //@ts-expect-error
    customersRef.current?.scrollIntoView({ behaviour: 'smooth' });
  };

  return (
    <div className="bg-white p-4 rounded-xl" ref={customersRef}>
      <Space.Compact className="w-full">
        {selectBefore}
        <Search
          id="customer-search-bar"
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
      </Space.Compact>
      <GenericTable<CustomerType>
        columns={columns}
        dataSource={customers?.data || []}
        rowKey={(record) => record.customerNbr!}
        totalCount={Number(customers?.headers['x-total-count'])}
        loading={isLoading}
        page={page}
        pageSize={pageSize}
        defaultPageSize={defaultPageSize}
        onPageChange={handleChange}
        sortBy={sortBy}
        sortOrder={sortOrder}
        onSort={tableState.handleSort}
        locale={{ emptyText: <Empty description="No customers" /> }}
        className="mt-4"
      />
    </div>
  );
};

export default NCRCustomerTable;
