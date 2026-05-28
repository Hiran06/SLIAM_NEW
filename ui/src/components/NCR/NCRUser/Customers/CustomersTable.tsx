/* eslint-disable @typescript-eslint/no-shadow */
/* eslint-disable import/no-extraneous-dependencies */
import React, { useState } from 'react';

import { Button, Row, Col, Card, Space, Input, Select, Empty } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import { useClient } from '../../../../Context/ClientContextProvider';
import { useCustomers } from '../../../../hooks/queries/customer/useCustomers';
import { useTableState } from '../../../../hooks/useTableState';
import { CustomerType } from '../../../../models/CustomerType';
import GenericTable from '../../../comman/GenericTable';
import ClearFilter from '../../../ClearFilter';

interface tableData {
  searchFields?: { id: string; value: string }[];
}

const NCRUserCustomerTable: React.FC<tableData> = ({ searchFields }) => {
  const [searchField, setSearchField] = useState<string>('Select Field');
  const [searchValue, setSearchValue] = useState<string>('');
  const { setId } = useClient();
  const { Search } = Input;
  const navigate = useNavigate();
  const tableState = useTableState();
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;
  const getSingleCustomerView = (
    customerId: string,
    customerNbr: string,
    customerName: string
  ) => {
    setId(customerId);
    navigate(`/ncr-user/customers/${customerId}/assets`, {
      state: { customerId, customerNbr, customerName },
    });
  };

  const [filters, setFilters] = React.useState('');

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
      title: 'Asset Count',
      dataIndex: 'assetCount',
      key: 'assetCount',
      sortDirections: ['descend', 'ascend'],
      sorter: (a, b) => a.assetCount! - b.assetCount!,
    },
    {
      title: 'Contract Count',
      dataIndex: 'contractCount',
      key: 'contractCount',
      sortDirections: ['descend', 'ascend'],
      sorter: (a, b) => a.contractCount! - b.contractCount!,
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
            onClick={() =>
              getSingleCustomerView(
                record.id!,
                record.customerNbr!,
                record.customerName!
              )
            }
            size="small"
          >
            View
          </Button>
        </Space>
      ),
    },
  ];

  const { data: customers, isLoading } = useCustomers(page, pageSize, filters);

  const handleSearch = (e: any) => {
    tableState.tableRefresh();
    const encodedValue = encodeURIComponent(e.trim());
    setFilters(`${searchField}=${encodedValue}`);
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
      options={searchFields?.map((item) => {
        return { value: item.id, label: item.value };
      })}
    />
  );

  const clearFilters = () => {
    setSearchField('Select Field');
    setSearchValue('');
    setFilters('');
    tableState.tableRefresh();
  };

  return (
    <>
      <div className="flex flex-col mb-6 mt-4">
        <h1 className="text-3xl w-auto">Customers</h1>
        {/* <p>Explore customers and auto updated assets at a glance.</p> */}
      </div>
      <div className="bg-white p-4 rounded-xl">
        <Space.Compact className="w-full">
          {selectBefore}
          <Search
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
          dataSource={customers?.data}
          rowKey={(record) => record.customerNbr!}
          totalCount={Number(customers?.headers['x-total-count'])}
          loading={isLoading}
          page={page}
          pageSize={pageSize}
          defaultPageSize={defaultPageSize}
          onPageChange={tableState.handlePageChange}
          sortBy={sortBy}
          sortOrder={sortOrder}
          onSort={tableState.handleSort}
          className="customer-table mt-8"
          locale={{
            emptyText: <Empty description="No customers" />,
          }}
        />
      </div>
    </>
  );
};

export default NCRUserCustomerTable;
