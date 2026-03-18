/* eslint-disable react/no-unused-prop-types */
import React, { useEffect, useState } from 'react';

import { CloseCircleOutlined } from '@ant-design/icons/lib/icons';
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

import { useClient } from '../../../Context/ClientContextProvider';
import { useUserPreferences } from '../../../Context/UserPreferencesProvider';
import useAuth from '../../../hooks/useAuth';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { ContractType } from '../../../models/ContractType';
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

const ClientContractsTable: React.FC<tableDataProps> = ({
  tableData,
  searchFields,
  isCustomer,
}) => {
  const { id: customerId } = useClient();
  const [searchField, setSearchField] = useState('Select Field');
  const [searchFieldSub, setSearchFieldSub] = useState('Select Field');
  const [selectSearchTerms, setSelectSearchTerms] = useState<string>('');
  const { Search } = Input;
  const { Option } = Select;
  const { id: clientID } = useClient();
  const [disableSearch, setDisableSearch] = useState(false);
  const [searchValue, setSearchValue] = useState('');
  const { auth } = useAuth();
  const navigate = useNavigate();
  const axiosPrivate = useAxiosPrivate();
  const [dropdownItems, setDropdownItems] = useState([
    { id: 'ACTIVE', value: 'Active' },
    { id: 'EXPIRED', value: 'Expired' },
    { id: 'TERMINATED', value: 'Terminated' },
    { id: 'HOLD', value: 'Hold' },
  ]);

  const { pageSize: defaultPageSize, setPageSize: setDefaultPageSize } =
    useUserPreferences();
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(defaultPageSize);
  useEffect(() => {
    setPageSize(defaultPageSize);
  }, [defaultPageSize]);
  const [filters, setFilters] = useState('');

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
      title: (
        <div
          role="button"
          tabIndex={2}
          onClick={() => handleSort('autoUpdated')}
        >
          <TableCustomSorter
            title="Auto Updates"
            sortOrder={sortOrder}
            column="autoUpdated"
            sortBy={sortBy}
          />
        </div>
      ),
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
          tabIndex={3}
          onClick={() => handleSort('assetUpdated')}
        >
          <TableCustomSorter
            title="Asset Updated"
            sortOrder={sortOrder}
            column="assetUpdated"
            sortBy={sortBy}
          />
        </div>
      ),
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
      title: (
        <div
          role="button"
          tabIndex={4}
          onClick={() => handleSort('serviceUpdated')}
        >
          <TableCustomSorter
            title="Service Updated"
            sortOrder={sortOrder}
            column="serviceUpdated"
            sortBy={sortBy}
          />
        </div>
      ),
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
      title: (
        <div role="button" tabIndex={5} onClick={() => handleSort('status')}>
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
      title: (
        <div role="button" tabIndex={6} onClick={() => handleSort('updatedAt')}>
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
    queryKey: [
      'contracts',
      page,
      pageSize,
      filters,
      customerId,
      sortBy,
      sortOrder,
    ],
    queryFn: () =>
      axiosPrivate({
        method: 'GET',
        url: `/contracts?customerId=${customerId}${
          filters ? `&${filters}` : ''
        }`,
        params: {
          page,
          pageSize,
          sortBy,
          sortOrder,
        },
      }),
  });

  // const { data: contracts, isLoading } = useQuery(
  //   ['contracts', page, size, filters],
  //   () => ContractService.getContracts(page, size, filters)
  // );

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
      setSelectSearchTerms('');
      setDisableSearch(false);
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
          <Button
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
              setPageSize(defaultPageSize);
            }}
          >
            Clear Filter
            <CloseCircleOutlined />
          </Button>
        </>
      )}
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
        <Card title="Contracts" className="h-full">
          <div className="search-bar">
            <Search
              addonBefore={selectBefore}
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

export default ClientContractsTable;
