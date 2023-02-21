/* eslint-disable react/jsx-props-no-spreading */
import React, { useState, useEffect } from 'react';

import { CloseOutlined, InboxOutlined } from '@ant-design/icons';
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
  Radio,
  Alert,
  Divider,
  Upload,
  message,
  notification,
  Space,
} from 'antd';
import { ColumnsType } from 'antd/lib/table';
import { useNavigate } from 'react-router-dom';

import SingleAssetClient from './SingleAssetClient';
import states from '../../../assets/dataStates';
import { AssetType } from '../../../models/AssetType';
import AssetsService from '../../../services/AssetsService';
import NCRAssetTable from '../../NCR/NCRAssetTable/NCRAssetTable';

const { Dragger } = Upload;

const props: UploadProps = {
  name: 'file',
  multiple: false,
  accept: '.csv',
  action: 'https://www.mocky.io/v2/5cc8019d300000980a055e76',
  onChange(info) {
    const { status } = info.file;
    if (status !== 'uploading') {
      console.log(info.file, info.fileList);
    }
    if (status === 'done') {
      message.success(`${info.file.name} file uploaded successfully.`);
    } else if (status === 'error') {
      message.error(`${info.file.name} file upload failed.`);
    }
  },
  onDrop(e) {
    console.log('Dropped files', e.dataTransfer.files);
  },
};

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const ClientAssets = () => {
  const [addNewAssetOpen, setAddNewAssetOpen] = useState(false);
  const [successfulAssetCreation, setSuccessfulAssetCreation] = useState(false);
  const [errorAssetCreation, setErrorAssetCreation] = useState(false);
  const [loadingButton, setLoadingButton] = useState(false);
  const [newAsset, setNewAsset] = useState<AssetType>();
  const [clientAssetID, setClientAssetID] = useState<string>();
  const clientID: string = window.location.pathname.split('/').pop()!;
  const [data, setData] = useState<AssetType[]>();
  const [singleAssetSelected, setSingleAssetSelected] =
    useState<boolean>(false);
  const ref = React.useRef(null);

  const [api, contextHolder] = notification.useNotification();
  const navigate = useNavigate();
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
    } catch (error: any) {
      console.log(error);
    }
  };

  useEffect(() => {
    fetchAssetTableData();
  }, []);

  const getSingleAssetView = (customerID: string, assetID: string) => {
    setClientAssetID(assetID);
    setSingleAssetSelected(true);
  };

  const columns: ColumnsType<AssetType> = [
    // {
    //   title: 'Item Instance',
    //   dataIndex: 'itemInstance',
    //   key: 'itemInstance',
    //   render: (text) => <p>{text}</p>,
    // },
    {
      title: 'Product ID',
      dataIndex: 'productId',
      key: 'productId',
    },
    {
      title: 'Manufacturer',
      dataIndex: 'manufacturer',
      key: 'manufacturer',
    },

    {
      title: 'Serial Number',
      dataIndex: 'serialNbr',
      key: 'serialNbr',
    },
    // {
    //   title: 'Software Key Id',
    //   dataIndex: 'softwareKeyId',
    //   key: 'softwareKeyId',
    // },
    {
      title: 'Owner',
      dataIndex: 'owner',
      key: 'owner',
    },
    // {
    //   title: 'Geotag',
    //   dataIndex: 'geotag',
    //   key: 'geotag',
    // },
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
      title: 'Contract',
      dataIndex: 'contract',
      key: 'contract',
    },
    {
      title: 'Status',
      key: 'status',
      dataIndex: 'status',
      render: (text, { status }) => {
        let color = 'green';
        if (status === 'pending approval') {
          color = 'volcano';
        }
        if (status === 'service change') {
          color = 'yellow';
        }
        return (
          <Tag color={color} key={status}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'Created At',
      dataIndex: 'createdAt',
      key: 'createdAt',
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
    },
    {
      title: 'Updated At',
      dataIndex: 'updatedAt',
      key: 'updatedAt',
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
    },
    {
      title: 'Active',
      dataIndex: 'active',
      key: 'active',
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
      render: (_, record) => (
        <Space size="middle">
          <Button onClick={() => getSingleAssetView(record.owner!, record.id!)}>
            View
          </Button>
        </Space>
      ),
    },
  ];

  const onCreateAsset = async () => {
    setLoadingButton(true);
    // setNewAsset({ ...newAsset!, owner: clientID });
    try {
      const response = await AssetsService.createNewAsset(newAsset!);
      console.log(response);
      setSuccessfulAssetCreation(true);
      openNotificationWithIcon(
        'success',
        'Success',
        'Asset created successfully'
      );
      setLoadingButton(false);
      fetchAssetTableData();
    } catch (error) {
      setErrorAssetCreation(true);
      openNotificationWithIcon('error', 'Failed', 'Asset creation failed');
      setLoadingButton(false);
    }
  };

  return (
    <Row gutter={16}>
      <Col span={24}>
        {!singleAssetSelected && (
          <>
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
            <NCRAssetTable tableData={data!} columnParams={columns} />
          </>
        )}

        {singleAssetSelected && (
          <div className="single-asset-view-container">
            <Button
              className="close-asset-view-btn"
              type="default"
              onClick={() => setSingleAssetSelected(false)}
              icon={<CloseOutlined />}
            >
              Close
            </Button>
            <SingleAssetClient clientAssetID={clientAssetID!} />
          </div>
        )}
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
              loading={loadingButton}
              type="primary"
              style={{ marginLeft: '10px' }}
            >
              Initialize ATM
            </Button>
          </>
        }
      >
        {successfulAssetCreation && (
          <>
            {contextHolder}
            <br />
          </>
        )}

        <Form>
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
          <Form.Item label="Geo Tag">
            <Input
              placeholder="Enter Geo Tag"
              value={newAsset?.geotag}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, geotag: e.target.value });
              }}
            />
          </Form.Item>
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
                setNewAsset({ ...newAsset!, owner: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Contract">
            <Input
              placeholder="Enter Contract ID"
              value={newAsset?.contract}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, contract: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Status">
            <Input
              placeholder="Enter Status"
              value={newAsset?.status}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, status: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Geo Tag">
            <Input
              placeholder="Enter Geo Tag"
              value={newAsset?.geotag}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, geotag: e.target.value });
              }}
            />
          </Form.Item>
          <Form.Item label="Expected Address">
            <Input
              placeholder="Address 1"
              value={newAsset?.addressLine1}
              onChange={(e) =>
                setNewAsset({
                  ...newAsset!,
                  addressLine1: e.target.value,
                })
              }
            />
            <Input
              placeholder="City"
              value={newAsset?.city}
              onChange={(e) =>
                setNewAsset({
                  ...newAsset!,
                  city: e.target.value,
                })
              }
            />
            <Select
              placeholder="State"
              value={newAsset?.state}
              onChange={(e) =>
                setNewAsset({
                  ...newAsset!,
                  state: e,
                })
              }
            >
              {states.map((state: any) => (
                <Select.Option
                  key={state.abbreviation}
                  value={state.abbreviation}
                >
                  {state.name}
                </Select.Option>
              ))}
            </Select>
            <Input
              placeholder="Zip Code"
              value={newAsset?.postalCode}
              onChange={(e) =>
                setNewAsset({
                  ...newAsset!,
                  postalCode: e.target.value,
                })
              }
            />
            <Input
              placeholder="Province"
              value={newAsset?.province}
              onChange={(e) =>
                setNewAsset({
                  ...newAsset!,
                  province: e.target.value,
                })
              }
            />
            <Input
              placeholder="Country"
              value={newAsset?.country}
              onChange={(e) =>
                setNewAsset({
                  ...newAsset!,
                  country: e.target.value,
                })
              }
            />
          </Form.Item>
          {/* <Form.Item label="Contract">
            <Input
              placeholder="Enter Contract Number"
              value={newAsset?.contract}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, contract: e.target.value });
              }}
            />
          </Form.Item> */}

          {/* <Form.Item label="Expected Address">
            <Input placeholder="Address 1" />
            <Input placeholder="Address 2" />
            <Input placeholder="City" />
            <Select placeholder="State">
              <Select.Option value="1">State</Select.Option>
              <Select.Option value="2">Option 2</Select.Option>
              <Select.Option value="3">Option 3</Select.Option>
            </Select>
            <Input placeholder="Zip" />
          </Form.Item> */}
          {/* <Form.Item label="Currently at destination?">
            <Radio.Group>
              <Radio value="1">Yes</Radio>
              <Radio value="2">No</Radio>
            </Radio.Group>
          </Form.Item> */}
          <Form.Item label="Is it active">
            <Radio.Group
              onChange={(e) =>
                setNewAsset({ ...newAsset!, active: e.target.value })
              }
            >
              <Radio value="true">Yes</Radio>
              <Radio value="false">No</Radio>
            </Radio.Group>
          </Form.Item>
        </Form>
        {/* <Divider>or </Divider>
         <h3>Upload ATM</h3>
        <p>
          Upload a CSV file with the following headers: Manufacturer, Product
          ID, Serial Number, Service Provider, Expected Address, Currently at
          destination?
        </p>
        <Dragger {...props} height={200}>
          <p className="ant-upload-drag-icon">
            <InboxOutlined />
          </p>
          <p className="ant-upload-text">
            Click or drag file to this area to upload
          </p>
          <p className="ant-upload-hint">
            Support for a single or bulk upload. Strictly prohibit from
            uploading company data or other band files
          </p>
        </Dragger> */}
      </Drawer>
    </Row>
  );
};

export default ClientAssets;
