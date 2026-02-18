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
  const [size, setSize] = useState(defaultPageSize);
  useEffect(() => {
    setSize(defaultPageSize);
  }, [defaultPageSize]);
  const [filters, setFilters] = useState('');
  const navigate = useNavigate();
  const [searchValue, setSearchValue] = useState('');
  const getSingleSiteView = (siteID: string) => {
    navigate(`${siteID}`);
  };

  const columns: ColumnsType<SiteType> = [
    {
      title: 'NCR Site ID',
      dataIndex: 'ncrSiteId',
      key: 'ncrSiteId',
    },
    {
      title: 'Name',
      dataIndex: 'name',
      key: 'name',
    },
    {
      title: 'Branch No.',
      dataIndex: 'branchNo',
      key: 'branchNo',
    },

    {
      title: 'Address Line 1',
      dataIndex: 'addressLine1',
      key: 'addressLine1',
    },
    {
      title: 'City',
      dataIndex: 'city',
      key: 'city',
    },
    {
      title: 'State',
      dataIndex: 'state',
      key: 'state',
    },
    {
      title: 'Geotag Coordinates',
      dataIndex: 'geotag',
      key: 'geotag',
      render: (record) => {
        return record[0].concat(', ', record[1]);
      },
    },
    {
      title: 'Updated At',
      dataIndex: 'updatedAt',
      key: 'updatedAt',
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
    },
    {
      title: 'View',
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
    setSize(10);
    setFilters(`${searchField}=${encodedValue}`);
  };

  const { data: clientSites, isLoading } = useQuery({
    queryKey: ['client-sites', page, size, filters, customerId],
    queryFn: () => SiteService.getSites(page, size, filters, customerId!),
  });

  const handleChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setSize(pagination.pageSize);
    if (pagination.pageSize !== size) {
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
              pageSize: size,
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
