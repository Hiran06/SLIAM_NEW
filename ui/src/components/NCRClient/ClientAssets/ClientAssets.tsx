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
import AssetsService from '../../../APIServices/AssetsService';
import states from '../../../assets/dataStates';
import { useClient } from '../../../Context/ClientContextProvider';
import { AssetType } from '../../../models/AssetType';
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
  const { singleClient } = useClient();
  const [addNewAssetOpen, setAddNewAssetOpen] = useState(false);
  const [successfulAssetCreation, setSuccessfulAssetCreation] = useState(false);
  const [dropdownItems, setDropdownItems] = useState([
    'Initialized',
    'Active',
    'Pending Approval',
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
  const [errorAssetCreation, setErrorAssetCreation] = useState(false);
  const [loadingButton, setLoadingButton] = useState(false);
  const [newAsset, setNewAsset] = useState<AssetType>();
  const [clientAssetID, setClientAssetID] = useState<string>();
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
      const response = await AssetsService.getAssetByCustomerID(
        singleClient?.id as string
      );
      setData(response.data);
    } catch (error: any) {
      setData([]);
      console.log(error);
    }
  };

  useEffect(() => {
    fetchAssetTableData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const convertDate = (d: string) => {
    const p = d.split('/');
    return +(p[2] + p[1] + p[0]);
  };

  const getSingleAssetView = (assetID: string) => {
    navigate(`${assetID}`);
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

    // {
    //   title: 'Geotag',
    //   dataIndex: 'geotag',
    //   key: 'geotag',
    // },

    {
      title: 'Contract',
      dataIndex: 'contract',
      key: 'contract',
      render: (text, { contract }) => <span>{contract?.contractNbr}</span>,
    },

    {
      title: 'Created At',
      dataIndex: 'createdAt',
      key: 'createdAt',
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
      sorter: (a, b) => convertDate(a.createdAt!) - convertDate(b.createdAt!),
    },
    {
      title: 'Updated At',
      dataIndex: 'updatedAt',
      key: 'updatedAt',
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
      sorter: (a, b) => convertDate(a.updatedAt!) - convertDate(b.updatedAt!),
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
      onFilter: (value: string, record) => record.status.startsWith(value),
      render: (text, { status }) => {
        let color = 'green';
        if (status === 'Rejected') {
          color = 'volcano';
        }
        if (status === 'Pending') {
          color = 'yellow';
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
      render: (_, record) => (
        <Space size="middle">
          <Button
            type="primary"
            size="small"
            onClick={() => getSingleAssetView(record.id!)}
          >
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
      setLoadingButton(false);
      const response = await AssetsService.createNewAsset(newAsset!);
      console.log(response);
      setAddNewAssetOpen(false);
      openNotificationWithIcon(
        'success',
        'Success',
        'Asset created successfully'
      );

      fetchAssetTableData();
      return response;
    } catch (error) {
      setLoadingButton(false);
      openNotificationWithIcon('error', 'Failed', 'Asset creation failed');
      return error;
    }
  };

  return (
    <Row gutter={16}>
      <Col span={24}>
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
        {contextHolder}

        <Form>
          <Form.Item label="Customer ID">
            <Input
              placeholder="Enter Customer Number"
              value={newAsset?.customer?.id}
              onChange={(e) => {
                setNewAsset({
                  ...newAsset!,
                  customer: {
                    ...newAsset?.customer,
                    id: e.target.value,
                  },
                });
              }}
            />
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
          {/* <Form.Item label="Contract">
            <Input
              placeholder="Enter Contract ID"
              value={newAsset?.contract}
              onChange={(e) => {
                setNewAsset({ ...newAsset!, contract: e.target.value });
              }}
            />
          </Form.Item> */}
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
