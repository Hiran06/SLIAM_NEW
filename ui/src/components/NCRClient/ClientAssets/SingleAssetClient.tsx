import { useEffect, useState } from 'react';

import { useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Button,
  Card,
  Col,
  Row,
  Modal,
  Form,
  Input,
  Select,
  Drawer,
  Tabs,
  TabsProps,
  Tag,
  Skeleton,
} from 'antd';
// eslint-disable-next-line import/no-extraneous-dependencies
import { Controller, useForm } from 'react-hook-form';
import { useNavigate } from 'react-router-dom';

import './SingleAssetClient.scss';
import AssetService from '../../../APIServices/AssetService';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { useTagsWithColors } from '../../../hooks/useFlags';
import { ContractType } from '../../../models/ContractType';
import { samplePinDataObj } from '../../../models/PinDataType';
import { ServiceType } from '../../../models/ServiceType';
import { convertDate } from '../../../utils/ConvertDate';
import statusUtil from '../../../utils/statusUtil';
import AssetActionHistory from '../../AssetActionHistory/AssetActionHistory';
import AssetActions from '../../AssetActions/AssetActions';
import AssetLocationHistory from '../../AssetLocationHistory/AssetLocationHistory';
import NCRContractsTable from '../../NCR/NCRContractsTable/NCRContractsTable';
import NCRServicesTable from '../../NCR/NCRServicesTable/NCRServicesTable';
import ClientSitesTable from '../ClientSitesTable/ClientSitesTable';
import { useNotificationWithIcon } from '../../../hooks/useNotificationWithIcon';

