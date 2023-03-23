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
  Modal,
  Input,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import AssetsService from '../../../APIServices/AssetsService';
import { useClient } from '../../../Context/ClientContextProvider';
import { AssetType } from '../../../models/AssetType';
import { ContractType } from '../../../models/ContractType';
import NCRContractsTable from '../NCRContractsTable/NCRContractsTable';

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
  tableAction: (actionRoute: string, actionID: string) => void;
}

const AssetTable: React.FC<tableDataProps> = ({
  tableData,
  columnParams,
  tableTitle,
  tableAction,
}) => {
  const { singleClient } = useClient();
  const [loading, setLoading] = useState(false);
  const [loadingTable, setLoadingTable] = useState(false);
  const [data, setData] = useState<AssetType[]>(tableData);
  const [openContractsModal, setOpenContractsModal] = useState(false);
  const [assetContracts, setAssetContracts] = useState<ContractType[]>([]);
  const { Search } = Input;
  const [dropdownItems, setDropdownItems] = useState([
    'Initialized',
    'Active',
    'PendingApproval',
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

  const convertDate = (d: string) => {
    const p = d.split('/');
    return +(p[2] + p[1] + p[0]);
  };

  const openViewContracts = (contractData: [ContractType]) => {
    setAssetContracts(contractData);
    setOpenContractsModal(true);
  };

  const columns: ColumnsType<AssetType> = [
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
    {
      title: 'Contract',
      dataIndex: 'contract',
      key: 'contract',
      render: (text, { contracts, id }) => {
        // eslint-disable-next-line @typescript-eslint/no-non-null-asserted-optional-chain
        if (contracts?.length! >= 2) {
          return (
            <Button
              type="primary"
              size="small"
              onClick={() => openViewContracts(contracts!)}
            >
              View Contracts
            </Button>
          );
        }
        if (contracts?.length === 1) {
          return contracts?.map((contract) => {
            return (
              <Tag color="blue" key={id}>
                {contract.contractNbr}
              </Tag>
            );
          });
        }
        return (
          <Tag color="volcano" key={id}>
            No Contract
          </Tag>
        );
      },
    },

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
      onFilter: (value: string, record) => record.status?.includes(value),
      render: (text, { status }) => {
        let color = 'green';
        if (status === 'Rejected') {
          color = 'volcano';
        }
        if (status === 'PendingApproval') {
          color = 'yellow';
          text = 'Pending Approval';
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
      render: (_, record: any) => {
        if (singleClient?.id === undefined) {
          return (
            <Space size="middle">
              <Button
                size="small"
                type="primary"
                onClick={() => tableAction(record.id!, record.customer.id!)}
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
              onClick={() => tableAction(record.id!, record.customer.id!)}
            >
              View
            </Button>
          </Space>
        );
      },
    },
  ];

  const onSearch = async (value: string) => {
    setLoadingTable(true);
    try {
      const response = await AssetsService.getAssets(
        `?customerId=${singleClient?.id}&productId=${value}`
      );
      setData(response.data);
      setLoadingTable(false);
    } catch (error: any) {
      setData([]);
      setLoadingTable(false);
    }
  };

  return (
    <Row>
      <Col span={24}>
        <Card title={tableTitle || 'Assets'} className="h-full">
          <div className="search-bar">
            <Search
              placeholder="Search by Serial Number"
              enterButton="Search"
              size="large"
              onSearch={(e) => onSearch(e)}
            />
          </div>
          <br />

          <Table
            columns={columnParams || columns}
            rowKey={(record) => record.id!}
            dataSource={tableData}
            loading={loadingTable}
          />
        </Card>
      </Col>
      <Modal
        title="Asset Contracts"
        open={openContractsModal}
        onCancel={() => setOpenContractsModal(false)}
        width="80%"
        footer={[
          <Button
            key="back"
            size="large"
            onClick={() => setOpenContractsModal(false)}
          >
            Close
          </Button>,
        ]}
      >
        <NCRContractsTable tableData={assetContracts} />
      </Modal>
    </Row>
  );
};

export default AssetTable;
