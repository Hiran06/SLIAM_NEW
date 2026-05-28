/* eslint-disable react/no-unused-prop-types */
import React, { useEffect, useRef, useState } from 'react';

import { Button, Row, Col, Card, Tag, Select, Input, Empty, Space } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import useAuth from '../../../hooks/useAuth';
import { useContracts } from '../../../hooks/queries/contract/useContracts';
import { useTableState } from '../../../hooks/useTableState';
import { ContractType } from '../../../models/ContractType';
import { CustomerType } from '../../../models/CustomerType';
import { convertDate } from '../../../utils/ConvertDate';
import ClearFilter from '../../ClearFilter';
import GenericTable, { sortableTitle } from '../../comman/GenericTable';

interface tableDataProps {
  tableData?: ContractType[];
  searchFields?: { id: string; value: string }[];
  isCustomer?: boolean;
}

const NCRContractsTable: React.FC<tableDataProps> = ({
  searchFields,
  isCustomer,
}) => {
  const contractsRef = useRef(null);
  const [searchField, setSearchField] = useState('Select Field');
  const [searchFieldSub, setSearchFieldSub] = useState('Select Field');
  const { Search } = Input;
  const { id: clientID } = useClient();
  const [searchValue, setSearchValue] = useState('');
  const { auth } = useAuth();
  const navigate = useNavigate();
  const dropdownItems = [
    { id: 'ACTIVE', value: 'Active' },
    { id: 'EXPIRED', value: 'Expired' },
    { id: 'TERMINATED', value: 'Terminated' },
    { id: 'HOLD', value: 'Hold' },
    { id: 'QA_HOLD', value: 'QA Hold' },
    { id: 'OTHER', value: 'Other' },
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
      title: 'Customer',
      dataIndex: 'customer',
      key: 'customer',
      render: (customer: CustomerType) => <span>{customer?.customerNbr}</span>,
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
      title: 'Service Contracts Updated',
      dataIndex: 'serviceUpdated',
      key: 'serviceUpdated',
      render: (_, record) => {
        const color = 'green';
        const text = 'No Updates';
        if (record.autoUpdated) {
          return (
            <Tag color="blue" key={record.id}>
              Service Contracts Updates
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

  const { data: contracts, isLoading } = useContracts(
    page,
    pageSize,
    filters,
    sortBy,
    sortOrder
  );

  const handleSearch = (e: any) => {
    const encodedValue = encodeURIComponent(e.trim());
    tableState.tableRefresh();
    setFilters(`${searchField}=${encodedValue}`);
  };

  const handleChange = (pagination: any) => {
    tableState.handlePageChange(pagination);
    //@ts-ignore
    contractsRef.current.scrollIntoView({ behavior: 'smooth' });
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
      setSearchValue('');
    } else {
      setSearchFieldSub('Select Field');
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
        style={{ width: 200 }}
        getPopupContainer={(trigger) => trigger.parentElement}
        options={searchFields?.map((item) => {
          return { value: item.id, label: item.value };
        })}
        className="border-ncr-brand-light-teal text-center"
      />
      {searchField === 'status' && (
        <>
          <Select
            variant="filled"
            defaultValue="Select Field"
            placeholder="Select Field"
            value={searchFieldSub}
            onChange={(e) => setSearchTerms(e)}
            style={{ width: 200 }}
            getPopupContainer={(trigger) => trigger.parentElement}
            options={dropdownItems?.map((item) => {
              return { value: item.id, label: item.value };
            })}
            className="border-ncr-brand-light-teal text-center"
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
    tableState.tableRefresh();
  };

  return (
    <div className="bg-white p-4 rounded-xl">
      <Space.Compact className="w-full">
        {selectBefore}
        <Search
          placeholder="Search"
          value={searchValue}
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
      />
    </div>
  );
};

export default NCRContractsTable;
