/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
/* eslint-disable no-nested-ternary */
import React, { useEffect, useState } from 'react';

import {
  Button,
  Row,
  Col,
  Card,
  Space,
  Table,
  TablePaginationConfig,
  Tag,
  TableProps,
  Select,
  Input,
  Empty,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { SiteType } from '../../../models/SiteType';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  tableData?: SiteType[];
  columnParams?: ColumnsType<SiteType>;
  searchFields?: { id: string; value: string }[];
  isCustomer?: boolean;
  tableAction?: (site: string) => void;
  siteSelector?: boolean;
  customerId?: string;
}

const ClientSitesTable: React.FC<tableDataProps> = ({
  tableData,
  columnParams,
  searchFields,
  isCustomer,
  siteSelector,
  tableAction,
  customerId,
}) => {
  const [data, setData] = useState<SiteType[]>(tableData!);
  const [loadingTable, setLoadingTable] = useState(false);
  const { singleClient } = useClient();
  const [searchField, setSearchField] = useState('Select Field');
  const { Option } = Select;
  const { Search } = Input;
  const client = sessionStorage.getItem('customer');
  const axiosPrivate = useAxiosPrivate();
  const [dropdownItems, setDropdownItems] = useState([
    { id: 'ncrSiteId', value: 'NCR Site ID' },
    { id: 'name', value: 'Name' },
    { id: 'siteStatus', value: 'Site Status' },
  ]);
  const [siteStatusDropdown, setSiteStatusDropdown] = useState([
    { id: 'Verified', value: 'Verified' },
    { id: 'UnVerified', value: 'UnVerified' },
    { id: 'Location Mismatch', value: 'LocationMismatch' },
  ]);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();

  const getSingleSiteView = (siteID: string) => {
    navigate(`${siteID}`);
  };

  const convertDate = (d: string) => {
    const p = d.split('/');
    return +(p[2] + p[1] + p[0]);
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
      responsive: ['lg'],
    },
    {
      title: 'Site Status',
      key: 'siteStatus',
      dataIndex: 'siteStatus',
      filters: [
        ...siteStatusDropdown.map((item: any) => ({
          text: item.id,
          value: item.value,
        })),
      ],
      filterMode: 'menu',
      // eslint-disable-next-line @typescript-eslint/ban-ts-comment
      // @ts-ignore
      onFilter: (value: string, record) => record.siteStatus.startsWith(value),
      render: (text, { siteStatus }) => {
        let color = 'green';
        if (siteStatus === 'LocationMismatch') {
          color = 'volcano';
          text = 'LOCATION MISMATCH';
        }
        if (siteStatus === 'UnVerified') {
          color = 'volcano';
          text = 'UNVERIFIED';
        }
        if (siteStatus === 'Verified') {
          color = 'green';
          text = 'VERIFIED';
        }
        return (
          <Tag color={color} key={siteStatus}>
            {text}
          </Tag>
        );
      },
    },

    {
      title: 'Address Line 1',
      dataIndex: 'addressLine1',
      key: 'addressLine1',
      responsive: ['lg'],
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
      responsive: ['lg'],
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
      responsive: ['lg'],
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
      sorter: (a, b) => convertDate(a.updatedAt!) - convertDate(b.updatedAt!),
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
  const onSearch = async (value: string, pageParams: TablePaginationConfig) => {
    setLoadingTable(true);
    let apiPath: string;
    const encodedValue = encodeURIComponent(value.trim());
    if (!siteSelector) {
      apiPath = `customerId=${client}&${searchField}=${encodedValue}`;
    } else {
      apiPath = `${searchField}=${encodedValue}`;
    }
    try {
      axiosPrivate({
        method: 'GET',
        url: `sites?${apiPath}`,
        params: {
          page: pageParams.current! - 1,
          size: pageParams.pageSize,
        },
      }).then((response) => {
        setData(response.data);
        setLoadingTable(false);
        setTableParams({
          pagination: {
            current: pageParams.current,
            pageSize: pageParams.pageSize,
            total: Number(response.headers['x-total-count']),
          },
        });
      });
    } catch (error: any) {
      console.log(error);
      setData([]);
      setLoadingTable(false);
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

  const fetchSiteTableData = async (pageParams: any, filters?: any) => {
    setLoadingTable(true);
    try {
      axiosPrivate({
        method: 'GET',
        url: `sites?customerId=${customerId}`,
        params: {
          filters,
          page: pageParams.current - 1,
          size: pageParams.pageSize,
        },
      }).then((response) => {
        setData(response.data);
        setLoadingTable(false);
        setTableParams({
          pagination: {
            current: pageParams.current,
            pageSize: pageParams.pageSize,
            total: Number(response.headers['x-total-count']),
          },
        });
      });
    } catch (error: any) {
      setLoadingTable(false);
      console.log(error);
    }
  };

  useEffect(() => {
    fetchSiteTableData(tableParams.pagination);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleTableChange = (pagination: any) => {
    fetchSiteTableData({
      current: pagination.current,
      pageSize: pagination.pageSize,
    });
  };

  return (
    <Row>
      <Col span={24}>
        <Card title="Sites" className="h-full">
          <div className="search-bar">
            <Search
              addonBefore={selectBefore}
              placeholder="Search"
              enterButton="Search"
              size="large"
              allowClear
              onSearch={(e) => onSearch(e, tableParams.pagination!)}
            />
          </div>
          <br />
          <Table
            columns={columnParams || columns}
            rowKey={(record) => record.id!}
            dataSource={data}
            loading={loadingTable}
            onChange={handleTableChange}
            locale={{
              emptyText: <Empty description="No sites" />,
            }}
            pagination={{
              defaultPageSize: 10,
              total: tableParams.pagination?.total,
              pageSizeOptions: ['10', '20', '50', '100'],
              showSizeChanger: true,
              hideOnSinglePage:
                Number(tableParams.pagination?.total) <=
                tableParams.pagination?.pageSize!,
            }}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default ClientSitesTable;
