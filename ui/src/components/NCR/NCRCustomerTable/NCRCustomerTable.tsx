import { useEffect, useRef, useState } from 'react';

import { RightSquareOutlined } from '@ant-design/icons';
import { Button, Empty, Tag } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import { useCustomers } from '../../../hooks/queries/customer/useCustomers';
import { useTableState } from '../../../hooks/useTableState';
import { CustomerType } from '../../../models/CustomerType';
import GenericTable, { sortableTitle } from '../../comman/GenericTable';
import { useMultipleFilters } from '../../../hooks/useMultipleFilters';
import TableCustomerColFilters from './TableCustomerColFilters';
import { filterMapCustomers } from './CustomerFilterConstants';

const NCRCustomerTable = () => {
  const customersRef = useRef(null);
  const { setId } = useClient();
  const navigate = useNavigate();
  const getSingleCustomerView = (customerID: string) => {
    setId(customerID);
    navigate(`/ncr/customers/${customerID}/overview`, {
      state: { customerID },
    });
  };
  const tableState = useTableState();
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;
  const {
    multipleFilters,
    setMultipleFilters,
    handleClearAll,
    handleClearSingleFilter,
  } = useMultipleFilters();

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
      filterDropdown: (props) =>
        TableCustomerColFilters(
          props,
          'customerNbr',
          'Customer No',
          setMultipleFilters,
          multipleFilters
        ),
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
      filterDropdown: (props) =>
        TableCustomerColFilters(
          props,
          'customerName',
          'Customer Name',
          setMultipleFilters,
          multipleFilters
        ),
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
    multipleFilters,
    sortBy,
    sortOrder
  );

  const handleChange = (pagination: any) => {
    tableState.handlePageChange(pagination);
    //@ts-expect-error
    customersRef.current?.scrollIntoView({ behaviour: 'smooth' });
  };

  useEffect(() => {
    tableState.tableRefresh();
  }, [multipleFilters]);

  return (
    <div className="bg-white p-4 rounded-xl" ref={customersRef}>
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
        filterChips={{
          multipleFilters,
          onClearFilter: handleClearSingleFilter,
          onClearAll: handleClearAll,
          formatLabel: (key) => filterMapCustomers.get(key),
        }}
      />
    </div>
  );
};

export default NCRCustomerTable;
