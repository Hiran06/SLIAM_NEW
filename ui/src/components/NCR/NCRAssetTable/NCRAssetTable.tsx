import { table } from 'console';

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
  Modal,
  Input,
  Select,
  Badge,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue } from 'antd/lib/table/interface';

import AssetsService from '../../../APIServices/AssetsService';
import { useClient } from '../../../Context/ClientContextProvider';
import { AssetType } from '../../../models/AssetType';
import { ContractType } from '../../../models/ContractType';
import AssetActions from '../../AssetActions/AssetActions';
import AssetPendingTasks from '../../AssetsPendingTasks/AssetsPendingTasks';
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
  isCustomer?: boolean;
  searchFields?: { id: string; value: string }[];
}

const AssetTable: React.FC<tableDataProps> = ({
  tableData,
  columnParams,
  tableTitle,
  tableAction,
  isCustomer,
  searchFields,
}) => {
  const { singleClient } = useClient();
  const [loadingTable, setLoadingTable] = useState(false);
  const [data, setData] = useState<AssetType[]>();
  const [openContractsModal, setOpenContractsModal] = useState(false);
  const [openActionModal, setOpenActionModal] = useState(false);
  const [assetContracts, setAssetContracts] = useState<ContractType[]>([]);
  const { Search } = Input;
  const [searchField, setSearchField] = useState('Select Field');
  const [openApprovalModal, setOpenApprovalModal] = useState(false);
  const { Option } = Select;
  const [asset, setAsset] = useState({ ID: '', serial: '' });
  const [singleAsset, setSingleAsset] = useState<AssetType>({} as AssetType);
  const [searchFieldSub, setSearchFieldSub] = useState('Select Field');
  const [isSubField, setIsSubField] = useState(false);

  const [dropdownItems, setDropdownItems] = useState([
    'Initialized',
    'Active',
    'PendingApproval',
    'Updated',
  ]);

  const convertDate = (d: string) => {
    const p = d.split('/');
    return +(p[2] + p[1] + p[0]);
  };

  const openViewContracts = (contractData: [ContractType]) => {
    setAssetContracts(contractData);
    setOpenContractsModal(true);
  };

  const getAssetApproval = async (ID: string, serial: string) => {
    setAsset({ ID, serial });
    setOpenApprovalModal(true);
  };

  const getAssetActions = async (ID: string, serial: string) => {
    try {
      const response = await AssetsService.getAssetByID(ID);
      setSingleAsset(response.data);
    } catch (error) {
      console.log(error);
    }
    setOpenActionModal(true);
  };

  const columns: ColumnsType<AssetType> = [
    {
      title: 'Action Required',
      key: 'action-required',
      dataIndex: 'action-required',
      filters: [
        ...dropdownItems.map((item) => ({
          text: item,
          value: item,
        })),
      ],
      filterMode: 'menu',
      hidden: (record: any) => record.actionRequired === true,
      // eslint-disable-next-line @typescript-eslint/ban-ts-comment
      // @ts-ignore
      // mismatchedContractNos serviceMismatched missingAttributes

      onFilter: (value: string, record) => record.status?.includes(value),
      render: (_, record: any) => {
        if (record.actionRequired === true) {
          return (
            <Tag
              color="volcano"
              key={record.actionRequired}
              className="asset-approval-link"
              onClick={() => getAssetActions(record.id!, record.serialNbr!)}
            >
              Action Required
            </Tag>
          );
        }
      },
    },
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
      render: (text, { status, id, serialNbr }) => {
        let color = 'green';
        text = 'Active';
        if (status === 'Action Required') {
          color = 'volcano';
          text = 'Action Required';
        }
        if (status === 'Updated') {
          color = 'blue';
          text = 'Updated';
        }
        if (status === 'Active') {
          color = 'green';
          text = 'Active';
        }
        if (status === 'Retired') {
          color = 'gray';
          text = 'Retired';
        }
        if (status === 'PendingApproval') {
          color = 'yellow';
          text = 'Pending Approval';
          return (
            <Tag
              color={color}
              className="asset-approval-link"
              key={status}
              onClick={() => getAssetApproval(id!, serialNbr!)}
            >
              {text}
            </Tag>
          );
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
    let apiPath: string;
    if (isSubField && isCustomer) {
      apiPath = `?customerId=${singleClient?.id}&${searchField}${value}&${searchFieldSub}`;
    } else if (isCustomer) {
      apiPath = `?customerId=${singleClient?.id}&${searchField}${value}`;
    } else {
      apiPath = `?${searchField}=${value}`;
    }
    try {
      const response = await AssetsService.getAssets(apiPath);
      setData(response.data);
      setLoadingTable(false);
    } catch (error: any) {
      console.log(error);
      setData([]);
      setLoadingTable(false);
    }
  };

  useEffect(() => {
    setData(tableData);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tableData]);

  const searchFieldsSubs = [
    {
      id: 'serviceMismatched=true',
      value: 'Service Mismatched',
    },
    {
      id: 'isMissingData=true',
      value: 'Missing Data',
    },
  ];

  const setSubSearch = (value: string) => {
    setSearchFieldSub(value);
    setIsSubField(true);
  };

  const selectBefore = (
    <>
      <Select
        defaultValue="Select Field"
        placeholder="Select Field"
        value={searchField}
        onChange={(e) => setSearchField(e)}
        style={{ width: 200 }}
      >
        {searchFields?.map((item) => {
          return (
            <Option key={item.id} value={item.id}>
              {item.value}
            </Option>
          );
        })}
      </Select>
      {searchField === 'actionRequired=true' && (
        <Select
          defaultValue="Select Field"
          placeholder="Select Field"
          value={searchFieldSub}
          onChange={(e) => setSubSearch(e)}
          style={{ width: 200 }}
        >
          {searchFieldsSubs?.map((item) => {
            return (
              <Option key={item.id} value={item.id}>
                {item.value}
              </Option>
            );
          })}
        </Select>
      )}
    </>
  );

  return (
    <Row>
      <Col span={24}>
        <Card title={tableTitle !== '' ? tableTitle : ''} className="h-full">
          <div className="search-bar">
            <Search
              addonBefore={selectBefore}
              placeholder="Search"
              enterButton="Search"
              size="large"
              allowClear
              onSearch={(e) => onSearch(e)}
            />
          </div>
          <br />
          <Table
            columns={columnParams || columns}
            rowKey={(record) => record.id!}
            dataSource={data}
            loading={loadingTable}
          />
        </Card>
      </Col>
      <Modal
        title={`Action Required: Serial Number ${asset?.serial}`}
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
          </>,
        ]}
      >
        <AssetActions assetID={asset.ID!} singleAsset={singleAsset!} />
      </Modal>
      <Modal
        title={`Asset: Serial Number ${asset?.serial}`}
        open={openApprovalModal}
        onCancel={() => setOpenApprovalModal(false)}
        width="80%"
        footer={[
          <Button
            key="back"
            size="large"
            onClick={() => setOpenApprovalModal(false)}
          >
            Close
          </Button>,
        ]}
      >
        <AssetPendingTasks assetID={asset.ID!} getSingleAsset={null} />
      </Modal>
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
        <NCRContractsTable
          tableData={assetContracts}
          isCustomer
          searchFields={[
            { id: 'status', value: 'Status' },
            { id: 'customerNbr', value: 'Customer Number' },
          ]}
        />
      </Modal>
    </Row>
  );
};

export default AssetTable;
