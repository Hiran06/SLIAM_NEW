/* eslint-disable react/no-unused-prop-types */
import React, { useEffect } from 'react';

import { Button, Tag, Empty } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import useAuth from '../../../hooks/useAuth';
import { useClientContracts } from '../../../hooks/queries/contract/useClientContracts';
import { useTableState } from '../../../hooks/useTableState';
import { ContractType } from '../../../models/ContractType';
import { convertDate } from '../../../utils/ConvertDate';
import GenericTable, { sortableTitle } from '../../comman/GenericTable';
import { useMultipleFilters } from '../../../hooks/useMultipleFilters';
import { filterMapContracts } from './FilterConstants';
import TableClientContractsColFilters from './TableClientContractsColFilters';

interface tableDataProps {
  isCustomer?: boolean;
}

const ClientContractsTable: React.FC<tableDataProps> = ({ isCustomer }) => {
  const { id: customerId } = useClient();
  const { id: clientID } = useClient();
  const { auth } = useAuth();
  const navigate = useNavigate();

  const tableState = useTableState();
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;

  const {
    multipleFilters,
    setMultipleFilters,
    handleClearAll,
    handleClearSingleFilter,
  } = useMultipleFilters();

  const getSingleContractView = (contractID: string) => {
    if (
      isCustomer &&
      (auth.roles.includes('ncr-admin') || auth.roles.includes('ncr-user'))
    ) {
      navigate(`/ncr/customers/${clientID}/contracts/${contractID}`);
    } else if (
      auth.roles.includes('ncr-admin') ||
      auth.roles.includes('ncr-user')
    ) {
      navigate(`/ncr/contracts/${contractID}`);
    } else if (auth.roles.includes('ncr-client')) {
      navigate(`/dashboard/contracts/${contractID}`);
    }
  };

  const columns: ColumnsType<ContractType> = [
    {
      title: sortableTitle(
        'Contract Number',
        'contractNbr',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'contractNbr',
      key: 'contractNbr',
      filterDropdown: (props) =>
        TableClientContractsColFilters(
          props,
          'contractNbr',
          'Contract Number',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: sortableTitle(
        'Contract Modifier',
        'contractModifier',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'contractModifier',
      key: 'contractModifier',
      filterDropdown: (props) =>
        TableClientContractsColFilters(
          props,
          'contractModifier',
          'Contract Modifier',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      /* title: sortableTitle(
            'Category',
            'category',
            sortBy,
            sortOrder,
            tableState.handleSort
          ), */
      title: 'Category',
      dataIndex: 'category',
      key: 'category',
      render: (text) => <p>{text}</p>,
    },
    {
      title: sortableTitle(
        'Status',
        'status',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      key: 'status',
      dataIndex: 'status',
      render: (_, { status }) => {
        let color = 'green';
        let text = 'Active';
        if (status === 'EXPIRED') {
          color = 'volcano';
          text = 'Expired';
        }
        if (status === 'HOLD') {
          color = 'yellow';
          text = 'Hold';
        }
        if (status === 'TERMINATED') {
          return <Tag color="default">Terminated</Tag>;
        }
        if (status === 'EXPIRED') {
          return <Tag color="red">Expired</Tag>;
        }
        if (status === 'HOLD') {
          return <Tag color="orange">Hold</Tag>;
        }
        if (status === 'QA_HOLD') {
          return <Tag color="yellow">Pending</Tag>;
        }

        return <Tag color="default">Other</Tag>;
      },
      filterDropdown: (props) =>
        TableClientContractsColFilters(
          props,
          'status',
          'Status',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      /* title: sortableTitle(
            'Start Date',
            'startDate',
            sortBy,
            sortOrder,
            tableState.handleSort
          ), */
      title: 'Start Date',
      dataIndex: 'startDate',
      key: 'startDate',
      render: (text) => <p>{text}</p>,
    },
    {
      /* title: sortableTitle(
            'End Date',
            'endDate',
            sortBy,
            sortOrder,
            tableState.handleSort
          ), */
      title: 'End Date',
      dataIndex: 'endDate',
      key: 'endDate',
      render: (text) => <p>{text}</p>,
    },
    {
      title: sortableTitle(
        'Last Updated',
        'updatedAt',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'updatedAt',
      key: 'updatedAt',
      render: (text) => {
        return convertDate(text);
      },
    },
  ];

  const { data: contracts, isLoading } = useClientContracts(
    page,
    pageSize,
    customerId!,
    multipleFilters,
    sortBy,
    sortOrder
  );

  const handleChange = (pagination: any) => {
    tableState.handlePageChange(pagination);
  };

  useEffect(() => {
    tableState.tableRefresh();
  }, [multipleFilters]);

  return (
    <div className="bg-white rounded-xl p-4">
      <GenericTable<ContractType>
        columns={columns}
        rowKey={(record) => record.id!}
        dataSource={contracts?.data}
        totalCount={Number(contracts?.headers['x-total-count']) || 0}
        loading={isLoading}
        page={page}
        pageSize={pageSize}
        defaultPageSize={defaultPageSize}
        onPageChange={handleChange}
        sortBy={sortBy}
        sortOrder={sortOrder}
        onSort={tableState.handleSort}
        locale={{
          emptyText: <Empty description="No contracts" />,
        }}
        className="mt-8"
        filterChips={{
          multipleFilters,
          onClearFilter: handleClearSingleFilter,
          onClearAll: handleClearAll,
          formatLabel: (key) => filterMapContracts.get(key),
        }}
      />
    </div>
  );
};

export default ClientContractsTable;
