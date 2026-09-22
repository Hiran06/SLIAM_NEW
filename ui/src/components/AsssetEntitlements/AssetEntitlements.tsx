import React, { useState } from 'react';

import {
  Button,
  Card,
  Col,
  Collapse,
  Empty,
  Row,
  Space,
  Table,
  Tag,
  Tooltip,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';

import { UserRole } from '../../auth/AuthProvider';
import useAuth from '../../hooks/useAuth';
import { useEntitlementsHistory } from '../../hooks/queries/asset-list/useEntitlementsHistory';
import { useTableState } from '../../hooks/useTableState';
import { AssetType } from '../../models/AssetType';
import { ServiceType } from '../../models/ServiceType';
import { convertDate } from '../../utils/ConvertDate';
import ServiceMappingModal from '../ServiceMappingModal/ServiceMappingModal';
import { AssetHistoryType } from '../../models/HistoryAsset';

interface ContractEntitlementsProps {
  singleAsset: AssetType;
}

const AssetEntitlements: React.FC<ContractEntitlementsProps> = ({
  singleAsset,
}) => {
  const { auth } = useAuth();
  const tableState = useTableState();
  const { page, pageSize } = tableState;

  const filters = 'serviceUpdated=true';
  const [serviceMappingModal, setServiceMappingModal] = useState(false);

  const openServiceMapping = () => {
    setServiceMappingModal(true);
  };

  const columns: ColumnsType<ServiceType> = [
    {
      title: 'Service Type',
      dataIndex: 'serviceType',
      key: 'serviceType',
      render: (_, record) => {
        return <span>{record.serviceType}</span>;
      },
    },
    {
      title: 'Service Description',
      dataIndex: 'serviceDescription',
      key: 'serviceDescription',
      render: (_, record) => {
        return (
          <Tooltip title={record.serviceDescription}>
            <span className="truncate block w-96 cursor-pointer">
              {record.serviceDescription}
            </span>
          </Tooltip>
        );
      },
    },

    {
      title: 'Service ID',
      dataIndex: 'serviceNbr',
      key: 'serviceNbr',
    },

    {
      title: 'Contracts Identifier',
      dataIndex: 'contractModifier',
      key: 'contractModifier',
      render: (_, record) => {
        if (!record.contractModifier || !record.contractNbr) {
          return <span>TBD</span>;
        }
        return (
          <Tooltip title={record.contractModifier}>
            <span>
              {record.contractNbr}-{record.contractModifier}
            </span>
          </Tooltip>
        );
      },
    },
    {
      title: 'Status',
      dataIndex: 'serviceStatus',
      key: 'serviceStatus',
      render: (_, record) => {
        if (record.recommendedAction === 'ADD') {
          return <Tag color="blue">Proposed</Tag>;
        }
        if (record.serviceStatus === 'ACTIVE') {
          return (
            <Tag
              color="green"
              className="tag-link"
              onClick={() => openServiceMapping()}
            >
              Active
            </Tag>
          );
        }
        return <Tag color="default">-</Tag>;
      },
    },
    {
      title: 'Recommended Action',
      dataIndex: 'recommendedAction',
      key: 'recommendedAction',
      render: (_, record) => {
        if (record.recommendedAction === 'REMOVE') {
          return <Tag color="red">REMOVE</Tag>;
        }
        if (record.recommendedAction === 'ADD') {
          return <Tag color="blue">ADD</Tag>;
        }
        return <Tag color="default">-</Tag>;
      },
    },
  ];

  // serviceUpdated flag
  const { data: entitlementsHistory, isLoading: isLoadingEntitlements } =
    useEntitlementsHistory(singleAsset?.id, page, pageSize, filters);

  return (
    <div className="py-4 flex flex-col gap-4">
      <div className="self-end">
        {!auth?.roles.includes(UserRole.ncrUser) && (
          <Button
            type="primary"
            onClick={() => openServiceMapping()}
            disabled={isLoadingEntitlements}
          >
            Asset Service Contracts Mapping
          </Button>
        )}
      </div>
      <Table
        bordered
        rowHoverable={false}
        columns={columns}
        rowKey={(record) => record.serviceNbr!}
        dataSource={singleAsset?.allServices as [ServiceType]}
        pagination={false}
        locale={{
          emptyText: (
            <Empty description="No service contracts associated with this asset" />
          ),
        }}
        size="middle"
        scroll={{ x: 'max-content' }}
      />

      <ServiceMappingModal
        setMappingModal={setServiceMappingModal}
        mappingModal={serviceMappingModal}
        assetClass={singleAsset?.assetClass}
        customerNbr={singleAsset?.customer?.customerNbr}
        productId={singleAsset?.productId}
      />
    </div>
  );
};

export default AssetEntitlements;
