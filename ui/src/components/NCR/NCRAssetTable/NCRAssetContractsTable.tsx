/* eslint-disable react/no-unused-prop-types */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
import React, { useEffect, useState } from 'react';

import { Button, Row, Col, Card, Table, Tag, Empty } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import useAuth from '../../../hooks/useAuth';
import { ContractType } from '../../../models/ContractType';

interface tableDataProps {
  tableData?: ContractType[];
  searchFields?: { id: string; value: string }[];
  isCustomer?: boolean;
  assetId?: string;
  customerId?: string;
}

const NCRAssetsContractsTable: React.FC<tableDataProps> = ({
  tableData,
  searchFields,
  isCustomer,
  assetId,
  customerId,
}) => {
  const [data, setData] = useState<ContractType[]>(tableData!);
  const { auth } = useAuth();

  const navigate = useNavigate();

  const getSingleContractView = (contractID: string) => {
    if (isCustomer && auth.roles.includes('ncr-user')) {
      localStorage.setItem('customer', customerId!);
      navigate(`/ncr-user/customers/${customerId}/contracts/${contractID}`);
    } else if (
      auth.roles.includes('ncr-admin') ||
      auth.roles.includes('ncr-user')
    ) {
      navigate(`/ncr/contracts/${contractID}`);
    } else if (auth.roles.includes('ncr-client')) {
      navigate(`/dashboard/contracts/${contractID}`);
    }
  };

  useEffect(() => {
    setData(tableData!);
  }, [tableData, assetId]);

  const columns: ColumnsType<ContractType> = [
    {
      title: 'Contract Number',
      dataIndex: 'contractNbr',
      key: 'contractNbr',
      render: (text) => <p>{text}</p>,
    },
    {
      title: 'Contract Modifier',
      dataIndex: 'contractModifier',
      key: 'contractModifier',
    },
    {
      title: 'Category',
      dataIndex: 'category',
      key: 'category',
    },

    {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      render: (_, { status }) => {
        let color = 'green';
        let text = 'Active';
        if (status === 'EXPIRED') {
          color = 'volcano';
          text = 'Expired';
        }
        if (status === 'HOLD') {
          color = 'yellow';
          text = 'Hold';
        }
        if (status === 'TERMINATED') {
          color = 'red';
          text = 'Terminated';
        }
        return (
          <Tag color={color} key={status}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Action',
      key: 'action',
      render: (_, record: ContractType) => (
        <Button
          type="primary"
          onClick={() => getSingleContractView(record.id!)}
          size="small"
        >
          View
        </Button>
      ),
    },
  ];

  return (
    <Row className="h-full">
      <Col span={24}>
        <Card title="Contracts" className="h-full">
          <Table
            rowHoverable={false}
            columns={columns}
            rowKey={(record) => record.id!}
            dataSource={data}
            pagination={false}
            locale={{
              emptyText: <Empty description="No assets" />,
            }}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default NCRAssetsContractsTable;
