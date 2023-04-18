/* eslint-disable react/jsx-props-no-spreading */
/* eslint-disable react/jsx-boolean-value */
import React, { useState, useEffect } from 'react';

import { InboxOutlined } from '@ant-design/icons';
import {
  Tag,
  UploadProps,
  Row,
  Col,
  Button,
  Drawer,
  Select,
  Form,
  Input,
  notification,
  List,
  Modal,
  Radio,
  RadioChangeEvent,
} from 'antd';
import { ColumnsType } from 'antd/lib/table';
import { useNavigate } from 'react-router-dom';

import AssetsService from '../../../APIServices/AssetsService';
import CustomerService from '../../../APIServices/CustomerService';
import SiteService from '../../../APIServices/SiteService';
import states from '../../../assets/dataStates';
import { useClient } from '../../../Context/ClientContextProvider';
import { AssetType } from '../../../models/AssetType';
import SiteSelector from '../../SiteSelector/SiteSelector';
import NCRAssetTable from '../NCRAssetTable/NCRAssetTable';
import './NCRAssets.scss';
import NCRCustomerTable from '../NCRCustomerTable/NCRCustomerTable';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const NCRAssets = () => {
  const [addNewAssetOpen, setAddNewAssetOpen] = useState(false);
  const [successfulAssetCreation, setSuccessfulAssetCreation] = useState(false);
  const [errorAssetCreation, setErrorAssetCreation] = useState(false);
  const [loading, setLoading] = useState(false);
  const [createLoading, setCreateLoading] = useState(false);
  const [newAsset, setNewAsset] = useState<AssetType>();
  const [data, setData] = useState<AssetType[]>();
  const [api, contextHolder] = notification.useNotification();
  const [tableParams, setTableParams] = useState<any>();
  const [customers, setCustomers] = useState<any>();
  const [sites, setSites] = useState<any>();
  const [openSearchModal, setOpenSearchModal] = useState(false);
  const navigate = useNavigate();
  const { singleClient } = useClient();
  const [selectedSite, setSelectedSite] = useState<any>();
  const [radioActiveValue, setRadioActiveValue] = useState<boolean>();
  const [radioRetiredValue, setRadioRetiredValue] = useState<boolean>();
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

  const fetchAssetTableData = async () => {
    try {
      const response = await AssetsService.getAssets();
      setData(response.data);
      setTableParams(response.headers);
    } catch (error: any) {
      console.log(error);
    }
  };

  useEffect(() => {
    // fetchAssetTableData();
  }, []);

  const onCreateAsset = async () => {
    setCreateLoading(true);
    console.log(newAsset);
    try {
      const response = await AssetsService.createNewAsset(newAsset!);
      setSuccessfulAssetCreation(true);
      openNotificationWithIcon(
        'success',
        'Success',
        'Asset created successfully'
      );
      setCreateLoading(false);
      setAddNewAssetOpen(!addNewAssetOpen);
      fetchAssetTableData();
      return response;
    } catch (error: any) {
      console.log(error?.response.data);
      setErrorAssetCreation(true);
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
      return error;
    }
  };

  const getSingleAssetView = (assetID: string) => {
    navigate(`/ncr/assets/${assetID}`);
  };

  const fetchCustomers = async (search: string) => {
    try {
      const response = await CustomerService.getCustomers();
      setCustomers(response.data);
      return response.data;
    } catch (error: any) {
      console.log(error);
    }
  };

  const fetchSites = async (search: string) => {
    try {
      const response = await SiteService.getSites();
      setSites(response.data);
      return response.data;
    } catch (error: any) {
      console.log(error);
    }
  };
  const setSelectedSiteAction = (site: any) => {
    setSelectedSite(site.id);
    setNewAsset({
      ...newAsset!,
      site: {
        ...sites.id,
        id: site,
      },
    });
    setOpenSearchModal(false);
  };

  useEffect(() => {
    fetchCustomers('');
    fetchSites('');
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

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
          tableData={data!}
          tableAction={getSingleAssetView}
          tableTitle="Assets"
          searchFields={[
            { id: 'actionRequired=true', value: 'Action Required' },
            { id: 'status', value: 'Status' },
            { id: 'customerId', value: 'Customer ID' },
            { id: 'contractNbr', value: 'Contract Number' },
            { id: 'serialNbr', value: 'Serial Number' },
            { id: 'productNbr', value: 'Product Number' },
          ]}
        />
      </Col>
      <Drawer
        title="Create New Asset"
        placement="right"
        closable
        onClose={() => setAddNewAssetOpen(!addNewAssetOpen)}
        size="large"
        open={addNewAssetOpen}
        footer={
          <>
            <Button
              onClick={() => setAddNewAssetOpen(!addNewAssetOpen)}
              type="default"
            >
              Cancel
            </Button>
            <Button
              onClick={() => onCreateAsset()}
              loading={createLoading}
              type="primary"
              style={{ marginLeft: '10px' }}
            >
              Initialize ATM
            </Button>
          </>
        }
      >
        {contextHolder}

        <Form>
          <Form.Item label="Customer ID">
            <Select
              showSearch
              placeholder="Select Customer"
              optionFilterProp="children"
              filterOption={(input, option: any) =>
                option?.children.toLowerCase().indexOf(input.toLowerCase()) >= 0
              }
              onChange={(value) => {
                setNewAsset({
                  ...newAsset!,
                  customer: {
                    ...newAsset?.customer,
                    id: value,
                  },
                });
              }}
            >
              {customers?.map((customer: any) => (
                <Select.Option key={customer.id} value={customer.id}>
                  {customer.customerName}
                </Select.Option>
              ))}
            </Select>
          </Form.Item>
          <Form.Item label="Manufacturer">
            <Input
              placeholder="Enter Manufacturer Name"
              value={newAsset?.manufacturer}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, manufacturer: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Item Instance">
            <Input
              placeholder="Enter Item Instance"
              value={newAsset?.itemInstance}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, itemInstance: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Asset Type">
            <Select
              placeholder="Select Asset Type"
              value={newAsset?.assetType}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, assetType: 'ATM' });
              }}
            >
              <Select.Option value="ATM">ATM</Select.Option>
            </Select>
          </Form.Item>
          {/* <Form.Item label="Geo Tag">
            <Input
              placeholder="Enter Geo Tag"
              value={newAsset?.geotag}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, geotag: e.target.value });
              }}
            />
          </Form.Item> */}
          <Form.Item label="Software Key ID">
            <Input
              placeholder="Enter Software Key ID"
              value={newAsset?.softwareKeyId}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, softwareKeyId: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Retired" hidden>
            <Input
              value={newAsset?.retired === false ? 'false' : 'true'}
              hidden
            />
          </Form.Item>

          <Form.Item label="Product ID">
            <Input
              placeholder="Product ID"
              value={newAsset?.productId}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, productId: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Serial Number">
            <Input
              placeholder="Enter Serial Number"
              value={newAsset?.serialNbr}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, serialNbr: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Owner">
            <Input
              placeholder="Enter Owner"
              value={newAsset?.owner}
              onChange={(e) => {
                setNewAsset({
                  ...newAsset!,
                  owner: e.target.value,
                  retired: false,
                });
              }}
            />
          </Form.Item>
          <Form.Item label="Site">
            <div className="search-field">
              <Input
                placeholder="Enter Site Number"
                value={newAsset?.site?.id}
                status={
                  errorAssetCreation || newAsset?.site?.id === '' ? 'error' : ''
                }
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
          </Form.Item>
          <Form.Item label="Active">
            <Radio.Group
              onChange={(e) => {
                setRadioActiveValue(e.target.value);
                setNewAsset({
                  ...newAsset!,
                  active: e.target.value,
                });
              }}
              value={radioActiveValue}
            >
              <Radio value={true} defaultChecked={false}>
                True
              </Radio>
              <Radio value={false} defaultChecked={false}>
                False
              </Radio>
            </Radio.Group>
          </Form.Item>
          <Form.Item label="Retired">
            <Radio.Group
              onChange={(e) => {
                setRadioRetiredValue(e.target.value);
                setNewAsset({
                  ...newAsset!,
                  retired: e.target.value,
                });
              }}
              value={radioRetiredValue}
            >
              <Radio value={true} defaultChecked={false}>
                True
              </Radio>
              <Radio value={false} defaultChecked={false}>
                False
              </Radio>
            </Radio.Group>
          </Form.Item>
        </Form>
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
        <SiteSelector
          onSiteSelect={setSelectedSiteAction}
          selectedSite={selectedSite}
        />
      </Modal>
    </Row>
  );
};

export default NCRAssets;
