/* eslint-disable react/jsx-props-no-spreading */
/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */
/* eslint-disable react/jsx-props-no-spreading */
import React, { useEffect, useState } from 'react';

import { useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Button,
  Card,
  Col,
  Row,
  Modal,
  Tabs,
  TabsProps,
  notification,
  Tag,
  TablePaginationConfig,
  Tooltip,
  Spin,
  Skeleton,
  Typography,
} from 'antd';
import { FilterValue } from 'antd/lib/table/interface';
// eslint-disable-next-line import/no-extraneous-dependencies
import { useForm } from 'react-hook-form';
import { useNavigate } from 'react-router-dom';

import './SingleAsset.scss';
import AssetService from '../../../APIServices/AssetService';
import { UserRole } from '../../../auth/AuthProvider';
import { useClient } from '../../../Context/ClientContextProvider';
import useAuth from '../../../hooks/useAuth';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { useTagsWithColors } from '../../../hooks/useFlags';
import { ContractType } from '../../../models/ContractType';
import { ServiceType } from '../../../models/ServiceType';
import { convertDate } from '../../../utils/ConvertDate';
import statusUtil from '../../../utils/statusUtil';
import AssetActionHistory from '../../AssetActionHistory/AssetActionHistory';
import AssetActions from '../../AssetActions/AssetActions';
import AssetLocationHistory from '../../AssetLocationHistory/AssetLocationHistory';
import AssetEntitlements from '../../AsssetEntitlements/AssetEntitlements';
import Loader from '../../Loader/Loader';
import ClientSitesTable from '../../NCRClient/ClientSitesTable/ClientSitesTable';
import RetireAsset from '../../RetireAsset/RetireAsset';
import NCRAssetContractsTable from '../NCRAssetTable/NCRAssetContractsTable';

type NotificationType = 'success' | 'info' | 'warning' | 'error';
interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

const SingleAsset = () => {
  const { auth } = useAuth();
  const [current, setCurrent] = useState('asset-services');

  const [openRetireAssetModal, setOpenRetireAssetModal] = useState(false);
  const [openUpdateAssetModal, setOpenUpdateAssetModal] = useState(false);
  // const [pendingItems, setPendingItems] = useState<[]>([]);
  const [loadingItems, setLoadingItems] = useState(false);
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
  const queryClient = useQueryClient();
  const { setId } = useClient();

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
          console.log(error);
        }),
    staleTime: 0,
  });

  const tags = useTagsWithColors(singleAsset);

  const selectSiteForForm = (id: string) => {
    setSelectedSite(id);
    setOpenSearchModal(false);
    setValue('site.id', id, { shouldValidate: true });
  };

  const ncrUserItems: TabsProps['items'] = [
    {
      label: 'Service Contracts',
      key: 'asset-services',
      children: <AssetEntitlements singleAsset={singleAsset} />,
    },
    {
      label: 'Location History',
      key: 'location-history',
      children: <AssetLocationHistory singleAsset={singleAsset} />,
    },
  ];

  const items: TabsProps['items'] = [
    {
      label: 'Service Contracts',
      key: 'asset-services',
      children: <AssetEntitlements singleAsset={singleAsset} />,
    },
    {
      label: 'Action Required',
      key: 'action-required',
      children: <AssetActions singleAsset={singleAsset} />,
    },
    {
      label: 'Asset History',
      key: 'asset-history',
      children: <AssetActionHistory singleAsset={singleAsset} />,
    },
    {
      label: 'Location History',
      key: 'location-history',
      children: <AssetLocationHistory singleAsset={singleAsset} />,
    },
  ];

  const onChange = (tabID: any) => {
    setCurrent(tabID);
  };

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
    if (data === undefined) {
      <Tag color="volcano" key={1}>
        No Contract
      </Tag>;
    }
    return (
      <Tag color="volcano" key={1}>
        No Contract
      </Tag>
    );
  };

  const viewSingleCustomer = (customer: string, asset: string) => {
    setId(customer);
    navigate(`/ncr/customers/${customer}/assets/${asset}`);
  };

  return (
    <Row gutter={20} className="h-full">
      {contextHolder}
      <Col xs={24} xl={6}>
        <Card title="Asset Information">
          {isLoading ? (
            <Skeleton loading={isLoading} />
          ) : (
            <ul className="AssetPropsList">
              <li>
                <p>
                  <span>Last Updated: </span>
                  {convertDate(singleAsset?.updatedAt)}
                </p>
              </li>
              <li>
                <p>
                  <span>Asset Status: </span>
                  {statusUtil(singleAsset?.status!)}
                </p>
              </li>
              {tags.length > 0 && (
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
              )}
              {!auth.roles.includes('ncr-user') && (
                <li>
                  <p>
                    <span>Contracts: </span>
                    {singleAsset?.requireContract === true ? (
                      <Tag color="volcano" key={1}>
                        Require New Contract
                      </Tag>
                    ) : (
                      contractsAction(singleAsset?.contracts)
                    )}
                  </p>
                </li>
              )}
              {singleAsset?.serviceTag !== '' && (
                <li>
                  <p>
                    <span>Service Tag: </span>
                    {singleAsset?.serviceTag}
                  </p>
                </li>
              )}
              <li className="view-customer">
                <p>
                  <span>Customer Number: </span>
                  {singleAsset?.customer !== undefined ? (
                    <Tooltip title={singleAsset?.customer?.customerName}>
                      {/* <Button
                        type="link"
                        size="small"
                        onClick={() =>
                          viewSingleCustomer(
                            singleAsset?.customer?.id!,
                            singleAsset?.id!
                          )
                        }
                      > */}

                      <span className="font-bold text-ncr-brand-dark-teal">
                        {singleAsset?.customer?.customerNbr}
                      </span>

                      {/* </Button> */}
                    </Tooltip>
                  ) : (
                    <Tag color="volcano" key={1}>
                      No Customer
                    </Tag>
                  )}
                </p>
              </li>

              <li>
                <p>
                  <span>Asset Description: </span>
                  {singleAsset?.assetDescription}
                </p>
              </li>
              <li>
                <p>
                  <span>NCR Site ID: </span>
                  {singleAsset?.site?.ncrSiteId !== undefined ? (
                    singleAsset?.site?.ncrSiteId
                  ) : (
                    <Tag color="volcano">No Site ID</Tag>
                  )}
                </p>
              </li>
              <li>
                <p>
                  <span>Site Name: </span>
                  {singleAsset?.site?.name !== undefined ? (
                    singleAsset?.site?.name
                  ) : (
                    <Tag color="volcano">No Site Name</Tag>
                  )}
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
                  <span>Product Class: </span>
                  {singleAsset?.assetClass}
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
                  <span>Location: </span>
                  {singleAsset?.site?.name}
                </p>
              </li> */}
              {/* <li>
                <p>
                  <span>Retired: </span>
                  {singleAsset?.retired ? 'True' : 'False'}
                </p>
              </li> */}
            </ul>
          )}
        </Card>
      </Col>
      <Col xs={24} xl={18}>
        {isLoading && auth ? (
          <Skeleton loading={isLoading} />
        ) : (
          <Tabs
            defaultActiveKey="action-required"
            className="custom-tabs"
            onTabClick={(key) => onChange(key)}
            items={
              auth?.roles.includes(UserRole.ncrUser) ? ncrUserItems : items
            }
            activeKey={current}
          />
        )}
        <br />
      </Col>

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
        <ClientSitesTable tableAction={selectSiteForForm} siteSelector />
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
        <NCRAssetContractsTable
          tableData={assetContracts}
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