const SingleAssetClient = () => {
  const [current, setCurrent] = useState('action-required');
  const [mapData, setMapData] = useState<samplePinDataObj[]>([]);
  const [openRetireAssetModal, setOpenRetireAssetModal] = useState(false);
  const [openUpdateAssetModal, setOpenUpdateAssetModal] = useState(false);
  const assetID: string = window.location.pathname.split('/').pop()!;
  const [successfulAlert, setSuccessfulAlert] = useState(false);
  const [errorAlert, setErrorAlert] = useState(false);
  const [loading, setLoading] = useState(false);
  const [loadingDelete, setLoadingDelete] = useState(false);
  const { openNotificationWithIcon, contextHolder } = useNotificationWithIcon();
  const [serviceData, setServiceData] = useState<ServiceType[]>();
  const [successfulAssetCreation, setSuccessfulAssetCreation] = useState(false);
  const [errorAssetCreation, setErrorAssetCreation] = useState(false);
  const contractID: string = window.location.pathname.split('/').pop()!;
  const [loadingServices, setLoadingServices] = useState(false);
  const [openContractsModal, setOpenContractsModal] = useState(false);
  const [assetContracts, setAssetContracts] = useState<ContractType[]>([]);
  const [siteModal, setSiteModal] = useState(false);
  const [selectedSite, setSelectedSite] = useState<any>();
  const queryClient = useQueryClient();
  const [updated, setUpdated] = useState(false);
  const navigate = useNavigate();
  const axiosPrivate = useAxiosPrivate();

  const {
    setValue,
    handleSubmit,
    control,
    formState: { errors, isSubmitSuccessful },
  } = useForm();

  const openViewContracts = (contractData: [ContractType]) => {
    setAssetContracts(contractData);
    setOpenContractsModal(true);
  };

  const onChange = (e: any) => {
    setCurrent(e.key);
  };

  const { data: singleAsset, isLoading } = useQuery({
    queryKey: ['singleAsset', assetID],
    queryFn: () =>
      axiosPrivate({
        method: 'GET',
        url: `/assets/${assetID}`,
      })
        .then((res) => {
          return res.data;
        })
        .catch((error) => {
          openNotificationWithIcon(
            'error',
            'Failed to get single asset',
            'Something went wrong please try again later or contact support'
          );
        }),
  });
  const tags = useTagsWithColors(singleAsset);
  const items: TabsProps['items'] = [
    {
      label: 'Action Required',
      key: 'action-required',
      children: <AssetActions singleAsset={singleAsset} />,
    },
    // {
    //   label: 'Pending Tasks',
    //   key: 'pending-tasks',
    //   children: <AssetPendingTasks assetId={singleAsset?.id!} />,
    // },
    {
      label: 'Service Contracts',
      key: 'asset-services',
      children: <NCRServicesTable tableData={singleAsset?.services!} />,
    },
    {
      label: 'Asset History',
      key: 'asset-history',
      children: <AssetActionHistory singleAsset={singleAsset!} />,
    },
    {
      label: 'Location History',
      key: 'location-history',
      children: <AssetLocationHistory singleAsset={singleAsset!} />,
    },
  ];

  const onUpdateAsset = async (data: any) => {
    try {
      const { data: response } = await AssetService.updateAsset(
        singleAsset.id,
        data
      );
      openNotificationWithIcon('success', 'Success', 'Asset update successful');
      queryClient.clear();
      return response;
    } catch (error) {
      openNotificationWithIcon('error', 'Failed', 'Asset update failed');
      throw error;
    }
  };

  useEffect(() => {
    setMapData(mapData);
  }, [mapData, setMapData]);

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

  const selectSiteForForm = (id: string) => {
    setSelectedSite(id);
    setSiteModal(false);
    setValue('site.id', id, { shouldValidate: true });
  };

  return (
    <Row gutter={20} className="h-full">
      {contextHolder}
      <Col span={24}>
        <div className="asset-cta-toolbar">
          <div className="asset-action-buttons">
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
      </Col>
      <Col span={4}>
        <Card
          title={
            <span className="text-2xl font-normal">Asset Information</span>
          }
        >
          {isLoading ? (
            <Skeleton />
          ) : (
            <ul className="AssetPropsList">
              <li>
                <p>
                  {' '}
                  <span>Asset Status: </span>
                  {statusUtil(singleAsset?.status!)}
                </p>
              </li>
              <li className="flag-tags">
                <p>
                  <span>Asset Flags: </span>
                  {tags.map((tag) => (
                    <Tag color={tag.color} key={tag.tag}>
                      {tag.text}
                    </Tag>
                  ))}
                </p>
              </li>
              <li>
                <p>
                  <span>Contracts: </span>
                  {singleAsset?.requireContract! ? (
                    <Tag color="volcano" key={1}>
                      Require New Contract
                    </Tag>
                  ) : (
                    contractsAction(singleAsset?.contracts)
                  )}
                </p>
              </li>
              <li>
                <p>
                  <span>ID: </span>
                  {singleAsset?.id}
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
              {/* <li>
                <p>
                  <span>Software Key ID: </span>
                  {singleAsset?.softwareKeyId}
                </p>
              </li>
              <li>
                <p>
                  <span>Address: </span>
                  {singleAsset?.site?.addressLine1}, {singleAsset?.site?.city},{' '}
                  {singleAsset?.site?.state},{singleAsset?.site?.postalCode},{' '}
                  {singleAsset?.site?.country}
                </p>
              </li> */}
              <li>
                <p>
                  <span>Retired: </span>
                  {singleAsset?.retired ? 'True' : 'False'}
                </p>
              </li>

              <li>
                <p>
                  <span>Created: </span>
                  {convertDate(singleAsset?.createdAt!)}
                </p>
              </li>
              <li>
                <p>
                  <span>Last Updated: </span>
                  {convertDate(singleAsset?.updatedAt!)}
                </p>
              </li>
            </ul>
          )}
        </Card>
      </Col>
      <Col span={20}>
        <Tabs
          defaultActiveKey="1"
          className="custom-tabs"
          onTabClick={(key) => onChange(key)}
          items={items}
          activeKey={current}
        />
        <br />
      </Col>

      <Modal
        title={<span className="text-2xl font-normal">Asset Contracts</span>}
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
      <Modal
        title="Select Site 2"
        open={siteModal}
        onCancel={() => setSiteModal(false)}
        width="80%"
        footer={[
          <Button key="back" size="large" onClick={() => setSiteModal(false)}>
            Close
          </Button>,
        ]}
      >
        <ClientSitesTable tableAction={selectSiteForForm} siteSelector />
      </Modal>
    </Row>
  );
};

export default SingleAssetClient;
