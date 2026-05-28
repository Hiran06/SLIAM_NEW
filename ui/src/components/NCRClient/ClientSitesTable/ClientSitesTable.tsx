import React, { useState } from 'react';

import { useQuery } from '@tanstack/react-query';
import { Button, Row, Col, Card, Space, Select, Input, Empty } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import SiteService from '../../../APIServices/SiteService';
import { useClient } from '../../../Context/ClientContextProvider';
import { useTableState } from '../../../hooks/useTableState';
import { SiteType } from '../../../models/SiteType';
import ClearFilter from '../../ClearFilter';
import GenericTable, { sortableTitle } from '../../comman/GenericTable';

import { convertDate } from '../../../utils/ConvertDate';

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
  const { Search } = Input;
  const { id: customerId } = useClient();
  const dropdownItems = [
    { id: 'ncrSiteId', value: 'NCR Site ID' },
    { id: 'branchNo', value: 'Branch Number' },
  ];
  const tableState = useTableState();
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;

  const [filters, setFilters] = useState('');
  const navigate = useNavigate();
  const [searchValue, setSearchValue] = useState('');
  const getSingleSiteView = (siteID: string) => {
    navigate(`${siteID}`);
  };

  const columns: ColumnsType<SiteType> = [
    {
      title: sortableTitle(
        'NCR Site ID',
        'ncrSiteId',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'ncrSiteId',
      key: 'ncrSiteId',
    },
    {
      title: sortableTitle(
        'Name',
        'name',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'name',
      key: 'name',
    },
    {
      title: sortableTitle(
        'Branch No.',
        'branchNo',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'branchNo',
      key: 'branchNo',
    },

    {
      title: sortableTitle(
        'Address Line 1',
        'addressLine1',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'addressLine1',
      key: 'addressLine1',
    },
    {
      title: sortableTitle(
        'City',
        'city',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'city',
      key: 'city',
    },
    {
      title: sortableTitle(
        'State',
        'state',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'state',
      key: 'state',
    },
    {
      title: 'Geotag Coordinates',
      dataIndex: 'geotag',
      key: 'geotag',
      render: (record) => {
        return record[0] && record[1] ? record[0].concat(', ', record[1]) : '-';
      },
    },
    {
      title: sortableTitle(
        'Updated At',
        'updatedAt',
        sortBy,
        sortOrder,
        tableState.handleSort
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
    tableState.tableRefresh();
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
    tableState.handlePageChange(pagination);
  };

  const selectBefore = (
    <Select
      variant="filled"
      defaultValue="Select Field"
      placeholder="Select Field"
      value={searchField}
      onChange={(e) => setSearchField(e)}
      style={{ width: 200, backgroundColor: '#fafafa' }}
      className="border-ncr-brand-light-teal text-center"
      getPopupContainer={(trigger) => trigger.parentElement}
      options={dropdownItems?.map((item: any) => ({
        value: item.id,
        label: item.value,
      }))}
    />
  );

  const clearFilters = () => {
    setSearchField('Select Field');
    setSearchValue('');
    setFilters('');
    tableState.tableRefresh();
  };

  return (
    <div className="bg-white rounded-xl p-4">
      <Space.Compact className="w-full">
        {selectBefore}
        <Search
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
      </Space.Compact>
      <GenericTable<SiteType>
        columns={columnParams || columns}
        rowKey={(record) => record.id!}
        dataSource={clientSites?.data}
        totalCount={Number(clientSites?.headers['x-total-count'])}
        loading={isLoading}
        page={page}
        pageSize={pageSize}
        defaultPageSize={defaultPageSize}
        onPageChange={handleChange}
        sortBy={sortBy}
        sortOrder={sortOrder}
        onSort={tableState.handleSort}
        locale={{
          emptyText: <Empty description="No sites" />,
        }}
        className="mt-8"
      />
    </div>
  );
};

export default ClientSitesTable;
