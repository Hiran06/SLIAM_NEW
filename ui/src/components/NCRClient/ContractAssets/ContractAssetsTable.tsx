import React, { useState } from 'react';

import { ExclamationCircleOutlined } from '@ant-design/icons/lib/icons';
import { Button, Row, Col, Space, Tag, Modal, Empty } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import useAuth from '../../../hooks/useAuth';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { useTableState } from '../../../hooks/useTableState';
import { AssetType } from '../../../models/AssetType';
import AssetActions from '../../AssetActions/AssetActions';
import GenericTable from '../../comman/GenericTable';

interface tableDataProps {
  columnParams?: ColumnsType<AssetType>;
  tableTitle?: string;
  isCustomer?: boolean;
  searchFields?: { id: string; value: string }[];
  tableFilter?: string;
  tableData?: AssetType[];
  viewCustomer?: boolean;
}

const AssetTable: React.FC<tableDataProps> = ({
  columnParams,
  isCustomer,
  tableData,
}) => {
  const { auth } = useAuth();
  const [openActionModal, setOpenActionModal] = useState(false);
  const [actionAssetID, setActionAssetID] = useState({
    AssetId: '',
    customerId: '',
  });
  const { id: clientID } = useClient();
  const axiosPrivate = useAxiosPrivate();
  const navigate = useNavigate();
  const [singleAsset, setSingleAsset] = useState<AssetType>({} as AssetType);

  const tableState = useTableState();
  const { pageSize, defaultPageSize, sortBy, sortOrder } = tableState;

  const getAssetActions = async (ID: string, customerID: string) => {
    axiosPrivate({
      method: 'GET',
      url: `/assets/${ID}`,
    })
      .then((response) => {
        setSingleAsset(response.data);
      })
      .catch((error) => {
        console.log(error);
      });
    setActionAssetID({ AssetId: ID, customerId: customerID });
    setOpenActionModal(true);
  };

  const getSingleAssetView = (id: string) => {
    if (
      isCustomer &&
      (auth.roles.includes('ncr-admin') || auth.roles.includes('ncr-user'))
    ) {
      navigate(`/ncr/customers/${clientID}/assets/${id}`);
    } else if (
      auth.roles.includes('ncr-admin') ||
      auth.roles.includes('ncr-user')
    ) {
      navigate(`/ncr/assets/${id}`);
    } else if (auth.roles.includes('ncr-client')) {
      navigate(`/dashboard/assets/${id}`);
    }
  };

  const columns: ColumnsType<AssetType> = [
    {
      title: `Action`,
      key: 'autoUpdated',
      dataIndex: 'autoUpdated',
      render: (_, record: AssetType) => {
        const { actionRequired, autoUpdated } = record;

        if (actionRequired && autoUpdated) {
          return (
            <>
              <Tag
                color="orange"
                key={record.id}
                className="asset-approval-link"
                onClick={() => getAssetActions(record.id!, record.customer.id!)}
              >
                Action Required <ExclamationCircleOutlined />
              </Tag>
              <Tag color="blue" key={record.id}>
                Auto Updates
              </Tag>
            </>
          );
        }

        if (autoUpdated) {
          return (
            <Tag color="blue" key={record.id}>
              Auto Updates
            </Tag>
          );
        }

        if (actionRequired) {
          return (
            <>
              <Tag
                color="volcano"
                key={record.id}
                className="asset-approval-link"
                onClick={() => getAssetActions(record.id!, record.customer.id!)}
              >
                Action Required <ExclamationCircleOutlined />
              </Tag>
            </>
          );
        }

        return (
          <Tag color="default" key={record.id}>
            -
          </Tag>
        );
      },
    },
    {
      title: 'Item Instance',
      dataIndex: 'itemInstance',
      key: 'itemInstance',
    },
    {
      title: 'Subline Status',
      key: 'assetServiceStatus',
      dataIndex: 'assetServiceStatus',
      render: (text) => {
        if (text === 'ACTIVE') {
          return <Tag color="green">{text}</Tag>;
        }
        if (text === 'HOLD') {
          return <Tag color="orange">{text}</Tag>;
        }
        if (text === 'OTHER') {
          return <Tag color="default">{text}</Tag>;
        }
        if (text === 'EXPIRED') {
          return <Tag color="red">{text}</Tag>;
        }
        if (text === 'TERMINATED') {
          return <Tag color="default">{text}</Tag>;
        }
      },
    },
    {
      title: 'End Date',
      key: 'endDate',
      dataIndex: 'endDate',
    },
    {
      title: '',
      key: 'action',
      render: (_, record: AssetType) => {
        if (isCustomer) {
          return (
            <Space size="middle">
              <Button
                size="small"
                type="primary"
                onClick={() => getSingleAssetView(record.id!)}
              >
                View
              </Button>
            </Space>
          );
        }
        return (
          <Space size="middle">
            <Button
              size="small"
              type="primary"
              onClick={() => navigate(`/ncr/assets/${record.id}`)}
            >
              View
            </Button>
          </Space>
        );
      },
    },
  ];

  const getAssetView = () => {
    if (isCustomer) {
      localStorage.setItem('customer', actionAssetID.customerId);
      navigate(
        `/ncr/customers/${actionAssetID.customerId}/assets/${actionAssetID.AssetId}`
      );
    } else {
      navigate(`${actionAssetID.AssetId}`);
    }
  };

  return (
    <Row>
      <Col span={24}>
        <GenericTable<AssetType>
          columns={columnParams || columns}
          rowKey={(record) => record.id!}
          dataSource={tableData}
          totalCount={tableData?.length || 0}
          page={0}
          pageSize={pageSize}
          defaultPageSize={defaultPageSize}
          onPageChange={tableState.handlePageChange}
          sortBy={sortBy}
          sortOrder={sortOrder}
          onSort={tableState.handleSort}
          locale={{
            emptyText: <Empty description="No assets" />,
          }}
        />
      </Col>
      <Modal
        title={`Revenue Leakage: Serial Number ${
          singleAsset && singleAsset.serialNbr
        }`}
        open={openActionModal}
        onCancel={() => setOpenActionModal(false)}
        width="80%"
        footer={[
          <>
            <Button
              key="back"
              size="large"
              onClick={() => setOpenActionModal(false)}
            >
              Close
            </Button>
            <Button onClick={() => getAssetView()} size="large" type="primary">
              View
            </Button>
          </>,
        ]}
      >
        <AssetActions
          key={singleAsset.id}
          singleAsset={singleAsset || ({} as AssetType)}
        />
      </Modal>
    </Row>
  );
};

export default AssetTable;
