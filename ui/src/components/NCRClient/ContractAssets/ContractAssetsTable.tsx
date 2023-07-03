import React, { useEffect, useState } from 'react';

import {
  DollarCircleOutlined,
  FileDoneOutlined,
  CloseCircleOutlined,
  ExclamationCircleOutlined,
} from '@ant-design/icons/lib/icons';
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
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue } from 'antd/lib/table/interface';
import { useQuery } from 'react-query';
import { useNavigate } from 'react-router-dom';

import AssetService from '../../../APIServices/AssetService';
import ContractService from '../../../APIServices/ContractService';
import useAuth from '../../../hooks/useAuth';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { AssetType } from '../../../models/AssetType';
import { ContractType } from '../../../models/ContractType';
import { convertDate } from '../../../utils/ConvertDate';
import AssetActions from '../../AssetActions/AssetActions';
import AssetPendingTasks from '../../AssetsPendingTasks/AssetsPendingTasks';
import NCRAssetsContractsTable from '../../NCR/NCRAssetTable/NCRAssetContractsTable';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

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
  tableTitle,
  viewCustomer,
  isCustomer,
  searchFields,
  tableFilter,
  tableData,
}) => {
  const [loadingTable, setLoadingTable] = useState(false);
  const { auth } = useAuth();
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
  const clientID = sessionStorage.getItem('customer');
  const axiosPrivate = useAxiosPrivate();
  const navigate = useNavigate();

  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(4);
  const [filters, setFilters] = useState(tableFilter || '');
  const [dropdownItems, setDropdownItems] = useState([
    { id: 'Initialized', value: 'Active' },
    { id: 'PendingApproval', value: 'Pending Approval' },
    { id: 'Updated', value: 'Updated' },
  ]);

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

  const getSingleAssetView = (id: string) => {
    if (isCustomer && auth.roles.includes('ncr-admin')) {
      navigate(`/ncr/customers/${clientID}/assets/${id}`);
    } else if (auth.roles.includes('ncr-admin')) {
      navigate(`/ncr/assets/${id}`);
    } else if (auth.roles.includes('ncr-client')) {
      navigate(`/dashboard/assets/${id}`);
    }
  };

  const columns: ColumnsType<AssetType> = [
    {
      title: `Needs Attention`,
      key: 'serviceMismatched',
      dataIndex: 'serviceMismatched',
      render: (_, record: AssetType) => {
        const { serviceMismatched, actionRequired, autoUpdated } = record;

        if (serviceMismatched) {
          if (actionRequired && autoUpdated) {
            return (
              <>
                <Tag
                  color="volcano"
                  key={record.id}
                  className="asset-approval-link"
                >
                  Service MisMatch <DollarCircleOutlined />
                </Tag>
                <Tag
                  color="orange"
                  key={record.id}
                  className="asset-approval-link"
                  onClick={() =>
                    getAssetActions(
                      record.id!,
                      record.serialNbr!,
                      record.customer.id!
                    )
                  }
                >
                  Action Required <ExclamationCircleOutlined />
                </Tag>
                <Tag
                  color="blue"
                  key={record.id}
                  className="asset-approval-link"
                >
                  Auto Updates
                </Tag>
              </>
            );
          }

          return (
            <>
              <Tag
                color="volcano"
                key={record.id}
                className="asset-approval-link"
              >
                Revenue Leak <DollarCircleOutlined />
              </Tag>
              {actionRequired && (
                <Tag
                  color="orange"
                  key={record.id}
                  className="asset-approval-link"
                  onClick={() =>
                    getAssetActions(
                      record.id!,
                      record.serialNbr!,
                      record.customer.id!
                    )
                  }
                >
                  Action Required <ExclamationCircleOutlined />
                </Tag>
              )}
            </>
          );
        }

        if (actionRequired && autoUpdated) {
          return (
            <>
              <Tag
                color="orange"
                key={record.id}
                className="asset-approval-link"
                onClick={() =>
                  getAssetActions(
                    record.id!,
                    record.serialNbr!,
                    record.customer.id!
                  )
                }
              >
                Action Required <ExclamationCircleOutlined />
              </Tag>
              <Tag color="blue" key={record.id} className="asset-approval-link">
                Auto Updates
              </Tag>
            </>
          );
        }

        if (autoUpdated) {
          return (
            <Tag color="blue" key={record.id} className="asset-approval-link">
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
                onClick={() =>
                  getAssetActions(
                    record.id!,
                    record.serialNbr!,
                    record.customer.id!
                  )
                }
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
      render: (text) => {
        return convertDate(text);
      },
    },
    {
      title: 'Action',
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

  const setSearchTerms = (value: string) => {
    setSearchFieldSub(value);
    if (searchField === 'status') {
      setFilters(`${searchField}=${value}`);
    } else {
      setFilters(``);
    }
  };

  const setMainSearchTerms = (value: string) => {
    if (value === 'serviceMismatched=true' || value === 'actionRequired=true') {
      setFilters(value);
    }
    setSearchField(value);
    setSelectSearchTerms(value);
    setIsSubField(false);
    setSearchFieldSub('');
    console.log(value, 'value');
  };

  useEffect(() => {
    if (searchField === 'status' || searchField === 'serviceMismatched=true') {
      setIsSubField(true);
      setSearchFieldSub('Select Field');
      setDisableSearch(true);
      setSearchValue('');
      console.log(searchField, 'searchField');
    } else {
      setIsSubField(false);
      setSearchFieldSub('Select Field');
      setSelectSearchTerms('');
      setDisableSearch(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchField]);

  const handleChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
  };

  const handleSearch = (e: any) => {
    const encodedValue = encodeURIComponent(e.trim());
    setFilters(`${searchField}=${encodedValue}`);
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
      {searchField === 'status' && (
        <>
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
        </>
      )}
      {searchField === 'status' ||
      searchField === 'serviceMismatched=true' ||
      searchField === 'actionRequired=true' ? (
        <Button
          type="primary"
          size="small"
          className="clear-button"
          onClick={() => {
            setSearchValue('');
            setFilters('');
            setSearchField('Select Field');
            setSearchFieldSub('Select Field');
            setDisableSearch(false);
          }}
        >
          Clear Filter
          <CloseCircleOutlined />
        </Button>
      ) : null}
    </>
  );

  return (
    <Row>
      <Col span={24}>
        <Card title={tableTitle !== '' ? tableTitle : ''} className="h-full">
          {/* <div className="search-bar">
            <Search
              addonBefore={selectBefore}
              placeholder="Search"
              enterButton="Search"
              className={`${disableSearch ? 'disabled' : ''}`}
              disabled={disableSearch}
              size="large"
              allowClear
              onSearch={(e) => handleSearch(e)}
              value={searchValue}
              onChange={(e) => setSearchValue(e.target.value)}
            />
          </div> */}
          <br />
          <Table
            columns={columnParams || columns}
            rowKey={(record) => record.id!}
            dataSource={tableData}
            onChange={handleChange}
            pagination={false}
            // pagination={{
            //   defaultPageSize: 4,
            //   total: Number(assets?.headers['x-total-count']),
            //   pageSizeOptions: ['4', '20', '50', '100'],
            //   showSizeChanger: true,
            // }}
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
        <AssetPendingTasks assetId={asset.ID!} />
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
