import { Button, Row, Col, Table, Tag, Empty } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import useAuth from '../../../hooks/useAuth';
import { ContractType } from '../../../models/ContractType';

interface tableDataProps {
  tableData?: ContractType[];
  isCustomer?: boolean;
  customerId?: string;
}

const NCRAssetsContractsTable = ({
  tableData,
  isCustomer,
  customerId,
}: tableDataProps) => {
  const { auth } = useAuth();

  const navigate = useNavigate();

  const getSingleContractView = (contractID: string) => {
    if (isCustomer && auth.roles.includes('ncr-admin')) {
      localStorage.setItem('customer', customerId!);
      navigate(`/ncr/customers/${customerId}/contracts/${contractID}`);
    } else if (
      auth.roles.includes('ncr-admin') ||
      auth.roles.includes('ncr-user')
    ) {
      navigate(`/ncr/contracts/${contractID}`);
    } else if (auth.roles.includes('ncr-client')) {
      navigate(`/dashboard/contracts/${contractID}`);
    }
  };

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
        <Table
          bordered
          rowHoverable={false}
          columns={columns}
          rowKey={(record) => record.id!}
          dataSource={tableData || []}
          pagination={false}
          locale={{
            emptyText: <Empty description="No assets" />,
          }}
          size="middle"
          scroll={{ x: 'max-content' }}
        />
      </Col>
    </Row>
  );
};

export default NCRAssetsContractsTable;
