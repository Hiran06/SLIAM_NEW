/* eslint-disable react/no-unused-prop-types */
import React, { useEffect, useState } from 'react';

import { useQuery } from '@tanstack/react-query';
import {
  Button,
  Row,
  Col,
  Card,
  Table,
  TablePaginationConfig,
  Tag,
  Select,
  Input,
  Empty,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import ContractService from '../../../APIServices/ContractService';
import { useClient } from '../../../Context/ClientContextProvider';
import { useUserPreferences } from '../../../Context/UserPreferencesProvider';
import useAuth from '../../../hooks/useAuth';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { ContractType } from '../../../models/ContractType';
import { CustomerType } from '../../../models/CustomerType';
import { convertDate } from '../../../utils/ConvertDate';
import ClearFilter from '../../ClearFilter';
import TableCustomSorter from '../../comman/TableCustomSorter';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  tableData?: ContractType[];
  searchFields?: { id: string; value: string }[];
  isCustomer?: boolean;
}

const NCRContractsTable: React.FC<tableDataProps> = ({
  tableData,
  searchFields,
  isCustomer,
}) => {
  const [searchField, setSearchField] = useState('Select Field');
  const [searchFieldSub, setSearchFieldSub] = useState('Select Field');
  const [selectSearchTerms, setSelectSearchTerms] = useState<string>('');
  const { Search } = Input;
  const { Option } = Select;
  const { id: clientID } = useClient();
  const [searchValue, setSearchValue] = useState('');
  const { auth } = useAuth();
  const navigate = useNavigate();
  const axiosPrivate = useAxiosPrivate();
  const [dropdownItems, setDropdownItems] = useState([
    { id: 'ACTIVE', value: 'Active' },
    { id: 'EXPIRED', value: 'Expired' },
    { id: 'TERMINATED', value: 'Terminated' },
    { id: 'HOLD', value: 'Hold' },
    { id: 'QA_HOLD', value: 'QA Hold' },
    { id: 'OTHER', value: 'Other' },
  ]);

  const { pageSize: defaultPageSize, setPageSize: setDefaultPageSize } =
    useUserPreferences();
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(defaultPageSize);
  useEffect(() => {
    setPageSize(defaultPageSize);
  }, [defaultPageSize]);
  const [filters, setFilters] = useState('');

  // sorting state
  const [sortBy, setSortBy] = useState<string>('');
  const [sortOrder, setSortOrder] = useState<string>('');

  const getSingleContractView = (contractID: string, customerID: string) => {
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

  const columns: ColumnsType<ContractType> = [
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('contractNbr')}
        >
          <TableCustomSorter
            title="Contract Number"
            sortOrder={sortOrder}
            column="contractNbr"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'contractNbr',
      key: 'contractNbr',
      render: (text) => <p>{text}</p>,
    },
    {
      title: (
        <div
          role="button"
          tabIndex={1}
          onClick={() => handleSort('contractModifier')}
        >
          <TableCustomSorter
            title="Contract Modifier"
            sortOrder={sortOrder}
            column="contractModifier"
            sortBy={sortBy}
          />
        </div>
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
              onClick={() => getSingleContractView(record.id!, clientID!)}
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
      title: (
        <div
          role="button"
          tabIndex={2}
          onClick={() => handleSort('customerNbr')}
        >
          <TableCustomSorter
            title="Customer"
            sortOrder={sortOrder}
            column="customerNbr"
            sortBy={sortBy}
          />
        </div>
      ),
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
      title: (
        <div role="button" tabIndex={3} onClick={() => handleSort('status')}>
          <TableCustomSorter
            title="Status"
            sortOrder={sortOrder}
            column="status"
            sortBy={sortBy}
          />
        </div>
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
      title: (
        <div role="button" tabIndex={4} onClick={() => handleSort('updatedAt')}>
          <TableCustomSorter
            title="Last Updated"
            sortOrder={sortOrder}
            column="updatedAt"
            sortBy={sortBy}
          />
        </div>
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
          onClick={() => getSingleContractView(record.id!, clientID!)}
          size="small"
        >
          View
        </Button>
      ),
    },
  ];

  const { data: contracts, isLoading } = useQuery({
    queryKey: ['contracts', page, pageSize, filters, sortBy, sortOrder],
    queryFn: () =>
      ContractService.getContracts(page, pageSize, filters, sortBy, sortOrder),
  });

  const handleSearch = (e: any) => {
    const encodedValue = encodeURIComponent(e.trim());
    setPage(0);
    setPageSize(defaultPageSize);
    setFilters(`${searchField}=${encodedValue}`);
  };

  const handleChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
    if (pagination.pageSize !== pageSize) {
      setDefaultPageSize(pagination.pageSize);
    }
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
      setSelectSearchTerms('');
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchField]);

  const setMainSearchTerms = (value: string) => {
    setSearchField(value);
    setSelectSearchTerms(value);
    setSearchFieldSub('');
  };

  const selectBefore = (
    <div>
      <Select
        defaultValue="Select Field"
        placeholder="Select Field"
        value={searchField}
        onChange={(e) => setMainSearchTerms(e)}
        style={{ width: 200 }}
        getPopupContainer={(trigger) => trigger.parentElement}
      >
        {searchFields?.map((item) => {
          return (
            <Option key={item.id} value={item.id}>
              {item.value}
            </Option>
          );
        })}
      </Select>
      {searchField === 'status' && (
        <>
          <Select
            defaultValue="Select Field"
            placeholder="Select Field"
            value={searchFieldSub}
            onChange={(e) => setSearchTerms(e)}
            style={{ width: 200 }}
            getPopupContainer={(trigger) => trigger.parentElement}
          >
            {dropdownItems?.map((item) => {
              return (
                <Option key={item.id} value={item.id}>
                  {item.value}
                </Option>
              );
            })}
          </Select>
          {/* <Button
            type="primary"
            size="small"
            className="clear-button"
            onClick={() => {
              setSearchValue('');
              setFilters('');
              setSearchField('Select Field');
              setSearchFieldSub('Select Field');
              setDisableSearch(false);
              setPage(0);
              setSize(10);
            }}
          >
            Clear Filter
            <CloseCircleOutlined />
          </Button> */}
        </>
      )}
    </div>
  );

  const clearFilters = () => {
    setSearchValue('');
    setFilters('');
    setSearchField('Select Field');
    setSearchFieldSub('Select Field');
    setPage(0);
    setPageSize(defaultPageSize);
  };

  return (
    <Row className="h-full">
      <Col span={24}>
        <Card title="Contracts" className="h-full">
          <div className="search-bar">
            <Search
              addonBefore={selectBefore}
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
          </div>
          <Table
            rowHoverable={false}
            columns={columns}
            rowKey={(record) => record.id!}
            dataSource={contracts?.data}
            loading={isLoading}
            onChange={handleChange}
            locale={{
              emptyText: <Empty description="No contracts" />,
            }}
            className="mt-8"
            pagination={{
              defaultPageSize,
              current: page + 1,
              pageSize,
              total: Number(contracts?.headers['x-total-count']),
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

export default NCRContractsTable;
