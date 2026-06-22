/* eslint-disable @typescript-eslint/no-shadow */
/* eslint-disable import/no-extraneous-dependencies */
import React, { useEffect } from 'react';

import { Button, Space, Empty } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import { useClient } from '../../../../Context/ClientContextProvider';
import { useCustomers } from '../../../../hooks/queries/customer/useCustomers';
import { useTableState } from '../../../../hooks/useTableState';
import { CustomerType } from '../../../../models/CustomerType';
import GenericTable from '../../../comman/GenericTable';
import { useMultipleFilters } from '../../../../hooks/useMultipleFilters';
import TableCustomerColFilters from '../../NCRCustomerTable/TableCustomerColFilters';
import { filterMapCustomers } from '../../NCRCustomerTable/CustomerFilterConstants';

const NCRUserCustomerTable = () => {
  const { setId } = useClient();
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

  const {
    multipleFilters,
    setMultipleFilters,
    handleClearAll,
    handleClearSingleFilter,
  } = useMultipleFilters();

  const columns: ColumnsType<CustomerType> = [
    {
      title: 'Customer No',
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
      title: 'Customer Name',
      dataIndex: 'customerName',
      key: 'customerName',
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

  const { data: customers, isLoading } = useCustomers(
    page,
    pageSize,
    multipleFilters
  );

  useEffect(() => {
    tableState.tableRefresh();
  }, [multipleFilters]);

  return (
    <>
      <div className="flex flex-col mb-6 mt-4">
        <h1 className="text-3xl w-auto">Customers</h1>
      </div>
      <div className="bg-white p-4 rounded-xl">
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
          filterChips={{
            multipleFilters,
            onClearFilter: handleClearSingleFilter,
            onClearAll: handleClearAll,
            formatLabel: (key) => filterMapCustomers.get(key),
          }}
        />
      </div>
    </>
  );
};

export default NCRUserCustomerTable;
