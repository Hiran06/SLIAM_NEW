/* eslint-disable react/no-unused-prop-types */
import React, { useEffect, useState } from 'react';

import { Button, Row, Col, Card, Tag, Select, Input, Empty, Space } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import useAuth from '../../../hooks/useAuth';
import { useClientContracts } from '../../../hooks/queries/contract/useClientContracts';
import { useTableState } from '../../../hooks/useTableState';
import { ContractType } from '../../../models/ContractType';
import { convertDate } from '../../../utils/ConvertDate';
import ClearFilter from '../../ClearFilter';
import GenericTable, { sortableTitle } from '../../comman/GenericTable';

interface tableDataProps {
  searchFields?: { id: string; value: string }[];
  isCustomer?: boolean;
}

const ClientContractsTable: React.FC<tableDataProps> = ({
  searchFields,
  isCustomer,
}) => {
  const { id: customerId } = useClient();
  const [searchField, setSearchField] = useState('Select Field');
  const [searchFieldSub, setSearchFieldSub] = useState('Select Field');
  const { Search } = Input;
  const { id: clientID } = useClient();
  const [disableSearch, setDisableSearch] = useState(false);
  const [searchValue, setSearchValue] = useState('');
  const { auth } = useAuth();
  const navigate = useNavigate();
  const dropdownItems = [
    { id: 'ACTIVE', value: 'Active' },
    { id: 'EXPIRED', value: 'Expired' },
    { id: 'TERMINATED', value: 'Terminated' },
    { id: 'HOLD', value: 'Hold' },
  ];

  const tableState = useTableState();
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;
  const [filters, setFilters] = useState('');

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
      render: (text) => <p>{text}</p>,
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
      render: (text) => <p>{text}</p>,
    },
    {
      title: 'Auto Updates',
      dataIndex: 'autoUpdated',
      key: 'autoUpdated',
      render: (_, record) => {
        const color = 'green';
        const text = 'No Updates';
        if (record.autoUpdated) {
          return (
            <Tag
              color="blue"
              key={record.id}
              className="asset-approval-link"
              onClick={() => getSingleContractView(record.id!)}
            >
              Auto Updates
            </Tag>
          );
        }

        return (
          <Tag color={color} key={record.id}>
            {text}
          </Tag>
        );
      },
    },

    {
      title: 'Asset Updated',
      dataIndex: 'assetUpdated',
      key: 'assetUpdated',
      render: (_, record) => {
        const color = 'green';
        const text = 'No Updates';
        if (record.autoUpdated) {
          return (
            <Tag color="blue" key={record.id}>
              Asset Updates
            </Tag>
          );
        }

        return (
          <Tag color={color} key={record.id}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Service Updated',
      dataIndex: 'serviceUpdated',
      key: 'serviceUpdated',
      render: (_, record) => {
        const color = 'green';
        const text = 'No Updates';
        if (record.autoUpdated) {
          return (
            <Tag color="blue" key={record.id}>
              Service Updates
            </Tag>
          );
        }

        return (
          <Tag color={color} key={record.id}>
            {text}
          </Tag>
        );
      },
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
      render: (text, { status }) => {
        let color = 'green';
        text = 'Active';
        if (status === 'EXPIRED') {
          color = 'volcano';
          text = 'Expired';
        }
        if (status === 'HOLD') {
          color = 'yellow';
          text = 'Hold';
        }
        if (status === 'TERMINATED') {
          color = 'red';
          text = 'Terminated';
        }
        return (
          <Tag color={color} key={status}>
            {text}
          </Tag>
        );
      },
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
    {
      title: 'Action',
      key: 'action',
      render: (_, record: any) => (
        <Button
          type="primary"
          onClick={() => getSingleContractView(record.id!)}
          size="small"
        >
          View
        </Button>
      ),
    },
  ];

  const { data: contracts, isLoading } = useClientContracts(
    page,
    pageSize,
    customerId!,
    filters,
    sortBy,
    sortOrder
  );

  // const { data: contracts, isLoading } = useQuery(
  //   ['contracts', page, size, filters],
  //   () => ContractService.getContracts(page, size, filters)
  // );

  const handleSearch = (e: any) => {
    tableState.tableRefresh();
    const encodedValue = encodeURIComponent(e.trim());
    setFilters(`${searchField}=${encodedValue}`);
  };

  const handleChange = (pagination: any) => {
    tableState.handlePageChange(pagination);
  };

  const setSearchTerms = (value: string) => {
    setSearchFieldSub(value);
    if (searchField === 'status') {
      setFilters(`${searchField}=${value}`);
    } else {
      setFilters(``);
    }
  };

  useEffect(() => {
    if (searchField === 'status') {
      setSearchFieldSub('Select Field');
      setDisableSearch(true);
      setSearchValue('');
    } else {
      setSearchFieldSub('Select Field');
      setDisableSearch(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchField]);

  const setMainSearchTerms = (value: string) => {
    setSearchField(value);
    setSearchFieldSub('');
  };

  const selectBefore = (
    <Space.Compact>
      <Select
        variant="filled"
        defaultValue="Select Field"
        placeholder="Select Field"
        value={searchField}
        onChange={(e) => setMainSearchTerms(e)}
        style={{ width: 200, backgroundColor: '#fafafa' }}
        className="border-ncr-brand-light-teal text-center"
        getPopupContainer={(trigger) => trigger.parentElement}
        options={searchFields?.map((item) => ({
          label: item.value,
          value: item.id,
        }))}
      />
      {searchField === 'status' && (
        <>
          <Select
            defaultValue="Select Field"
            placeholder="Select Field"
            value={searchFieldSub}
            onChange={(e) => setSearchTerms(e)}
            style={{ width: 200, backgroundColor: '#fafafa' }}
            className="border-ncr-brand-light-teal text-center"
            getPopupContainer={(trigger) => trigger.parentElement}
            options={dropdownItems?.map((item) => ({
              label: item.value,
              value: item.id,
            }))}
          />
        </>
      )}
    </Space.Compact>
  );

  const clearFilters = () => {
    setSearchValue('');
    setFilters('');
    setSearchField('Select Field');
    setSearchFieldSub('Select Field');
    setDisableSearch(false);
    tableState.tableRefresh();
  };

  return (
    <div className="bg-white rounded-xl p-4">
      <Space.Compact className="w-full">
        {selectBefore}
        <Search
          placeholder="Search"
          value={searchValue}
          className={`${disableSearch ? 'disabled' : ''}`}
          enterButton="Search"
          onChange={(e) => setSearchValue(e.target.value)}
          size="large"
          prefix={
            searchField !== 'Select Field' && (
              <ClearFilter clearFilters={clearFilters} />
            )
          }
          onSearch={(e) => handleSearch(e)}
        />
      </Space.Compact>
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
      />
    </div>
  );
};

export default ClientContractsTable;
