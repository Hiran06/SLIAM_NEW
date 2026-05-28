import { useEffect, useRef, useState } from 'react';

import { ExclamationCircleOutlined } from '@ant-design/icons/lib/icons';
import { useQueryClient } from '@tanstack/react-query';
import {
  Button,
  Row,
  Col,
  Card,
  Space,
  Tag,
  Modal,
  Input,
  Select,
  Empty,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { useNavigate } from 'react-router-dom';

import NCRAssetsContractsTable from './NCRAssetContractsTable';
import { useClient } from '../../../Context/ClientContextProvider';
import { useAssets } from '../../../hooks/queries/asset-list/useAssets';
import { useTableState } from '../../../hooks/useTableState';
import { AssetType } from '../../../models/AssetType';
import { ContractType } from '../../../models/ContractType';
import AssetActions from '../../AssetActions/AssetActions';
import ClearFilter from '../../ClearFilter';
import GenericTable, { sortableTitle } from '../../comman/GenericTable';

interface tableDataProps {
  columnParams?: ColumnsType<AssetType>;
  tableTitle?: string;
  tableAction: (actionRoute: string, actionID: string) => void;
  isCustomer?: boolean;
  tableFilter?: string;
  viewCustomer?: boolean;
  customerID?: string;
}

const AssetTable = ({
  columnParams,
  tableTitle,
  tableAction,
  viewCustomer,
  isCustomer,
  tableFilter,
  customerID,
}: tableDataProps) => {
  const assetsRef = useRef(null);
  const { setId } = useClient();
  const [openContractsModal, setOpenContractsModal] = useState(false);
  const [openActionModal, setOpenActionModal] = useState(false);
  const [assetContracts, setAssetContracts] = useState<ContractType[]>([]);
  const [assetId, setAssetId] = useState('');
  const { Search } = Input;
  const [searchField, setSearchField] = useState('Select Field');
  const [singleAsset, setSingleAsset] = useState<AssetType>({} as AssetType);
  const [searchFieldSub, setSearchFieldSub] = useState('Select Field');
  const [searchValue, setSearchValue] = useState('');
  const [actionAssetID, setActionAssetID] = useState({
    AssetId: '',
    customerId: '',
  });

  const queryClient = useQueryClient();

  const navigate = useNavigate();

  const tableState = useTableState();
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;

  const [filters, setFilters] = useState('');

  const [contractCustomer, setContractCustomer] = useState('');

  const searchFields = [
    { id: 'requireContract=true', value: 'Require New Contract' },
    { id: 'actionRequired=true', value: 'Action Required' },
    { id: 'autoUpdated=true', value: 'Auto Updated' },
    { id: 'itemInstance', value: 'Item Instance' },
    { id: 'productId', value: 'Product ID' },
    { id: 'serialNbr', value: 'Serial Number' },
    { id: 'customerNbr', value: 'Customer Number' },
    { id: 'contractNbr', value: 'Contract Number' },
    { id: 'status', value: 'Status' },
  ];

  const openViewContracts = (
    contractData: [ContractType],
    id: string,
    contractCustomerId: string
  ) => {
    setAssetContracts(contractData);
    setAssetId(id);
    setContractCustomer(contractCustomerId);
    setOpenContractsModal(true);
  };

  const closeContractsModal = () => {
    setAssetContracts([]);
    setAssetId('');
    setContractCustomer('');
    setOpenContractsModal(false);
  };

  const viewSingleSite = (customer: string, site: string) => {
    setId(customer);
    navigate(`/ncr/customers/${customer}/sites/${site}`);
  };

  const setSearchTerms = (value: string) => {
    setSearchFieldSub(value);
    if (searchField === 'status') {
      setFilters(`${searchField}=${value}`);
    } else {
      setFilters(``);
    }
  };

  const setMainSearchTerms = (value: string) => {
    if (
      value === 'actionRequired=true' ||
      value === 'autoUpdated=true' ||
      value === 'requireContract=true'
    ) {
      setFilters(value);
    }
    setSearchField(value);
    setSearchFieldSub('');
  };

  useEffect(() => {
    if (
      searchField === 'status' ||
      searchField === 'actionRequired=true' ||
      searchField === 'autoUpdated=true' ||
      searchField === 'requireContract=true'
    ) {
      setSearchFieldSub('Select Field');
      setSearchValue('');
    } else {
      setSearchFieldSub('Select Field');
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchField]);

  const invalidateAssets = () => {
    queryClient.invalidateQueries({ queryKey: ['assets'] });
  };

  useEffect(() => {
    setSearchFieldSub('Select Field');
    setSearchField('Select Field');
    invalidateAssets();
  }, [tableFilter]);

  useEffect(() => {
    invalidateAssets();
  }, [filters]);

  const { data: assets, isLoading } = useAssets(
    page,
    pageSize,
    filters || tableFilter,
    customerID!,
    isCustomer,
    sortBy,
    sortOrder
  );

  const getAssetActions = async (id: string, custID: string) => {
    setSingleAsset({} as AssetType);
    setOpenActionModal(true);
    const singleAssetIndex = assets?.data.findIndex(
      (asset: AssetType) => asset.id === id
    );
    if (singleAssetIndex !== -1) {
      setSingleAsset(assets?.data[singleAssetIndex] as AssetType);
      setActionAssetID({ AssetId: id, customerId: custID });
    }
  };

  const handleChange = (pagination: any) => {
    tableState.handlePageChange(pagination);
    //@ts-expect-error
    assetsRef.current?.scrollIntoView({ behaviour: 'smooth' });
  };

  const handleSearch = (e: any) => {
    tableState.tableRefresh();
    const encodedValue = encodeURIComponent(e.trim());
    setFilters(`${searchField}=${encodedValue}`);
  };

  const getAssetView = () => {
    if (isCustomer) {
      localStorage.setItem('customer', actionAssetID.customerId);
      navigate(
        `/ncr/customers/${actionAssetID.customerId}/assets/${actionAssetID.AssetId}`
      );
    } else {
      navigate(`/ncr/assets/${actionAssetID.AssetId}`);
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
            <Space orientation="vertical">
              <Tag
                color="orange"
                key={record.id}
                className="cursor-pointer"
                onClick={() =>
                  getAssetActions(record?.id!, record?.customer?.id!)
                }
              >
                Action Required <ExclamationCircleOutlined />
              </Tag>
              <Tag color="blue">Auto Updates</Tag>
            </Space>
          );
        }

        if (autoUpdated) {
          return <Tag color="blue">Auto Updates</Tag>;
        }

        if (actionRequired) {
          return (
            <>
              <Tag
                color="volcano"
                key={record.id}
                className="cursor-pointer"
                onClick={() =>
                  getAssetActions(record?.id!, record?.customer?.id!)
                }
              >
                Action Required <ExclamationCircleOutlined />
              </Tag>
            </>
          );
        }

        return <Tag color="default">-</Tag>;
      },
    },
    {
      title: sortableTitle(
        'Item Instance',
        'itemInstance',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'itemInstance',
      key: 'itemInstance',
    },
    {
      title: sortableTitle(
        'Product ID',
        'productId',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'productId',
      key: 'productId',
    },
    {
      title: sortableTitle(
        'Serial Num',
        'serialNbr',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'serialNbr',
      key: 'serialNbr',
    },
    {
      title: sortableTitle(
        'Customer Num',
        'customerNbr',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      dataIndex: 'customerNbr',
      key: 'customerNbr',
      render: (_, { customer }) => {
        if (customer?.customerNbr === undefined) {
          return <Tag color="default">No Customer ID</Tag>;
        }
        return <span>{customer?.customerNbr}</span>;
      },
    },

    isCustomer
      ? {
          title: 'Customer Name',

          dataIndex: 'customerName',
          key: 'customerName',
          render: (_, { customer }) => {
            if (customer?.customerName === undefined) {
              return <Tag color="default">No Customer Name</Tag>;
            }
            return <span>{customer?.customerName}</span>;
          },
        }
      : {
          title: sortableTitle(
            'Customer Name',
            'customerName',
            sortBy,
            sortOrder,
            tableState.handleSort
          ),
          dataIndex: 'customerName',
          key: 'customerName',
          render: (_, { customer }) => {
            if (customer?.customerName === undefined) {
              return <Tag color="default">No Customer Name</Tag>;
            }
            return <span>{customer?.customerName}</span>;
          },
        },
    {
      title: 'Contract',
      dataIndex: 'contract',
      key: 'contract',
      render: (_, record) => {
        if (record?.contracts?.length > 0) {
          return (
            <Button
              type="primary"
              size="small"
              onClick={() =>
                openViewContracts(
                  record.contracts || [],
                  record.id || '',
                  record.customer?.id || ''
                )
              }
            >
              View Contracts
            </Button>
          );
        }
        return <Tag color="volcano">No Contract</Tag>;
      },
    },
    isCustomer
      ? {
          title: sortableTitle(
            'NCR Site',
            'name',
            sortBy,
            sortOrder,
            tableState.handleSort
          ),
          dataIndex: 'name',
          key: 'name',
          render: (_, record: AssetType) => {
            if (record?.site === undefined) {
              return <Tag color="default">No Site Available</Tag>;
            }
            if (record?.site && record?.site?.name === undefined) {
              return (
                <Button
                  color="primary"
                  type="link"
                  size="small"
                  onClick={() =>
                    viewSingleSite(record?.customer?.id!, record?.site?.id!)
                  }
                >
                  {'SITE ID '.concat(record.site?.ncrSiteId)}
                </Button>
              );
            }
            return (
              <Button
                color="primary"
                type="link"
                size="small"
                onClick={() =>
                  viewSingleSite(record?.customer?.id!, record?.site?.id!)
                }
              >
                {record.site?.name}
              </Button>
            );
          },
        }
      : {
          title: sortableTitle(
            'NCR Site ID',
            'ncrSiteId',
            sortBy,
            sortOrder,
            tableState.handleSort
          ),
          dataIndex: 'ncrSiteId',
          key: 'ncrSiteId',
          render: (_, record: AssetType) => {
            if (record?.site?.ncrSiteId === undefined) {
              return <Tag color="default">No Site ID</Tag>;
            }
            return <span>{record.site?.ncrSiteId}</span>;
          },
        },
    {
      title: sortableTitle(
        'Status',
        'status',
        sortBy,
        sortOrder,
        tableState.handleSort
      ),
      key: 'status',
      dataIndex: 'status',
      render: (text, record: AssetType) => {
        let color = 'green';
        text = 'Other';
        if (record.status === 'Initialized') {
          color = 'green';
          text = 'Initialized';
        }
        if (record.status === 'Updated') {
          color = 'blue';
          text = 'Updated';
        }
        return <Tag color={color}>{text}</Tag>;
      },
    },
    {
      title: 'Action',
      key: 'action',
      render: (_, record: AssetType) => {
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

  const selectBefore = (
    <Space.Compact>
      <Select
        variant="filled"
        defaultValue="Select Field"
        placeholder="Select Field"
        value={searchField}
        onChange={(e) => setMainSearchTerms(e)}
        style={{ width: 200, backgroundColor: '#fafafa' }}
        className="border-ncr-brand-light-teal text-center"
        getPopupContainer={(trigger) => trigger.parentElement}
        options={searchFields?.flatMap((item) => {
          if (isCustomer && item.id === 'customerNbr') {
            return [];
          }
          return { value: item.id, label: item.value };
        })}
      />
      {searchField === 'status' && (
        <>
          <Select
            variant="filled"
            defaultValue="Select Field"
            placeholder="Select Field"
            value={searchFieldSub}
            onChange={(e) => setSearchTerms(e)}
            style={{ width: 200, backgroundColor: '#fafafa' }}
            className="border-ncr-brand-light-teal text-center"
            getPopupContainer={(trigger) => trigger.parentElement}
            options={[
              { value: 'Initialized', label: 'Initialized' },
              { value: 'Updated', label: 'Updated' },
            ]}
          />
        </>
      )}
    </Space.Compact>
  );

  const clearFilters = () => {
    setSearchValue('');
    setFilters('');
    setSearchField('Select Field');
    setSearchFieldSub('Select Field');
    tableState.tableRefresh();
  };

  return (
    <div
      ref={assetsRef}
      className={`bg-white rounded-xl ${customerID ? `mt-4` : `p-4`}`}
    >
      <Space.Compact className="w-full">
        {selectBefore}
        <Search
          placeholder="Search"
          enterButton="Search"
          size="large"
          onSearch={(e) => handleSearch(e)}
          value={searchValue}
          prefix={
            searchField !== 'Select Field' && (
              <ClearFilter clearFilters={clearFilters} />
            )
          }
          onChange={(e) => setSearchValue(e.target.value)}
        />
      </Space.Compact>
      <GenericTable<AssetType>
        columns={
          columnParams || isCustomer
            ? columns.filter((col) => col.key !== 'customerNbr')
            : columns
        }
        rowKey={(record) => record.id!}
        dataSource={assets?.data}
        totalCount={Number(assets?.headers['x-total-count'])}
        loading={isLoading}
        page={page}
        pageSize={pageSize}
        defaultPageSize={defaultPageSize}
        onPageChange={handleChange}
        sortBy={sortBy}
        sortOrder={sortOrder}
        onSort={tableState.handleSort}
        locale={{
          emptyText: <Empty description="No assets" />,
        }}
        className="mt-8"
      />

      <Modal
        title={
          <span className="text-2xl font-normal">{`Action Required - Asset Item Instance Number: ${
            singleAsset?.itemInstance || 'N/A'
          }`}</span>
        }
        destroyOnHidden
        open={openActionModal}
        onCancel={() => setOpenActionModal(false)}
        footer={
          <Button
            onClick={() => getAssetView()}
            size="large"
            type="primary"
            disabled={isLoading}
          >
            View
          </Button>
        }
        width="60%"
      >
        <div
          className="min-h-[150px] flex items-center justify-center w-full py-5 outline-none"
          tabIndex={-1}
        >
          {singleAsset?.id && (
            <AssetActions
              key={singleAsset.id}
              singleAsset={singleAsset || ({} as AssetType)}
            />
          )}
        </div>
      </Modal>
      <Modal
        title={<span className="text-2xl font-normal">Asset Contracts</span>}
        open={openContractsModal}
        onCancel={() => closeContractsModal()}
        width="50%"
        footer={[
          <Button key="back" size="large" onClick={() => closeContractsModal()}>
            Close
          </Button>,
        ]}
      >
        <NCRAssetsContractsTable
          key={assetId}
          tableData={assetContracts}
          isCustomer={isCustomer}
          customerId={contractCustomer}
        />
      </Modal>
    </div>
  );
};

export default AssetTable;
