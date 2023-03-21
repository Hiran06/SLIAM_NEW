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
import { useClient } from '../../../Context/ClientContextProvider';
import { AssetType } from '../../../models/AssetType';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  tableData: AssetType[];
  columnParams?: ColumnsType<AssetType>;
  tableTitle?: string;
}

const AssetTable: React.FC<tableDataProps> = ({
  tableData,
  columnParams,
  tableTitle,
}) => {
  const { singleClient } = useClient();
  const [data, setData] = useState<AssetType[]>(tableData!);
  const [loading, setLoading] = useState(false);
  const [dropdownItems, setDropdownItems] = useState([
    'Initialized',
    'Active',
    'Pending Approval',
    'Issue',
  ]);
  const [retiredDropdownItems, setRetiredDropdownItems] = useState([
    'Retired',
    'Not Retired',
  ]);
  const [activeDropdownItems, setActiveDropdownItems] = useState([
    'Active',
    'Inactive',
  ]);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();

  const getSingleAssetView = (assetID: string) => {
    navigate(`/ncr/customers/${singleClient?.id}/assets/${assetID}`);
  };

  const convertDate = (d: string) => {
    const p = d.split('/');
    return +(p[2] + p[1] + p[0]);
  };

  const columns: ColumnsType<AssetType> = [
    // {
    //   title: 'Item Instance',
    //   dataIndex: 'itemInstance',
    //   key: 'itemInstance',
    //   render: (text) => <p>{text}</p>,
    // },
    {
      title: 'Product ID',
      dataIndex: 'productId',
      key: 'productId',
    },
    {
      title: 'Manufacturer',
      dataIndex: 'manufacturer',
      key: 'manufacturer',
    },

    {
      title: 'Serial Number',
      dataIndex: 'serialNbr',
      key: 'serialNbr',
    },
    // {
    //   title: 'Software Key Id',
    //   dataIndex: 'softwareKeyId',
    //   key: 'softwareKeyId',
    // },

    // {
    //   title: 'Geotag',
    //   dataIndex: 'geotag',
    //   key: 'geotag',
    // },
    {
      title: 'Is Retired',
      dataIndex: 'retired',
      key: 'retired',
      filters: [
        ...retiredDropdownItems.map((item) => ({
          text: item,
          value: item,
        })),
      ],
      filterMode: 'menu',
      // eslint-disable-next-line @typescript-eslint/ban-ts-comment
      // @ts-ignore
      onFilter: (value: string, record) =>
        value === 'Retired'
          ? record.retired === true
          : record.retired === false,
      render: (text, { retired, id }) => {
        let color = 'green';
        const retiredText = retired ? 'Retired' : 'Not Retired';
        if (retired === true) {
          color = 'volcano';
        }
        return (
          <Tag color={color} key={id}>
            {retiredText}
          </Tag>
        );
      },
    },
    {
      title: 'Contract',
      dataIndex: 'contract',
      key: 'contract',
      render: (text, { contract, id }) => <span>{contract?.contractNbr}</span>,
    },
    {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      filters: [
        ...dropdownItems.map((item) => ({
          text: item,
          value: item,
        })),
      ],
      filterMode: 'menu',
      // eslint-disable-next-line @typescript-eslint/ban-ts-comment
      // @ts-ignore
      onFilter: (value: string, record) => record.status.startsWith(value),
      render: (text, { status }) => {
        let color = 'green';
        if (status === 'Rejected') {
          color = 'volcano';
        }
        if (status === 'Pending') {
          color = 'yellow';
        }
        if (status === 'service change') {
          color = 'blue';
        }
        if (status === 'Initialized') {
          color = 'cyan';
        }
        return (
          <Tag color={color} key={status}>
            {text}
          </Tag>
        );
      },
    },
    // {
    //   title: 'Created At',
    //   dataIndex: 'createdAt',
    //   key: 'createdAt',
    //   render: (time) => {
    //     const datetime = new Date(time);
    //     return datetime.toLocaleDateString();
    //   },
    // },
    {
      title: 'Updated At',
      dataIndex: 'updatedAt',
      key: 'updatedAt',
      sortDirections: ['descend', 'ascend'],
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
      sorter: (a, b) => convertDate(a.updatedAt!) - convertDate(b.updatedAt!),
    },
    {
      title: 'Active',
      dataIndex: 'active',
      key: 'active',
      filters: [
        ...activeDropdownItems.map((item) => ({
          text: item,
          value: item,
        })),
      ],
      filterMode: 'menu',
      // eslint-disable-next-line @typescript-eslint/ban-ts-comment
      // @ts-ignore
      onFilter: (value: string, record) =>
        value === 'Active' ? record.active === true : record.active === false,
      render: (text, { active, id }) => {
        let color = 'green';
        const activeText = active ? 'Active' : 'Inactive';
        if (active === false) {
          color = 'volcano';
        }
        return (
          <Tag color={color} key={id}>
            {activeText}
          </Tag>
        );
      },
    },
    {
      title: 'Action',
      key: 'action',
      render: (_, record) => (
        <Space size="middle">
          <Button
            size="small"
            type="primary"
            onClick={() => getSingleAssetView(record.id!)}
          >
            View
          </Button>
        </Space>
      ),
    },
  ];

  const onChange: TableProps<AssetType>['onChange'] = (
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
        <Card title={tableTitle || 'Assets'} className="h-full">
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

export default AssetTable;
