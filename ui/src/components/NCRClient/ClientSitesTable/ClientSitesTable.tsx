import React, { useEffect } from 'react';

import { useQuery } from '@tanstack/react-query';
import { Button, Space, Empty } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import SiteService from '../../../APIServices/SiteService';
import { useClient } from '../../../Context/ClientContextProvider';
import { useTableState } from '../../../hooks/useTableState';
import { SiteType } from '../../../models/SiteType';
import GenericTable, { sortableTitle } from '../../comman/GenericTable';

import { convertDate } from '../../../utils/ConvertDate';
import { useMultipleFilters } from '../../../hooks/useMultipleFilters';
import TableClientSitesColFilters from './TableClientSitesColFilters';
import { filterMapSites } from './ClientSitesFilterNameConstants';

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
  const { id: customerId } = useClient();
  const tableState = useTableState();
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;

  const navigate = useNavigate();
  const getSingleSiteView = (siteID: string) => {
    navigate(`${siteID}`);
  };

  const {
    multipleFilters,
    setMultipleFilters,
    handleClearAll,
    handleClearSingleFilter,
  } = useMultipleFilters();

  const columns: ColumnsType<SiteType> = [
    {
      title: sortableTitle(
        'NCR Site ID',
        'ncrSiteId',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      filterDropdown: (props) =>
        TableClientSitesColFilters(
          props,
          'ncrSiteId',
          'NCR Site ID',
          setMultipleFilters,
          multipleFilters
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
      filterDropdown: (props) =>
        TableClientSitesColFilters(
          props,
          'branchNo',
          'Branch Number',
          setMultipleFilters,
          multipleFilters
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

  const { data: clientSites, isLoading } = useQuery({
    queryKey: [
      'client-sites',
      page,
      pageSize,
      multipleFilters,
      customerId,
      sortBy,
      sortOrder,
    ],
    queryFn: () =>
      SiteService.getSites(
        page,
        pageSize,
        multipleFilters,
        customerId!,
        sortBy,
        sortOrder
      ),
  });

  const handleChange = (pagination: any) => {
    tableState.handlePageChange(pagination);
  };

  useEffect(() => {
    tableState.tableRefresh();
  }, [multipleFilters]);

  return (
    <div className="bg-white rounded-xl p-4">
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
        filterChips={{
          multipleFilters,
          onClearFilter: handleClearSingleFilter,
          onClearAll: handleClearAll,
          formatLabel: (key) => filterMapSites.get(key),
        }}
      />
    </div>
  );
};

export default ClientSitesTable;
