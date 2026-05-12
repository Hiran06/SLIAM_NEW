import { use, useState } from 'react';

import {
  Button,
  Card,
  Col,
  Row,
  Modal,
  Tabs,
  TabsProps,
  Tag,
  Skeleton,
  Space,
  Tooltip,
} from 'antd';
import './SingleAsset.scss';
import { useLocation, useNavigate } from 'react-router-dom';
import { UserRole } from '../../../auth/AuthProvider';
import useAuth from '../../../hooks/useAuth';
import { useSingleAsset } from '../../../hooks/queries/asset-list/useSingleAsset';
import { useTagsWithColors } from '../../../hooks/useFlags';
import { ContractType } from '../../../models/ContractType';
import { convertDate } from '../../../utils/ConvertDate';
import statusUtil from '../../../utils/statusUtil';
import AssetActionHistory from '../../AssetActionHistory/AssetActionHistory';
import AssetActions from '../../AssetActions/AssetActions';
import AssetLocationHistory from '../../AssetLocationHistory/AssetLocationHistory';
import AssetEntitlements from '../../AsssetEntitlements/AssetEntitlements';
import NCRAssetContractsTable from '../NCRAssetTable/NCRAssetContractsTable';
import { useNotificationWithIcon } from '../../../hooks/useNotificationWithIcon';
import GenericTable from '../../comman/GenericTable';
import { GenericTabs } from '../../comman/GenericTabs';
import { useClient } from '../../../Context/ClientContextProvider';

