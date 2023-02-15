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

import AssetsService from '../../../services/AssetsService';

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
  const [data, setData] = useState<ContractType[]>();
  const [loading, setLoading] = useState(false);
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const navigate = useNavigate();
  // const fillInAssetData = () => {
  //   const assetTableInfo: ContractType[] = [];
  //   for (let i = 0; i < assetsList.length; i += 1) {
  //     const assetInfo: ContractType = {
  //       key: (i + 1).toString(),
  //       serialNumber: assetsList[i].serialNumber,
  //       productID: assetsList[i].productId,
  //       address: assetMoveList[i].currentCity,
  //       owner: assetsList[i].owner,
  //       lastUpdate: assetsList[i].updatedAt,
  //       status: assetsList[i].status,
  //       attachedContract: 'true',
  //     };
  //     assetTableInfo.push(assetInfo);
  //   }
  //   return assetTableInfo;
  // };

  const getSingleContractView = (assetID: string) => {
    navigate(`/ncr/assets/${assetID}`);
  };

  const columns: ColumnsType<ContractType> = [
    {
      title: 'Serial Number',
      dataIndex: 'serialNumber',
      key: 'serialNumber',
      render: (text) => <p>{text}</p>,
    },
    {
      title: 'Product ID',
      dataIndex: 'productID',
      key: 'productID',
    },
    {
      title: 'Address',
      dataIndex: 'address',
      key: 'address',
    },

    {
      title: 'Owner',
      dataIndex: 'owner',
      key: 'owner',
    },
    {
      title: 'Last Update',
      dataIndex: 'lastUpdate',
      key: 'lastUpdate',
    },
    {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      render: (_, { status }) => {
        let color = 'green';
        if (status === 'pending approval') {
          color = 'volcano';
        }
        if (status === 'service change') {
          color = 'yellow';
        }
        return (
          <Tag color={color} key={status}>
            {status.toUpperCase()}
          </Tag>
        );
      },
    },
    {
      title: 'Attached Contract',
      key: 'attachedContract',
      dataIndex: 'attachedContract',
      render: (_, { attachedContract }) => {
        let color = 'green';
        if (attachedContract === 'false') {
          color = 'volcano';
        }
        return (
          <Tag color={color} key={attachedContract}>
            {attachedContract.toString().toUpperCase()}
          </Tag>
        );
      },
    },
    {
      title: 'Action',
      key: 'action',
      render: (_, record) => (
        <Space size="middle">
          <Button onClick={() => getSingleContractView(record.serialNumber)}>
            View
          </Button>
        </Space>
      ),
    },
  ];

  const fetchAssetTableData = async () => {
    try {
      const response = await AssetsService.getAssets();
      console.log(response, 'reponse');
    } catch (error: any) {
      console.log(error);
    }

    // setLoading(true);
    // setTimeout(() => {
    //   setData(fillInAssetData());
    //   setLoading(false);
    //   setTableParams({
    //     ...tableParams,
    //     pagination: {
    //       ...tableParams.pagination,
    //       total: 10,
    //       // 200 is mock data, you should read it from server
    //       // total: data.totalCount,
    //     },
    //   });
    // }, 1000);
  };

  useEffect(() => {
    fetchAssetTableData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
  return (
    <Row className="h-full">
      <Col span={24}>
        <Card title="Assets" className="h-full">
          <Table
            columns={columns}
            rowKey={(record) => record.key}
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
