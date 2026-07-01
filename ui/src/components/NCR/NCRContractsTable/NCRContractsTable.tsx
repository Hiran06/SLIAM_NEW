/* eslint-disable react/no-unused-prop-types */
import { useEffect, useRef } from 'react';

import { Button, Tag, Empty } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import { useContracts } from '../../../hooks/queries/contract/useContracts';
import { useTableState } from '../../../hooks/useTableState';
import { ContractType } from '../../../models/ContractType';
import { CustomerType } from '../../../models/CustomerType';
import { convertDate } from '../../../utils/ConvertDate';
import GenericTable, { sortableTitle } from '../../comman/GenericTable';
import { useMultipleFilters } from '../../../hooks/useMultipleFilters';
import TableNCRContractsColFilters from './TableNCRContractsColFilters';
import { filterMapContracts } from './NCRContractsFilterConstants';

const NCRContractsTable = () => {
  const contractsRef = useRef(null);
  const navigate = useNavigate();

  /* const dropdownItems = [
    { id: 'ACTIVE', value: 'Active' },
    { id: 'EXPIRED', value: 'Expired' },
    { id: 'TERMINATED', value: 'Terminated' },
    { id: 'HOLD', value: 'Hold' },
    { id: 'QA_HOLD', value: 'QA Hold' },
    { id: 'OTHER', value: 'Other' },
  ]; */

  const tableState = useTableState();
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;

  const getSingleContractView = (contractID: string) => {
    navigate(`/ncr/contracts/${contractID}`);
  };
  const {
    multipleFilters,
    setMultipleFilters,
    handleClearAll,
    handleClearSingleFilter,
  } = useMultipleFilters();

  const columns: ColumnsType<ContractType> = [
    {
      title: 'Customer Name',
      dataIndex: 'customer',
      key: 'customer',
      render: (customer: CustomerType) => <span>{customer?.customerName}</span>,
    },
    {
      title: 'Customer Number',
      dataIndex: 'customer',
      key: 'customer',
      render: (customer: CustomerType) => <span>{customer?.customerNbr}</span>,
      filterDropdown: (props) =>
        TableNCRContractsColFilters(
          props,
          'customerNbr',
          'Customer Number',
          setMultipleFilters,
          multipleFilters
        ),
    },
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
        TableNCRContractsColFilters(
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
        TableNCRContractsColFilters(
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
        if (status === 'ACTIVE') {
          return <Tag color="green">Active</Tag>;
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
        TableNCRContractsColFilters(
          props,
          'customerNbr',
          'Customer Number',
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

  const { data: contracts, isLoading } = useContracts(
    page,
    pageSize,
    multipleFilters,
    sortBy,
    sortOrder
  );

  const handleChange = (pagination: any) => {
    tableState.handlePageChange(pagination);
    //@ts-ignore
    contractsRef.current.scrollIntoView({ behavior: 'smooth' });
  };

  useEffect(() => {
    tableState.tableRefresh();
  }, [multipleFilters]);

  return (
    <div className="bg-white p-4 rounded-xl">
      <GenericTable<ContractType>
        columns={columns}
        rowKey={(record) => record.id!}
        dataSource={contracts?.data}
        totalCount={Number(contracts?.headers['x-total-count'])}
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

export default NCRContractsTable;
