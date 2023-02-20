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
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import { AssetType } from '../../../models/AssetType';
import AssetsService from '../../../services/AssetsService';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

interface tableDataProps {
  tableData: AssetType[];
  columnParams?: ColumnsType<AssetType>;
}

const AssetTable: React.FC<tableDataProps> = ({ tableData, columnParams }) => {
  const [data, setData] = useState<AssetType[]>(tableData!);
  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();

  const getSingleContractView = (assetID: string) => {
    navigate(`/ncr/assets/${assetID}`);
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
    {
      title: 'Owner',
      dataIndex: 'owner',
      key: 'owner',
    },
    // {
    //   title: 'Geotag',
    //   dataIndex: 'geotag',
    //   key: 'geotag',
    // },
    {
      title: 'Is Retired',
      dataIndex: 'retired',
      key: 'retired',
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
    },
    {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      render: (text, { status }) => {
        let color = 'green';
        if (status === 'pending approval') {
          color = 'volcano';
        }
        if (status === 'service change') {
          color = 'yellow';
        }
        return (
          <Tag color={color} key={status}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Created At',
      dataIndex: 'createdAt',
      key: 'createdAt',
    },
    {
      title: 'Updated At',
      dataIndex: 'updatedAt',
      key: 'updatedAt',
    },
    {
      title: 'Active',
      dataIndex: 'active',
      key: 'active',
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
          <Button onClick={() => getSingleContractView(record.id!)}>
            View
          </Button>
        </Space>
      ),
    },
  ];

  const fetchAssetTableData = async () => {
    setLoading(true);
    try {
      const response = await AssetsService.getAssets();
      console.log(response);
      setData(response.data);
      setTableParams({
        ...tableParams,
        pagination: {
          ...tableParams.pagination,
          total: 10,
          // 200 is mock data, you should read it from server
          // total: data.totalCount,
        },
      });
      setLoading(false);
    } catch (error: any) {
      console.log(error);
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchAssetTableData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tableData]);
  return (
    <Row className="h-full">
      <Col span={24}>
        <Card title="Assets" className="h-full">
          <Table
            columns={columnParams || columns}
            rowKey={(record) => record.id!}
            dataSource={data}
            pagination={tableParams.pagination}
            loading={loading}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default AssetTable;
