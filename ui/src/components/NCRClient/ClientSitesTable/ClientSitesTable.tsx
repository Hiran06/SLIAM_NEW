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
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import AssetsService from '../../../APIServices/AssetsService';
import { SiteType } from '../../../models/SiteType';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  tableData: SiteType[];
  columnParams?: ColumnsType<SiteType>;
}

const ClientSitesTable: React.FC<tableDataProps> = ({
  tableData,
  columnParams,
}) => {
  const [data, setData] = useState<SiteType[]>(tableData!);
  const [loading, setLoading] = useState(false);
  const customerID: string = window.location.pathname.split('/').slice(-2)[0];

  const [dropdownItems, setDropdownItems] = useState([
    'Initialized',
    'Pending',
    'Agreed',
    'ToBeDeleted',
    'Accepted',
    'Rejected',
    'New',
    'Used',
    'Retired',
  ]);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();

  const getSingleSiteView = (siteID: string) => {
    navigate(`/ncr/customers/${customerID}/sites/${siteID}`);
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

    {
      title: 'Original Corp',
      dataIndex: 'originalCorp',
      key: 'originalCorp',
    },
    {
      title: 'Branch No.',
      dataIndex: 'branchNo',
      key: 'branchNo',
    },
    {
      title: 'Site Status',
      dataIndex: 'siteStatus',
      key: 'siteStatus',
      render: (text, { siteStatus, id }) => {
        let color = 'green';
        const retiredText = siteStatus ? 'Pending' : 'Active';
        if (siteStatus === 'Pending') {
          color = 'volcano';
        } else {
          color = 'green';
        }
        return (
          <Tag color={color} key={id}>
            {retiredText}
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
    {
      title: 'Address Line 2',
      dataIndex: 'addressLine2',
      key: 'addressLine2',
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
      title: 'Action',
      key: 'action',
      render: (_, record) => (
        <Space size="middle">
          <Button
            size="small"
            type="primary"
            onClick={() => getSingleSiteView(record.id!)}
          >
            View
          </Button>
        </Space>
      ),
    },
  ];

  const onChange: TableProps<SiteType>['onChange'] = (
    pagination,
    filters,
    sorter,
    extra
  ) => {
    console.log('params', pagination, filters, sorter, extra);
  };

  return (
    <Row>
      <Col span={24}>
        <Card title="Sites" className="h-full">
          <Table
            columns={columnParams || columns}
            rowKey={(record) => record.id!}
            dataSource={tableData}
            pagination={tableParams.pagination}
            loading={loading}
            onChange={onChange}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default ClientSitesTable;