const SingleAsset = () => {
  const { setId } = useClient();
  const navigate = useNavigate();

  const location = useLocation();

  const isCustomer = location.pathname.includes('customer');

  const { auth } = useAuth();
  const [current, setCurrent] = useState('asset-services');

  const assetID: string = window.location.pathname.split('/').pop()!;
  const { openNotificationWithIcon, contextHolder } = useNotificationWithIcon();
  const [openContractsModal, setOpenContractsModal] = useState(false);
  const [assetContracts, setAssetContracts] = useState<ContractType[]>([]);

  const {
    data: singleAssetResponse,
    isLoading,
    error,
  } = useSingleAsset(assetID);
  const singleAsset = singleAssetResponse?.data;

  if (error) {
    openNotificationWithIcon(
      'error',
      'Failed to get single asset',
      'Something went wrong please try again later or contact support'
    );
  }

  const tags = useTagsWithColors(singleAsset);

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
      children: (
        <AssetEntitlements key={singleAsset?.id} singleAsset={singleAsset} />
      ),
    },
    {
      label: 'Action Required',
      key: 'action-required',
      children: (
        <AssetActions key={singleAsset?.id} singleAsset={singleAsset} />
      ),
    },
    {
      label: 'Asset History',
      key: 'asset-history',
      children: (
        <AssetActionHistory key={singleAsset?.id} singleAsset={singleAsset} />
      ),
    },
    {
      label: 'Location History',
      key: 'location-history',
      children: (
        <AssetLocationHistory key={singleAsset?.id} singleAsset={singleAsset} />
      ),
    },
  ];

  const onChange = (tabID: any) => {
    setCurrent(tabID);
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
          style={{ padding: 0 }}
        >
          <span className="font-bold text-ncr-brand-dark-teal">
            View Contracts
          </span>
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

  /* const viewSingleCustomer = (customer: string, asset: string) => {
    setId(customer);
    navigate(`/ncr/customers/${customer}/assets/${asset}`);
  }; */

  return (
    <>
      {contextHolder}
      {!isCustomer && (
        <div className="flex flex-col mb-6 mt-4">
          <h1 className="text-3xl w-auto">Asset Information</h1>
          {/* <p>Explore customers and auto updated assets at a glance.</p> */}
        </div>
      )}
      <div className="flex flex-col gap-1 w-full flex-1 p-4 bg-white rounded-xl">
        <div className="grid grid-cols-[25%_1fr] gap-1 flex-1 py-2">
          <div className="py-4 px-4 border-r border-ncr-brand-light-teal">
            <>
              {isLoading ? (
                <Skeleton loading={isLoading} />
              ) : (
                <div className="flex flex-col gap-4 !text-[11px] w-auto pb-8 ">
                  <div>
                    <span className=" text-ncr-brand-dark-teal whitespace-nowrap self-start mt-3 mb-8 font-semibold">
                      Asset Meta
                    </span>
                  </div>
                  <div className="flex flex-col gap-1">
                    <span className=" text-gray-600 whitespace-nowrap self-start leading-3">
                      Last Updated
                    </span>
                    <span className="self-start text-right font-semibold">
                      {convertDate(singleAsset?.updatedAt)}
                    </span>
                  </div>
                  <div className="flex flex-col gap-1">
                    <span className=" text-gray-600 whitespace-nowrap self-start leading-3">
                      Asset Status
                    </span>
                    <span className=" self-start text-right ">
                      {statusUtil(singleAsset?.status!)}
                    </span>
                  </div>
                  {tags.length > 0 && (
                    <div className="flex flex-col gap-1">
                      <span className=" text-gray-600 whitespace-nowrap self-start leading-3">
                        Asset Flags
                      </span>
                      <span className=" self-start text-right">
                        <Space size="small" wrap>
                          {tags.map((tag) => (
                            <Tag color={tag.color} key={tag.tag}>
                              {tag.text}
                            </Tag>
                          ))}
                        </Space>
                      </span>
                    </div>
                  )}
                  {!auth.roles.includes('ncr-user') && (
                    <div className="flex flex-col gap-1">
                      <span className=" text-gray-600 whitespace-nowrap self-start leading-3">
                        Contracts
                      </span>
                      <span className=" self-start  font-semibold">
                        {singleAsset?.requireContract === true ? (
                          <Tag color="volcano" key={1}>
                            Require New Contract
                          </Tag>
                        ) : (
                          contractsAction(singleAsset?.contracts)
                        )}
                      </span>
                    </div>
                  )}
                  {singleAsset?.serviceTag !== '' && (
                    <div className="flex flex-col gap-1">
                      <span className=" text-gray-600 whitespace-nowrap self-start leading-3">
                        Service Tag
                      </span>
                      <span className=" self-start  font-semibold">
                        {singleAsset?.serviceTag}
                      </span>
                    </div>
                  )}
                  <div className="flex flex-col gap-1">
                    <span className="text-gray-600 whitespace-nowrap self-start leading-3">
                      Customer Number
                    </span>
                    <span className="self-start text-right font-semibold">
                      <Tooltip
                        title={
                          singleAsset &&
                          singleAsset.customer &&
                          singleAsset.customer.customerName
                        }
                      >
                        <span className="font-semibold">
                          {singleAsset?.customer?.customerNbr}
                        </span>
                      </Tooltip>
                    </span>
                  </div>
                  <div className="flex flex-col gap-1">
                    <span className=" text-gray-600 whitespace-nowrap self-start leading-3">
                      Asset Description
                    </span>
                    <span className=" self-start  font-semibold">
                      {singleAsset?.assetDescription}
                    </span>
                  </div>
                  <div className="flex flex-col gap-1">
                    <span className=" text-gray-600 whitespace-nowrap self-start leading-3">
                      NCR Site ID
                    </span>
                    <span className=" self-start  font-semibold">
                      {singleAsset?.site?.ncrSiteId !== undefined ? (
                        singleAsset?.site?.ncrSiteId
                      ) : (
                        <Tag color="volcano">No Site ID</Tag>
                      )}
                    </span>
                  </div>
                  <div className="flex flex-col gap-1">
                    <span className=" text-gray-600 whitespace-nowrap self-start leading-3">
                      Site Name
                    </span>
                    <span className=" self-start  font-semibold">
                      {singleAsset?.site?.name !== undefined ? (
                        singleAsset?.site?.name
                      ) : (
                        <Tag color="volcano">No Site Name</Tag>
                      )}
                    </span>
                  </div>
                  <div className="flex flex-col gap-1">
                    <span className=" text-gray-600 whitespace-nowrap self-start leading-3">
                      Item Instance
                    </span>
                    <span className=" self-start  font-semibold">
                      {singleAsset?.itemInstance}
                    </span>
                  </div>
                  <div className="flex flex-col gap-1">
                    <span className=" text-gray-600 whitespace-nowrap self-start leading-3">
                      Product ID
                    </span>
                    <span className=" self-start  font-semibold">
                      {singleAsset?.productId}
                    </span>
                  </div>
                  <div className="flex flex-col gap-1">
                    <span className=" text-gray-600 whitespace-nowrap self-start leading-3">
                      Product Class
                    </span>
                    <span className=" self-start  font-semibold">
                      {singleAsset?.assetClass}
                    </span>
                  </div>
                  <div className="flex flex-col gap-1">
                    <span className=" text-gray-600 whitespace-nowrap self-start leading-3">
                      Serial Number
                    </span>
                    <span className="self-start  font-semibold">
                      {singleAsset?.serialNbr}
                    </span>
                  </div>
                </div>
              )}
            </>
          </div>
          <div className="py-4 px-4 min-w-0">
            {isLoading && auth ? (
              <Skeleton loading={isLoading} />
            ) : (
              <div>
                <GenericTabs
                  defaultActiveKey="asset-services"
                  tabs={
                    auth?.roles.includes(UserRole.ncrUser)
                      ? ncrUserItems
                      : items
                  }
                />
              </div>
            )}
            <br />
          </div>
        </div>
      </div>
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
        <NCRAssetContractsTable tableData={assetContracts} />
      </Modal>
    </>
  );
};

export default SingleAsset;
