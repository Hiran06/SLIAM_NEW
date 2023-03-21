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

import AssetsService from '../../APIServices/AssetsService';
import { AssetType } from '../../models/AssetType';
import {
  assetMoveList,
  assetsList,
} from '../NCRClient/ClientAssets/SampleAssetData/SampleAssets';

interface ContractType {
  key: string;
  serialNumber: string;
  productID: string;
  address: string;
  owner: string;
  lastUpdate: string;
  status: string;
  attachedContract: string;
}
interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

const AssetTable = () => {
  const [data, setData] = useState<AssetType[]>();
  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();
  const fillInAssetData = () => {
    const assetTableInfo: ContractType[] = [];
    for (let i = 0; i < assetsList.length; i += 1) {
      const assetInfo: ContractType = {
        key: (i + 1).toString(),
        serialNumber: assetsList[i].serialNumber,
        productID: assetsList[i].productId,
        address: assetMoveList[i].currentCity,
        owner: assetsList[i].owner,
        lastUpdate: assetsList[i].updatedAt,
        status: assetsList[i].status,
        attachedContract: 'true',
      };
      assetTableInfo.push(assetInfo);
    }
    return assetTableInfo;
  };

  const getSingleContractView = (assetID: string) => {
    navigate(`/dashboard/assets/${assetID}`);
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
      render: (text, { contract, id }) => <span>{contract?.contractNbr}</span>,
    },
    {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      // eslint-disable-next-line @typescript-eslint/ban-ts-comment
      // @ts-ignore
      onFilter: (value: string, record) => record.status?.includes(value),
      render: (text, { status }) => {
        let color = 'green';
        if (status === 'Rejected') {
          color = 'volcano';
        }
        if (status === 'PendingApproval') {
          color = 'blue';
          text = 'Pending Approval';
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
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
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

  const fetchData = async () => {
    setLoading(true);
    try {
      const response = await AssetsService.getAssets();
      setData(response.data);
      setLoading(false);
      setTableParams({
        ...tableParams,
        pagination: {
          ...tableParams.pagination,
          total: 10,
          // 200 is mock data, you should read it from server
          // total: data.totalCount,
        },
      });
    } catch (error: any) {
      console.log(error);
    }
  };

  useEffect(() => {
    fetchData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
  return (
    <Row>
      <Col span={24}>
        <Card title="Assets" className="h-full">
          <Table
            columns={columns}
            rowKey={(record) => record.productId!}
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
