/* eslint-disable react/jsx-props-no-spreading */
/* eslint-disable react/jsx-boolean-value */
import React, { useState, useEffect } from 'react';

import {
  Row,
  Col,
  Button,
  Drawer,
  Select,
  Form,
  Input,
  notification,
  Modal,
  TablePaginationConfig,
  Radio,
  RadioChangeEvent,
  Checkbox,
} from 'antd';
import { FilterValue } from 'antd/lib/table/interface';
// eslint-disable-next-line import/no-extraneous-dependencies
import { useForm, Controller, useFieldArray } from 'react-hook-form';
import { useNavigate } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { AssetType } from '../../../models/AssetType';
import ClientSitesTable from '../../NCRClient/ClientSitesTable/ClientSitesTable';
import SiteSelector from '../../SiteSelector/SiteSelector';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';
import './NCRAssets.scss';

type NotificationType = 'success' | 'info' | 'warning' | 'error';
interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}
const NCRAssets = () => {
  const [addNewAssetOpen, setAddNewAssetOpen] = useState(false);
  const [successfulAssetCreation, setSuccessfulAssetCreation] = useState(false);
  const [errorAssetCreation, setErrorAssetCreation] = useState(false);
  const [loading, setLoading] = useState(false);
  const [createLoading, setCreateLoading] = useState(false);
  const [newAsset, setNewAsset] = useState<AssetType>();
  const [data, setData] = useState<AssetType[]>();
  const [api, contextHolder] = notification.useNotification();
  const [customers, setCustomers] = useState<any>();
  const [openSearchModal, setOpenSearchModal] = useState(false);
  const navigate = useNavigate();
  const axiosPrivate = useAxiosPrivate();
  const [selectedSite, setSelectedSite] = useState<any>();

  const {
    setValue,
    handleSubmit,
    control,
    reset,
    formState: { errors, isSubmitSuccessful },
  } = useForm({
    defaultValues: {
      assetType: 'ATM',
      serialNbr: '',
      itemInstance: '',
      productId: '',
      manufacturer: '',
      softwareKeyId: '',
      owner: '',
      scanLatitude: '',
      scanLongitude: '',
      retired: false,
      active: true,
      customer: {
        id: '',
      },
      site: {
        id: '',
      },
      serviceProvider: {
        id: '',
      },
    },
  });

  const emptyFieldsOnCancel = () => {
    reset();
    setAddNewAssetOpen(!addNewAssetOpen);
  };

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

  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });

  const onCreateAsset = async (assetData: any) => {
    setCreateLoading(true);
    axiosPrivate({
      method: 'POST',
      url: '/assets',
      data: assetData,
    })
      .then((response) => {
        openNotificationWithIcon(
          'success',
          'Success',
          'Asset created successfully'
        );
        setCreateLoading(false);
        setAddNewAssetOpen(!addNewAssetOpen);
      })
      .catch((error) => {
        console.log(error?.response.data);
        if (error.response.data.status === 400) {
          openNotificationWithIcon(
            'error',
            `Error please check your form fields`,
            'Asset creation failed'
          );
        } else {
          openNotificationWithIcon(
            'error',
            `${error?.response.data.message}`,
            'Asset creation failed'
          );
        }
        setCreateLoading(false);
      });
  };

  const getSingleAssetView = (assetID: string) => {
    navigate(`/ncr/assets/${assetID}`);
  };

  const fetchCustomers = async (search: string, pageParams: any) => {
    try {
      axiosPrivate({
        method: 'GET',
        url: '/customers',
        params: {
          page: pageParams.current - 1,
          size: pageParams.pageSize,
        },
      }).then((response) => {
        setCustomers(response.data);
        setLoading(false);
        setTableParams({
          pagination: {
            current: pageParams.current,
            pageSize: pageParams.pageSize,
            total: Number(response.headers['x-total-count']),
          },
        });
      });
    } catch (error: any) {
      console.log(error);
      setLoading(false);
    }
  };

  const setSelectedSiteAction = (site: any) => {
    setSelectedSite(site.id);
    setNewAsset({
      ...newAsset!,
      site: {
        ...site.id,
        id: site,
      },
    });
    setOpenSearchModal(false);
  };

  useEffect(() => {
    fetchCustomers('', tableParams.pagination);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const selectSiteForForm = (id: string) => {
    console.log(id, 'id');
    setSelectedSite(id);
    setOpenSearchModal(false);
    setValue('site.id', id, { shouldValidate: true });
  };

  return (
    <Row gutter={16}>
      <Col span={24}>
        <div className="cta-toolbar">
          <Button
            type="primary"
            onClick={() => setAddNewAssetOpen(!addNewAssetOpen)}
          >
            Create New Asset
          </Button>
        </div>
      </Col>

      <Col span={24}>
        <NCRAssetTable
          tableAction={getSingleAssetView}
          tableTitle="Assets"
          isCustomer={false}
          searchFields={[
            { id: 'serviceMismatched=true', value: 'Revenue Leakage' },
            { id: 'status', value: 'Status' },
            { id: 'customerNbr', value: 'Customer Number' },
            { id: 'contractNbr', value: 'Contract Number' },
            { id: 'itemInstance', value: 'Item Instance' },
            { id: 'serialNbr', value: 'Serial Number' },
            { id: 'productId', value: 'Product ID' },
          ]}
        />
      </Col>
      <Drawer
        title="Create New Asset"
        placement="right"
        destroyOnClose
        closable
        onClose={() => setAddNewAssetOpen(!addNewAssetOpen)}
        size="large"
        open={addNewAssetOpen}
        footer={
          <>
            <Button onClick={() => emptyFieldsOnCancel()} type="default">
              Cancel
            </Button>
            <Button
              type="primary"
              htmlType="submit"
              form="createAsset"
              loading={createLoading}
              style={{ marginLeft: '10px' }}
            >
              Create Asset
            </Button>
          </>
        }
      >
        {contextHolder}

        <form id="createAsset" onSubmit={handleSubmit(onCreateAsset)}>
          <Form.Item
            label={
              <span>
                <span>Customer ID</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="customer.id"
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Select
                  {...field}
                  showSearch
                  placeholder="Select Customer"
                  optionFilterProp="children"
                  allowClear
                  filterOption={(input, option: any) =>
                    option?.children
                      .toLowerCase()
                      .indexOf(input.toLowerCase()) >= 0
                  }
                >
                  {customers?.map((customer: any) => (
                    <Select.Option key={customer.id} value={customer.id}>
                      {customer.customerName}
                    </Select.Option>
                  ))}
                </Select>
              )}
            />
            {errors.customer?.id?.type === 'required' && (
              <p role="alert">Customer is required</p>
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
              rules={{ required: true, minLength: 3 }}
              render={({ field }) => (
                <Input
                  {...field}
                  type="number"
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
                <span>Product ID</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="productId"
              control={control}
              rules={{ required: true, pattern: /^[0-9]*$/, minLength: 3 }}
              render={({ field }) => (
                <Input
                  {...field}
                  type="number"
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
                <span>Item Instance</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="itemInstance"
              control={control}
              rules={{ required: true, minLength: 3 }}
              render={({ field }) => (
                <Input
                  {...field}
                  type="number"
                  placeholder="Enter Item Instance"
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
                <span>Manufacturer</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="manufacturer"
              control={control}
              rules={{ required: true }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Manufacturer Name"
                  aria-required="true"
                />
              )}
            />
            {errors.manufacturer?.type === 'required' && (
              <p role="alert">Manufacturer Name is required</p>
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
          <Form.Item label="Asset Type">
            <Controller
              name="assetType"
              control={control}
              rules={{ required: false }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Asset Type"
                  aria-required="true"
                  value="ATM"
                />
              )}
            />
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
          <Form.Item label="Scan Latitude">
            <Controller
              name="scanLatitude"
              control={control}
              rules={{ required: false }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Scan Latitude"
                  aria-required="true"
                />
              )}
            />
          </Form.Item>
          <Form.Item label="Scan Longitude">
            <Controller
              name="scanLongitude"
              control={control}
              rules={{ required: false }}
              render={({ field }) => (
                <Input
                  {...field}
                  placeholder="Enter Scan Longitude"
                  aria-required="true"
                />
              )}
            />
          </Form.Item>
          <Form.Item
            label={
              <span>
                <span>Retired</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="retired"
              control={control}
              defaultValue
              rules={{ required: true }}
              render={({ field }) => (
                <Select {...field} placeholder="Select Retired">
                  <Select.Option value="true">True</Select.Option>
                  <Select.Option value="false">False</Select.Option>
                </Select>
              )}
            />
          </Form.Item>
          <Form.Item
            label={
              <span>
                <span>Active</span>
                <span style={{ color: '#FF0000' }}> * </span>
              </span>
            }
          >
            <Controller
              name="active"
              control={control}
              defaultValue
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
        </form>
      </Drawer>
      <Modal
        title="Select Site"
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
        <ClientSitesTable tableAction={selectSiteForForm} siteSelector />
      </Modal>
    </Row>
  );
};

export default NCRAssets;
