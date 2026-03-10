/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
/* eslint-disable no-nested-ternary */
import React, { useEffect, useState } from 'react';

import { useQuery } from '@tanstack/react-query';
import {
  Button,
  Row,
  Col,
  Card,
  Space,
  Table,
  TablePaginationConfig,
  Select,
  Input,
  Empty,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import SiteService from '../../../APIServices/SiteService';
import { useClient } from '../../../Context/ClientContextProvider';
import { useUserPreferences } from '../../../Context/UserPreferencesProvider';
import { SiteType } from '../../../models/SiteType';
import ClearFilter from '../../ClearFilter';
import TableCustomSorter from '../../comman/TableCustomSorter';

import { convertDate } from '../../../utils/ConvertDate';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  columnParams?: ColumnsType<SiteType>;
  tableAction?: (site: string) => void;
  siteSelector?: boolean;
}

const ClientSitesTable: React.FC<tableDataProps> = ({
  columnParams,
  siteSelector,
  tableAction,
}) => {
  const [searchField, setSearchField] = useState('Select Field');
  const { Option } = Select;
  const { Search } = Input;
  const { id: customerId } = useClient();
  const dropdownItems = [
    { id: 'ncrSiteId', value: 'NCR Site ID' },
    { id: 'branchNo', value: 'Branch Number' },
  ];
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
  const navigate = useNavigate();
  const [searchValue, setSearchValue] = useState('');
  const getSingleSiteView = (siteID: string) => {
    navigate(`${siteID}`);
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

  const columns: ColumnsType<SiteType> = [
    {
      title: (
        <div role="button" tabIndex={0} onClick={() => handleSort('ncrSiteId')}>
          <TableCustomSorter
            title="NCR Site ID"
            sortOrder={sortOrder}
            column="ncrSiteId"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'ncrSiteId',
      key: 'ncrSiteId',
    },
    {
      title: (
        <div role="button" tabIndex={1} onClick={() => handleSort('name')}>
          <TableCustomSorter
            title="Name"
            sortOrder={sortOrder}
            column="name"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'name',
      key: 'name',
    },
    {
      title: (
        <div role="button" tabIndex={2} onClick={() => handleSort('branchNo')}>
          <TableCustomSorter
            title="Branch No."
            sortOrder={sortOrder}
            column="branchNo"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'branchNo',
      key: 'branchNo',
    },

    {
      title: (
        <div
          role="button"
          tabIndex={3}
          onClick={() => handleSort('addressLine1')}
        >
          <TableCustomSorter
            title="Address Line 1"
            sortOrder={sortOrder}
            column="addressLine1"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'addressLine1',
      key: 'addressLine1',
    },
    {
      title: (
        <div role="button" tabIndex={4} onClick={() => handleSort('city')}>
          <TableCustomSorter
            title="City"
            sortOrder={sortOrder}
            column="city"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'city',
      key: 'city',
    },
    {
      title: (
        <div role="button" tabIndex={5} onClick={() => handleSort('state')}>
          <TableCustomSorter
            title="State"
            sortOrder={sortOrder}
            column="state"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'state',
      key: 'state',
    },
    {
      title: (
        <div role="button" tabIndex={6} onClick={() => handleSort('geotag')}>
          <TableCustomSorter
            title="Geotag Coordinates"
            sortOrder={sortOrder}
            column="geotag"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'geotag',
      key: 'geotag',
      render: (record) => {
        return record[0].concat(', ', record[1]);
      },
    },
    {
      title: (
        <div role="button" tabIndex={7} onClick={() => handleSort('updatedAt')}>
          <TableCustomSorter
            title="Updated At"
            sortOrder={sortOrder}
            column="updatedAt"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'updatedAt',
      key: 'updatedAt',
      render: (time) => {
        //const datetime = new Date(time);
        return convertDate(time);
      },
    },
    {
      title: 'Action',
      key: 'view',
      fixed: 'right',
      render: (_, record) => {
        if (siteSelector) {
          return (
            <Space size="middle">
              <Button
                size="small"
                type="primary"
                onClick={() => tableAction!(record.id!)}
              >
                Select
              </Button>
            </Space>
          );
        }
        return (
          <Space size="middle">
            <Button
              size="small"
              type="primary"
              onClick={() => getSingleSiteView(record.id!)}
            >
              View
            </Button>
          </Space>
        );
      },
    },
  ];

  const handleSearch = (e: any) => {
    const encodedValue = encodeURIComponent(e.trim());
    setPage(0);
    setPageSize(defaultPageSize);
    setFilters(`${searchField}=${encodedValue}`);
  };

  const { data: clientSites, isLoading } = useQuery({
    queryKey: [
      'client-sites',
      page,
      pageSize,
      filters,
      customerId,
      sortBy,
      sortOrder,
    ],
    queryFn: () =>
      SiteService.getSites(
        page,
        pageSize,
        filters,
        customerId!,
        sortBy,
        sortOrder
      ),
  });

  const handleChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
    if (pagination.pageSize !== pageSize) {
      setDefaultPageSize(pagination.pageSize);
    }
  };

  const selectBefore = (
    <div>
      <Select
        defaultValue="Select Field"
        placeholder="Select Field"
        value={searchField}
        onChange={(e) => setSearchField(e)}
        style={{ width: 200 }}
        getPopupContainer={(trigger) => trigger.parentElement}
      >
        {dropdownItems?.map((item: any) => {
          return (
            <Option key={item.id} value={item.id}>
              {item.value}
            </Option>
          );
        })}
      </Select>
    </div>
  );

  const clearFilters = () => {
    setSearchField('Select Field');
    setSearchValue('');
    setFilters('');
    setPage(0);
    setPageSize(defaultPageSize);
  };

  if (isLoading) {
    return <Empty description="Loading sites..." />;
  }

  return (
    <Row>
      <Col span={24}>
        <Card title="Sites" className="h-full">
          <div className="search-bar">
            <Search
              addonBefore={selectBefore}
              placeholder="Search"
              enterButton="Search"
              value={searchValue}
              size="large"
              prefix={
                searchField !== 'Select Field' && (
                  <ClearFilter clearFilters={clearFilters} />
                )
              }
              onChange={(e) => setSearchValue(e.target.value)}
              onSearch={(e) => handleSearch(e)}
            />
          </div>
          <Table
            rowHoverable={false}
            columns={columnParams || columns}
            rowKey={(record) => record.id!}
            dataSource={clientSites?.data}
            loading={isLoading}
            onChange={handleChange}
            locale={{
              emptyText: <Empty description="No sites" />,
            }}
            className="mt-8"
            pagination={{
              defaultPageSize,
              current: page + 1,
              pageSize: pageSize,
              total: Number(clientSites?.headers['x-total-count']),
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

export default ClientSitesTable;
