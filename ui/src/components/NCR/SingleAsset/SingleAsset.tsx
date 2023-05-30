/* eslint-disable react/jsx-props-no-spreading */
/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
/* eslint-disable react/jsx-props-no-spreading */
import React, { useEffect, useState } from 'react';

import {
  ExclamationCircleOutlined,
  CheckCircleOutlined,
} from '@ant-design/icons';
import {
  Button,
  Card,
  Col,
  Row,
  Modal,
  Form,
  Input,
  Radio,
  Select,
  Drawer,
  Tabs,
  TabsProps,
  notification,
  Tag,
  TablePaginationConfig,
} from 'antd';
import { FilterValue } from 'antd/lib/table/interface';
// eslint-disable-next-line import/no-extraneous-dependencies
import { Controller, useForm } from 'react-hook-form';
import { useNavigate } from 'react-router-dom';

import './SingleAsset.scss';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { AssetType } from '../../../models/AssetType';
import { ContractType } from '../../../models/ContractType';
import { ServiceType } from '../../../models/ServiceType';
import { SiteType } from '../../../models/SiteType';
import statusUtil from '../../../utils/statusUtil';
import AssetActionHistory from '../../AssetActionHistory/AssetActionHistory';
import AssetActions from '../../AssetActions/AssetActions';
import AssetLocationHistory from '../../AssetLocationHistory/AssetLocationHistory';
import AssetPendingTasks from '../../AssetsPendingTasks/AssetsPendingTasks';
import ClientSitesTable from '../../NCRClient/ClientSitesTable/ClientSitesTable';
import NCRContractsTable from '../NCRContractsTable/NCRContractsTable';
import NCRServicesTable from '../NCRServicesTable/NCRServicesTable';

type NotificationType = 'success' | 'info' | 'warning' | 'error';
interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

