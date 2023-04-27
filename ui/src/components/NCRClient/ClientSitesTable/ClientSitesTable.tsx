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
}

const ClientSitesTable: React.FC<tableDataProps> = ({
  tableData,
  columnParams,
  searchFields,
  isCustomer,
  siteSelector,
  tableAction,
}) => {
  const [data, setData] = useState<SiteType[]>(tableData!);
  const [loading, setLoading] = useState(false);
  const [loadingTable, setLoadingTable] = useState(false);
  const { singleClient } = useClient();
  const [searchField, setSearchField] = useState('Select Field');
  const { Option } = Select;
  const { Search } = Input;
  const client = sessionStorage.getItem('customer');
  const axiosPrivate = useAxiosPrivate();
  const [dropdownItems, setDropdownItems] = useState([
    'ncrSiteId',
    'Name',
    'Status',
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
    // {
    //   title: 'Item Instance',
    //   dataIndex: 'itemInstance',
    //   key: 'itemInstance',
    //   render: (text) => <p>{text}</p>,
    // },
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

    // {
    //   title: 'Original Corp',
    //   dataIndex: 'originalCorp',
    //   key: 'originalCorp',
    // },
    {
      title: 'Branch No.',
      dataIndex: 'branchNo',
      key: 'branchNo',
    },
    {
      title: 'Site Status',
      key: 'siteStatus',
      dataIndex: 'siteStatus',
      filters: [
        ...dropdownItems.map((item) => ({
          text: item,
          value: item,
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
      title: 'Service Location Code',
      dataIndex: 'serviceLocationCode',
      key: 'serviceLocationCode',
    },
    {
      title: 'Address Line 1',
      dataIndex: 'addressLine1',
      key: 'addressLine1',
    },
    // {
    //   title: 'Address Line 2',
    //   dataIndex: 'addressLine2',
    //   key: 'addressLine2',
    // },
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

    // {
    //   title: 'Updated At',
    //   dataIndex: 'updatedAt',
    //   key: 'updatedAt',
    //   render: (time) => {
    //     const datetime = new Date(time);
    //     return datetime.toLocaleDateString();
    //   },
    //   sorter: (a, b) => convertDate(a.updatedAt!) - convertDate(b.updatedAt!),
    // },
    {
      title: 'Updated At',
      dataIndex: 'updatedAt',
      key: 'updatedAt',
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
                onClick={() => tableAction?.(record.id!)}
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
  const onSearch = async (value: string, pageParams: any) => {
    setLoadingTable(true);
    let apiPath: string;
    if (!siteSelector) {
      apiPath = `customerId=${singleClient?.id}&${searchField}=${value}`;
    } else {
      apiPath = `${searchField}=${value}`;
    }
    try {
      axiosPrivate({
        method: 'GET',
        url: `sites?${apiPath}`,
        params: {
          page: pageParams.current - 1,
          size: pageParams.pageSize,
        },
      }).then((response) => {
        setData(response.data);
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
    <Select
      defaultValue="Select Field"
      placeholder="Select Field"
      value={searchField}
      onChange={(e) => setSearchField(e)}
      style={{ width: 200 }}
    >
      {dropdownItems?.map((item) => {
        return (
          <Option key={item} value={item}>
            {item}
          </Option>
        );
      })}
    </Select>
  );

  const fetchSiteTableData = async (pageParams: any, filters?: any) => {
    try {
      axiosPrivate({
        method: 'GET',
        url: `sites`,
        params: {
          page: pageParams.current - 1,
          size: pageParams.pageSize,
        },
      }).then((response) => {
        setData(response.data);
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
              onSearch={(e) => onSearch(e, tableParams.pagination)}
            />
          </div>
          <br />
          <Table
            // scroll={{ x: 1300 }}
            columns={columnParams || columns}
            rowKey={(record) => record.id!}
            dataSource={data}
            loading={loading}
            onChange={handleTableChange}
            pagination={{
              defaultPageSize: 10,
              total: tableParams.pagination?.total,
              pageSizeOptions: ['10', '20', '50', '100'],
              showSizeChanger: true,
            }}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default ClientSitesTable;
