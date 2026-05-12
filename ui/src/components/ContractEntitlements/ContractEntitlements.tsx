import { useState } from 'react';

import {
  Card,
  Col,
  Collapse,
  Divider,
  Empty,
  List,
  Row,
  Table,
  Tag,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';

import { useUserPreferences } from '../../Context/UserPreferencesProvider';
import { useContractEntitlements } from '../../hooks/queries/contract/useContractEntitlements';
import { ServiceType } from '../../models/ServiceType';
import { convertDate } from '../../utils/ConvertDate';

interface ContractEntitlementsProps {
  contractServices: any;
}
const { Panel } = Collapse;

const ContractEntitlements = ({
  contractServices,
}: ContractEntitlementsProps) => {
  const { pageSize: defaultPageSize, setPageSize: setDefaultPageSize } =
    useUserPreferences();
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(defaultPageSize);

  const filter = 'serviceUpdated=true';
  const contractID: string = window.location.pathname.split('/').pop()!;

  const columns: ColumnsType<ServiceType> = [
    {
      title: 'Service Contracts Number',
      dataIndex: 'serviceNbr',
      key: 'serviceNbr',
    },
    {
      title: 'Contracts Identifier',
      dataIndex: 'contractIdentifier',
      key: 'contractIdentifier',
    },
    {
      title: 'Category',
      dataIndex: 'serviceCategory',
      key: 'serviceCategory',
    },
    {
      title: 'Status',
      dataIndex: 'autoUpdate',
      key: 'autoUpdate',
      render: (_, record) => {
        if (record.added || record.autoUpdate || record.active) {
          return <Tag color="green">Active</Tag>;
        }
        return <Tag color="default">-</Tag>;
      },
    },
    {
      title: 'Auto Update',
      dataIndex: 'autoUpdate',
      key: 'autoUpdate',
      render: (_, record) => {
        if (record.autoUpdate && record.added === true) {
          return <Tag color="blue">Auto Added</Tag>;
        }
        if (!record.autoUpdate && record.added === true) {
          return <Tag color="purple">Manually Added</Tag>;
        }

        return <Tag color="default">-</Tag>;
      },
    },
  ];

  const filterRemovedServices = (services: [ServiceType]) => {
    const activeItems = services
      ?.filter(
        (item: ServiceType) =>
          (item.added || item.autoUpdate || item.active) && !item.removed
      )
      .map((item: ServiceType) => ({
        ...item,
        id: Math.random().toString(),
      }));
    return activeItems;
  };

  return (
    <div className="py-4">
      <Table
        bordered
        rowHoverable={false}
        columns={columns}
        rowKey={(record) => record.id!}
        dataSource={filterRemovedServices(contractServices)}
        pagination={false}
        locale={{
          emptyText: (
            <Empty description="No current service contracts associated with this contract" />
          ),
        }}
        size="middle"
      />
    </div>
  );
};

export default ContractEntitlements;