const SingleAsset = () => {
  const [current, setCurrent] = useState('action-required');

  const [openRetireAssetModal, setOpenRetireAssetModal] = useState(false);
  const [openUpdateAssetModal, setOpenUpdateAssetModal] = useState(false);
  const [pendingItems, setPendingItems] = useState<[]>([]);
  const [loadingItems, setLoadingItems] = useState(false);
  const [singleAsset, setSingleAsset] = useState<AssetType>()!;
  const assetID: string = window.location.pathname.split('/').pop()!;
  const [loading, setLoading] = useState(false);
  const [loadingDelete, setLoadingDelete] = useState(false);
  const [api, contextHolder] = notification.useNotification();
  const [serviceData, setServiceData] = useState<ServiceType[]>();
  const [loadingServices, setLoadingServices] = useState(false);
  const [openContractsModal, setOpenContractsModal] = useState(false);
  const [assetContracts, setAssetContracts] = useState<ContractType[]>([]);
  const [updated, setUpdated] = useState(false);
  const [openSearchModal, setOpenSearchModal] = useState(false);
  const [selectedSite, setSelectedSite] = useState<string>();
  const axiosPrivate = useAxiosPrivate();
  const navigate = useNavigate();

  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });

  const {
    setValue,
    handleSubmit,
    control,
    reset,
    formState: { errors, isSubmitSuccessful, isValid },
  } = useForm();

  const emptyFieldsOnCancel = () => {
    reset();
    setOpenUpdateAssetModal(false);
  };

  const fetchServiceData = async (contractID: string, pageParams: any) => {
    setLoadingServices(true);
    if (contractID !== undefined) {
      try {
        axiosPrivate({
          method: 'GET',
          url: `contracts/${contractID}/services`,
          params: {
            page: pageParams!.current - 1,
            size: pageParams?.pageSize,
          },
        }).then((response) => {
          setServiceData(response.data);
          setLoadingServices(false);
          setTableParams({
            pagination: {
              current: tableParams.pagination!.current! - 1,
              pageSize: tableParams.pagination?.pageSize,
              total: Number(response.headers['x-total-count']),
            },
          });
        });
      } catch (error: any) {
        console.log(error);
        setServiceData([]);
        setLoadingServices(false);
      }
    }
  };

  const getPendingItems = async (value: string) => {
    setLoadingItems(true);
    try {
      axiosPrivate({
        method: 'GET',
        url: `assets/${value}/pending-action`,
      }).then((response) => {
        setPendingItems(response.data);
        setLoadingItems(false);
      });
    } catch (error) {
      setLoadingItems(false);
      console.log(error);
    }
  };

  const fetchSingleAsset = async () => {
    try {
      axiosPrivate({
        method: 'GET',
        url: `/assets/${assetID}`,
      }).then((response) => {
        setSingleAsset(response.data);
        getPendingItems(response.data.id);
        fetchServiceData(response.data.contract.id, tableParams.pagination);
      });
    } catch (error) {
      console.log(error);
    }
  };

  const selectSiteForForm = (id: string) => {
    console.log(id, 'id');
    setSelectedSite(id);
    setOpenSearchModal(false);
    setValue('site.id', id, { shouldValidate: true });
  };

  const items: TabsProps['items'] = [
    {
      label: 'Revenue Leaks',
      key: 'action-required',
      children: <AssetActions singleAsset={singleAsset} />,
    },
    {
      label: 'Pending Tasks',
      key: 'pending-tasks',
      children: (
        <AssetPendingTasks
          assetID={singleAsset?.id!}
          singleAsset={singleAsset!}
          tab={current}
          getSingleAsset={fetchSingleAsset}
          updated={updated}
        />
      ),
    },
    {
      label: 'Entitlements',
      key: 'asset-services',
      children: <NCRServicesTable tableData={singleAsset?.services!} />,
    },
    {
      label: 'Asset History',
      key: 'asset-history',
      children: <AssetActionHistory singleAsset={singleAsset!} tab={current} />,
    },
    {
      label: 'Location History',
      key: 'location-history',
      children: (
        <AssetLocationHistory singleAsset={singleAsset!} tab={current} />
      ),
    },
  ];

  const openNotificationWithIcon = (
    type: NotificationType,
    title: string,
    description: string
  ) => {
    api[type]({
      message: title,
      description,
    });
  };

  const onChange = (tabID: any) => {
    setCurrent(tabID);
  };

  useEffect(() => {
    fetchSingleAsset();
  }, []);

  const deleteAsset = async () => {
    setLoadingDelete(true);

    axiosPrivate({
      method: 'PATCH',
      url: `/assets/${assetID}/retire`,
    })
      .then((response) => {
        setTimeout(() => {
          setOpenRetireAssetModal(false);
          setLoadingDelete(false);
        }, 3000);
        openNotificationWithIcon(
          'success',
          'Success',
          'Asset retire successful'
        );
      })
      .catch((error) => {
        setLoadingDelete(false);
        openNotificationWithIcon('error', 'Failed', 'Asset retire failed');
      });
  };

  const updateAsset = async (assetData: any) => {
    axiosPrivate({
      method: 'PUT',
      url: `/assets/${assetID}`,
      data: { ...singleAsset, ...assetData },
    })
      .then((response) => {
        openNotificationWithIcon(
          'success',
          'Success',
          'Asset update submitted for review'
        );
        setLoading(false);
        setUpdated(true);
        // fetchSingleAsset();
      })
      .catch((error) => {
        openNotificationWithIcon(
          'error',
          `Failed: ${error.response.message}`,
          'Asset update failed'
        );
        setLoading(false);
        console.log(error, 'error called');
      });
  };

  const convertDate = (date: any) => {
    const datetime = new Date(date);
    return datetime.toLocaleDateString();
  };
  const openViewContracts = (contractData: [ContractType]) => {
    setAssetContracts(contractData);
    setOpenContractsModal(true);
  };

  const contractsAction = (data: any) => {
    if (data?.length >= 1) {
      return (
        <Button
          type="link"
          size="small"
          onClick={() => openViewContracts(data!)}
        >
          View Contracts
        </Button>
      );
    }
    return (
      <Tag color="volcano" key={1}>
        No Contract
      </Tag>
    );
  };

  const viewSingleCustomer = (customer: string, asset: string) => {
    sessionStorage.setItem('customer', customer);
    navigate(`/ncr/customers/${customer}/assets/${asset}`);
  };

  return (
    <Row
      gutter={20}
      className="h-full"
      style={{ display: 'flex', flexWrap: 'wrap' }}
    >
      {contextHolder}
      <Col xs={24} xl={24}>
        <div className="asset-cta-toolbar">
          <div className="asset-action-buttons">
            <div className="asset-actions">
              <Button
                className="updateAssetButton"
                type="primary"
                size="large"
                onClick={() => setOpenUpdateAssetModal(true)}
              >
                Update Asset
              </Button>
              <Button
                className="updateAssetButton"
                type="primary"
                size="large"
                onClick={() => setOpenRetireAssetModal(true)}
              >
                Retire Asset
              </Button>
            </div>
          </div>
        </div>
      </Col>
      <Col xs={24} xl={4}>
        <Card title="Asset Information">
          <ul className="AssetPropsList">
            <li>
              <p>
                <span>Active: </span>
                {singleAsset?.active ? (
                  <Tag color="green">Active</Tag>
                ) : (
                  <Tag color="red">Inactive</Tag>
                )}
              </p>
            </li>
            <li>
              <p>
                {' '}
                <span>Status: </span>
                {statusUtil(singleAsset?.status!)}
              </p>
            </li>
            <li className="view-customer">
              <p>
                <span>Customer: </span>
                <Button
                  type="link"
                  size="small"
                  onClick={() =>
                    viewSingleCustomer(
                      singleAsset?.customer?.id!,
                      singleAsset?.id!
                    )
                  }
                >
                  View Customer
                </Button>
              </p>
            </li>
            <li>
              <p>
                <span>Contracts: </span>
                {contractsAction(singleAsset?.contracts)}
              </p>
            </li>

            <li>
              <p>
                <span>Item Instance: </span>
                {singleAsset?.itemInstance}
              </p>
            </li>
            <li>
              <p>
                <span>Manufacturer: </span>
                {singleAsset?.manufacturer}
              </p>
            </li>
            <li>
              <p>
                <span>Product ID: </span>
                {singleAsset?.productId}
              </p>
            </li>
            <li>
              <p>
                <span>Serial Number: </span>
                {singleAsset?.serialNbr}
              </p>
            </li>
            <li>
              <p>
                <span>Software Key ID: </span>
                {singleAsset?.softwareKeyId}
              </p>
            </li>
            <li>
              <p>
                <span>Owner: </span>
                {singleAsset?.owner}
              </p>
            </li>
            <li>
              <p>
                <span>Address: </span>
                {singleAsset?.site?.addressLine1}, {singleAsset?.site?.city},{' '}
                {singleAsset?.site?.state},{singleAsset?.site?.postalCode},{' '}
                {singleAsset?.site?.country}
              </p>
            </li>
            <li>
              <p>
                <span>Retired: </span>
                {singleAsset?.retired ? 'True' : 'False'}
              </p>
            </li>

            <li>
              <p>
                <span>Created: </span>
                {convertDate(singleAsset?.createdAt)}
              </p>
            </li>
            <li>
              <p>
                <span>Last Updated: </span>
                {convertDate(singleAsset?.updatedAt)}
              </p>
            </li>
          </ul>
        </Card>
      </Col>
      <Col xs={24} xl={20}>
        <Tabs
          defaultActiveKey="action-required"
          className="custom-tabs"
          onTabClick={(key) => onChange(key)}
          items={items}
          activeKey={current}
        />
        <br />
      </Col>
      <Drawer
        title="Update Asset"
        open={openUpdateAssetModal}
        placement="right"
        size="large"
        closable
        onClose={() => setOpenUpdateAssetModal(false)}
        footer={[
          <Button key="back" size="large" onClick={() => emptyFieldsOnCancel()}>
            Cancel
          </Button>,
          <Button
            style={{ marginLeft: '10px' }}
            key="submit"
            type="primary"
            size="large"
            htmlType="submit"
            disabled={!isValid}
            form="updateAsset"
          >
            Update Asset
          </Button>,
        ]}
      >
        <form id="updateAsset" onSubmit={handleSubmit(updateAsset)}>
          <Form.Item
            label={
              <span>
                <span>Manufacturer</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="manufacturer"
              control={control}
              rules={{ required: true }}
              defaultValue={singleAsset?.manufacturer}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter manufacturer"
                  aria-required="true"
                />
              )}
            />
            {errors.manufacturer?.type === 'required' && (
              <p role="alert">Manufacturer is required</p>
            )}
          </Form.Item>
          <Form.Item
            label={
              <span>
                <span>Item Instance</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="itemInstance"
              control={control}
              defaultValue={singleAsset?.itemInstance}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter item instance"
                  aria-required="true"
                />
              )}
            />
            {errors.itemInstance?.type === 'required' && (
              <p role="alert">Item Instance is required</p>
            )}
          </Form.Item>
          <Form.Item
            label={
              <span>
                <span>Asset Type</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="assetType"
              control={control}
              defaultValue={singleAsset?.assetType}
              rules={{ required: true }}
              render={({ field }) => (
                <Select {...field} placeholder="Select Asset Type">
                  <Select.Option value="ATM">ATM</Select.Option>
                </Select>
              )}
            />
            {errors.assetType?.type === 'required' && (
              <p role="alert">Asset Type is required</p>
            )}
          </Form.Item>

          <Form.Item
            label={
              <span>
                <span>Software Key ID</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="softwareKeyId"
              control={control}
              defaultValue={singleAsset?.softwareKeyId}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Software Key ID"
                  aria-required="true"
                />
              )}
            />
            {errors.softwareKeyId?.type === 'required' && (
              <p role="alert">Software Key ID is required</p>
            )}
          </Form.Item>
          <Form.Item label="Retired" hidden>
            <Input
              value={singleAsset?.retired === false ? 'false' : 'true'}
              hidden
            />
          </Form.Item>
          <Form.Item
            label={
              <span>
                <span>Product ID</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="productId"
              control={control}
              defaultValue={singleAsset?.productId}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  disabled
                  placeholder="Enter Product ID"
                  aria-required="true"
                />
              )}
            />
            {errors.productId?.type === 'required' && (
              <p role="alert">Product ID is required</p>
            )}
          </Form.Item>
          <Form.Item
            label={
              <span>
                <span>Serial Number</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="serialNbr"
              control={control}
              defaultValue={singleAsset?.serialNbr}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  disabled
                  placeholder="Enter Serial Number"
                  aria-required="true"
                />
              )}
            />
            {errors.serialNbr?.type === 'required' && (
              <p role="alert">Serial Number is required</p>
            )}
          </Form.Item>
          <Form.Item
            label={
              <span>
                <span>Owner</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="owner"
              defaultValue={singleAsset?.owner}
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Owner"
                  aria-required="true"
                />
              )}
            />
            {errors.owner?.type === 'required' && (
              <p role="alert">Owner is required</p>
            )}
          </Form.Item>
          <Form.Item
            label={
              <span>
                <span>Status</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="status"
              defaultValue={singleAsset?.status}
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Input {...field} disabled placeholder="Enter Status" />
              )}
            />
            {errors.status?.type === 'required' && (
              <p role="alert">Status is required</p>
            )}
          </Form.Item>
          <Form.Item
            label={
              <span>
                <span>Asset Active</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="active"
              defaultValue={singleAsset?.active!.toString()}
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Select {...field} placeholder="Select Active">
                  <Select.Option value="true">True</Select.Option>
                  <Select.Option value="false">False</Select.Option>
                </Select>
              )}
            />
            {errors.active?.type === 'required' && (
              <p role="alert">Active is required</p>
            )}
          </Form.Item>
          <Form.Item
            label={
              <span>
                <span>Site ID</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="site.id"
              control={control}
              defaultValue={singleAsset?.site?.id}
              rules={{ required: true }}
              render={({ field }) => (
                <div className="search-field">
                  <Input
                    {...field}
                    placeholder="Enter Site Number"
                    aria-required="true"
                    onClick={() => setOpenSearchModal(true)}
                  />
                  <Button
                    size="large"
                    type="primary"
                    onClick={() => setOpenSearchModal(true)}
                  >
                    Search
                  </Button>
                </div>
              )}
            />
            {errors.site?.type === 'required' && (
              <p role="alert">Site is required</p>
            )}
          </Form.Item>
        </form>
      </Drawer>
      <Modal
        title="Select Site "
        open={openSearchModal}
        onCancel={() => setOpenSearchModal(false)}
        width="80%"
        footer={[
          <Button
            key="back"
            size="large"
            onClick={() => setOpenSearchModal(false)}
          >
            Close
          </Button>,
        ]}
      >
        <ClientSitesTable
          tableAction={selectSiteForForm}
          siteSelector
          customerId={singleAsset?.customer?.id!}
          isCustomer
        />
      </Modal>
      <Modal
        title="Retire Asset"
        open={openRetireAssetModal}
        onCancel={() => setOpenRetireAssetModal(false)}
        footer={[
          <Button
            key="back"
            size="large"
            onClick={() => setOpenRetireAssetModal(false)}
          >
            Cancel
          </Button>,
          <Button
            key="submit"
            type="primary"
            size="large"
            danger
            loading={loadingDelete}
            onClick={() => deleteAsset()}
            disabled={!(pendingItems.length === 0)}
          >
            Retire Asset
          </Button>,
        ]}
      >
        <div>
          {pendingItems.length === 0 ? (
            <div>
              <CheckCircleOutlined
                style={{
                  fontSize: '40px',
                  color: 'green',
                  marginLeft: '215px',
                }}
              />
              <h1 style={{ fontSize: '15px', textAlign: 'center' }}>
                No pending tasks on this asset, able to safely retire
              </h1>
            </div>
          ) : (
            <AssetPendingTasks
              assetID={singleAsset?.id!}
              tab={current}
              getSingleAsset={fetchSingleAsset}
              updated={updated}
              singleAsset={singleAsset}
            />
          )}
          <br />
          <br />
          {pendingItems.length === 0 ? (
            <div>
              <h1 style={{ fontSize: '15px' }}>
                <ExclamationCircleOutlined
                  style={{ marginRight: '10px', color: 'red' }}
                />
                Are you sure you want to Remove these ATM(s)? This action will
                remove the selected ATMs and all associated information from the
                ledger. This action cannot be undone!
              </h1>
            </div>
          ) : (
            <div>
              <h1 style={{ fontSize: '15px' }}>
                <ExclamationCircleOutlined
                  style={{ marginRight: '10px', color: 'red' }}
                />
                Cannot retire this asset, there are still remaining pending
                tasks.
              </h1>
            </div>
          )}
        </div>
      </Modal>{' '}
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
            { id: 'contractNbr', value: 'Contract Number' },
          ]}
        />
      </Modal>
    </Row>
  );
};

export default SingleAsset;
