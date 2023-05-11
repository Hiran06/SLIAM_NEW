import { table } from 'console';

import React, { useEffect, useState } from 'react';

import FallOutlined from '@ant-design/icons/lib/icons/FallOutlined';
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
  Pagination,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import NCRAssetsContractsTable from './NCRAssetContractsTable';
import { useClient } from '../../../Context/ClientContextProvider';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import useRefreshToken from '../../../hooks/useRefreshToken';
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
  columnParams?: ColumnsType<AssetType>;
  tableTitle?: string;
  tableAction: (actionRoute: string, actionID: string) => void;
  isCustomer?: boolean;
  searchFields?: { id: string; value: string }[];
  tableFilter?: string;
  tableData?: AssetType[];
  viewCustomer?: boolean;
}

const AssetTable: React.FC<tableDataProps> = ({
  columnParams,
  tableTitle,
  tableAction,
  viewCustomer,
  isCustomer,
  searchFields,
  tableFilter,
  tableData,
}) => {
  const { singleClient } = useClient();
  const [loadingTable, setLoadingTable] = useState(false);
  const [data, setData] = useState<AssetType[]>();
  const [openContractsModal, setOpenContractsModal] = useState(false);
  const [openActionModal, setOpenActionModal] = useState(false);
  const [assetContracts, setAssetContracts] = useState<ContractType[]>([]);
  const [assetId, setAssetId] = useState('');
  const { Search } = Input;
  const [searchField, setSearchField] = useState('Select Field');
  const [openApprovalModal, setOpenApprovalModal] = useState(false);
  const { Option } = Select;
  const [asset, setAsset] = useState({ ID: '', serial: '' });
  const [singleAsset, setSingleAsset] = useState<AssetType>({} as AssetType);
  const [searchFieldSub, setSearchFieldSub] = useState('Select Field');
  const [isSubField, setIsSubField] = useState(false);
  const [selectSearchTerms, setSelectSearchTerms] = useState<string>('');
  const [disableSearch, setDisableSearch] = useState(false);
  const [searchValue, setSearchValue] = useState('');
  const [actionAssetID, setActionAssetID] = useState({
    AssetId: '',
    customerId: '',
  });
  const client = sessionStorage.getItem('customer');
  const axiosPrivate = useAxiosPrivate();
  const navigate = useNavigate();
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });
  const refresh = useRefreshToken();
  const [dropdownItems, setDropdownItems] = useState([
    { id: 'Initialized', value: 'Initialized' },
    { id: 'PendingApproval', value: 'Pending Approval' },
    { id: 'Updated', value: 'Updated' },
  ]);

  const searchFieldsSubs = [
    {
      id: 'serviceMismatched=true',
      value: 'Service Mismatched',
    },
    {
      id: 'isMissingData=true',
      value: 'Missing Data',
    },
    {
      id: 'locationMismatched=true',
      value: 'Location Mismatch',
    },
  ];

  const convertDate = (d: string) => {
    const p = d.split('/');
    return +(p[2] + p[1] + p[0]);
  };

  const openViewContracts = (contractData: [ContractType], id: string) => {
    setAssetContracts(contractData);
    setAssetId(id);
    setOpenContractsModal(true);
  };

  const getAssetApproval = async (
    ID: string,
    serial: string,
    customerID: string
  ) => {
    setAsset({ ID, serial });
    setOpenApprovalModal(true);
    setActionAssetID({ AssetId: ID, customerId: customerID });
  };

  const getAssetActions = async (
    ID: string,
    serial: string,
    customerID: string
  ) => {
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

  const columns: ColumnsType<AssetType> = [
    {
      title: `Revenue Leakage`,
      key: 'action-required',
      dataIndex: 'action-required',
      filters: [
        ...searchFieldsSubs.map((item) => ({
          text: item.id,
          value: item.value,
        })),
      ],
      filterMode: 'menu',
      hidden: (record: any) => record.actionRequired === false,
      // eslint-disable-next-line @typescript-eslint/ban-ts-comment
      // @ts-ignore
      onFilter: (value: string, record) => record.status?.includes(value),
      render: (_, record: any) => {
        if (record.actionRequired === true) {
          return (
            <Tag
              color="volcano"
              key={record.actionRequired}
              className="asset-approval-link"
              onClick={() =>
                getAssetActions(
                  record.id!,
                  record.serialNbr!,
                  record.customer.id!
                )
              }
            >
              Revenue Leak <FallOutlined />
            </Tag>
          );
        }
        return (
          <Tag
            color="green"
            key={record.actionRequired}
            className="asset-approval-link"
          >
            No Revenue Leak
          </Tag>
        );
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
      responsive: ['lg'],
      render: (text, { contracts, id }) => {
        // eslint-disable-next-line @typescript-eslint/no-non-null-asserted-optional-chain
        if (contracts?.length! >= 1) {
          return (
            <Button
              type="primary"
              size="small"
              onClick={() => openViewContracts(contracts!, id!)}
            >
              View Contracts
            </Button>
          );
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
          text: item.id,
          value: item.value,
        })),
      ],
      filterMode: 'menu',
      // eslint-disable-next-line @typescript-eslint/ban-ts-comment
      // @ts-ignore
      onFilter: (value: string, record) => record.status?.includes(value),
      render: (text, record: any) => {
        let color = 'green';
        text = 'Other';
        if (record.status === 'Initialized') {
          color = 'green';
          text = 'Active';
        }
        if (record.status === 'Updated') {
          color = 'green';
          text = 'Active';
        }
        if (record.status === 'PendingApproval') {
          color = 'yellow';
          text = 'Pending Approval';
          return (
            <Tag
              color={color}
              className="asset-approval-link"
              key={record.status}
              onClick={() =>
                getAssetApproval(
                  record.id!,
                  record.serialNbr!,
                  record.customer.id!
                )
              }
            >
              {text}
            </Tag>
          );
        }
        return (
          <Tag color={color} key={record.status}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Updated At',
      dataIndex: 'updatedAt',
      key: 'updatedAt',
      responsive: ['lg'],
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
      fixed: 'right',
      width: 100,
      render: (_, record: any) => {
        if (isCustomer || viewCustomer) {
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
              onClick={() => navigate(`/ncr/assets/${record.id}`)}
            >
              View
            </Button>
          </Space>
        );
      },
    },
  ];

  const onSearch = async (value: string, pageParams: any) => {
    setLoadingTable(true);
    let apiPath: string;
    if (isCustomer) {
      apiPath = `&customerId=${client}&${selectSearchTerms}&${searchField}=${value}`;
    } else {
      // eslint-disable-next-line no-lonely-if
      if (value !== '') {
        apiPath = `${selectSearchTerms}${searchField}=${value}`;
      } else {
        apiPath = `${selectSearchTerms}`;
      }
    }
    axiosPrivate({
      method: 'GET',
      url: `/assets?${apiPath}`,
      params: {
        page: 0,
        size: pageParams?.pageSize,
      },
    })
      .then((response) => {
        setData(response.data);
        setLoadingTable(false);
        setTableParams({
          pagination: {
            current: tableParams.pagination!.current! - 1,
            pageSize: tableParams.pagination?.pageSize,
            total: Number(response.headers['x-total-count']),
          },
        });
      })
      .catch((error) => {
        setLoadingTable(false);
        if (error.response.status === 404) {
          setData([]);
        }
      });
  };

  useEffect(() => {
    setData(tableData);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tableData]);

  const setSearchTerms = (value: string) => {
    setSearchFieldSub(value);
    if (searchField === 'status') {
      setSelectSearchTerms(`${searchField}=${value}`);
    } else {
      setSelectSearchTerms(`${searchField}&${value}`);
    }
    setIsSubField(true);
  };

  const setMainSearchTerms = (value: string) => {
    setSearchField(value);
    setSelectSearchTerms(value);
    console.log(value, 'main');
    setIsSubField(false);
    setSearchFieldSub('');
  };

  useEffect(() => {
    if (searchField === 'actionRequired=true' || searchField === 'status') {
      setIsSubField(true);
      setSearchFieldSub('Select Field');
      setDisableSearch(true);
      setSearchValue('');
    } else {
      setIsSubField(false);
      setSearchFieldSub('Select Field');
      setSelectSearchTerms('');
      setDisableSearch(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchField]);

  const selectBefore = (
    <>
      <Select
        defaultValue="Select Field"
        placeholder="Select Field"
        value={searchField}
        onChange={(e) => setMainSearchTerms(e)}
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
          onChange={(e) => setSearchTerms(e)}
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
      {searchField === 'status' && (
        <Select
          defaultValue="Select Field"
          placeholder="Select Field"
          value={searchFieldSub}
          onChange={(e) => setSearchTerms(e)}
          style={{ width: 200 }}
        >
          {dropdownItems?.map((item) => {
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

  const fetchAssetTableData = async (pageParams: any, filters?: any) => {
    let apiPath: string;
    setTableParams({
      pagination: {
        current: 1,
        pageSize: 10,
      },
    });
    if (isCustomer) {
      apiPath = `?customerId=${client}`;
    } else {
      apiPath = '';
    }

    axiosPrivate({
      method: 'GET',
      url: `/assets${apiPath}`,
      params: {
        filters,
        page: pageParams.current - 1,
        size: pageParams?.pageSize,
      },
    })
      .then((response) => {
        setData(response.data);
        setLoadingTable(false);
        setTableParams({
          pagination: {
            current: tableParams.pagination!.current! - 1,
            pageSize: tableParams.pagination?.pageSize,
            total: Number(response.headers['x-total-count']),
          },
        });
      })
      .catch((error) => {
        console.log(error, 'refreshed');
        setLoadingTable(false);
      });
  };

  useEffect(() => {
    fetchAssetTableData(tableParams.pagination, tableFilter);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const handleTableChange = (pagination: any) => {
    fetchAssetTableData(
      {
        current: pagination.current,
        pageSize: pagination.pageSize,
      },
      tableFilter || selectSearchTerms
    );
  };

  const getAssetView = () => {
    if (viewCustomer) {
      sessionStorage.setItem('customer', actionAssetID.customerId);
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
        <Card title={tableTitle !== '' ? tableTitle : ''} className="h-full">
          <div className="search-bar">
            <Search
              addonBefore={selectBefore}
              placeholder="Search"
              enterButton="Search"
              className={`${disableSearch ? 'disabled' : ''}`}
              size="large"
              allowClear
              onSearch={(e) => onSearch(e, tableParams.pagination)}
              value={searchValue}
              onChange={(e) => setSearchValue(e.target.value)}
            />
          </div>
          <br />
          <Table
            columns={columnParams || columns}
            rowKey={(record) => record.id!}
            dataSource={data}
            loading={loadingTable}
            onChange={handleTableChange}
            pagination={{
              defaultPageSize: 10,
              total: tableParams.pagination?.total,
              pageSizeOptions: ['10', '20', '50', '100'],
              showSizeChanger: true,
            }}
          />
        </Card>
      </Col>
      <Modal
        title={`Revenue Leakage: Serial Number ${asset?.serial}`}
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
        <AssetActions assetID={asset.ID!} singleAsset={singleAsset!} />
      </Modal>
      <Modal
        title={`Asset: Serial Number ${asset?.serial}`}
        open={openApprovalModal}
        onCancel={() => setOpenApprovalModal(false)}
        width="80%"
        footer={[
          <>
            <Button
              key="back"
              size="large"
              onClick={() => setOpenApprovalModal(false)}
            >
              Close
            </Button>

            <Button onClick={() => getAssetView()} size="large" type="primary">
              View
            </Button>
          </>,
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
        <NCRAssetsContractsTable
          assetId={assetId}
          tableData={assetContracts}
          isCustomer={isCustomer}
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
