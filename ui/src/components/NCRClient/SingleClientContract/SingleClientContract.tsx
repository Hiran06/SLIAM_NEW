import { useState } from 'react';

import { TabsProps, Tag, Skeleton } from 'antd';
import './SingleClientContract.scss';

import { useParams } from 'react-router-dom';
import { useSingleContract } from '../../../hooks/queries/contract/useSingleContract';
import { convertDate } from '../../../utils/ConvertDate';
import ContractEntitlements from '../../ContractEntitlements/ContractEntitlements';
import ContractAssets from '../ContractAssets/ContractAssets';
import { useNotificationWithIcon } from '../../../hooks/useNotificationWithIcon';
import { GenericTabs } from '../../comman/GenericTabs';

const SingleClientContract = () => {
  const [current, setCurrent] = useState<string>('services');
  const { id: contractID } = useParams<{ id: string }>();
  const { openNotificationWithIcon, contextHolder } = useNotificationWithIcon();

  const onChange = (key: string) => {
    setCurrent(key);
  };

  const {
    //refetch,
    isLoading,
    error,
    data: singleContractResponse,
  } = useSingleContract(contractID!);
  const singleContract = singleContractResponse?.data;

  const items: TabsProps['items'] = [
    {
      label: 'Service Contracts',
      key: 'services',
      children: (
        <ContractEntitlements contractServices={singleContract?.services} />
      ),
    },
    {
      label: 'Assets',
      key: 'assets',
      children: (
        <ContractAssets assetData={singleContract?.assets} isCustomer />
      ),
    },
  ];

  if (error) {
    openNotificationWithIcon(
      'error',
      'Failed to fetch single contract',
      'Something went wrong please try again later or contact support'
    );
  }

  return (
    <>
      {contextHolder}
      <div className="flex flex-col gap-1 w-full flex-1 p-4 bg-white rounded-xl">
        <div className="grid grid-cols-[25%_1fr] gap-1 flex-1 py-2">
          <div className="py-4 px-4 border-r border-ncr-brand-light-teal">
            {isLoading ? (
              <Skeleton />
            ) : (
              <div className="flex flex-col gap-4 text-[11px] w-auto pb-8">
                <div>
                  <span className=" text-ncr-brand-dark-teal whitespace-nowrap self-start mt-3 mb-8 font-semibold">
                    Contract Meta
                  </span>
                </div>
                <div className="flex flex-col gap-1">
                  <span className="text-gray-600 whitespace-nowrap self-start leading-3">
                    Contract Status
                  </span>
                  <span className="self-start text-right font-semibold">
                    {singleContract?.status === 'ACTIVE' ? (
                      <Tag color="green">Active</Tag>
                    ) : (
                      <Tag color="red">Inactive</Tag>
                    )}
                  </span>
                </div>
                <div className="flex flex-col gap-1">
                  <span className="text-gray-600 whitespace-nowrap self-start leading-3">
                    Contract Number
                  </span>
                  <span className="self-start text-right font-semibold">
                    {singleContract?.contractNbr}
                  </span>
                </div>
                <div className="flex flex-col gap-1">
                  <span className="text-gray-600 whitespace-nowrap self-start leading-3">
                    Contract Modifier
                  </span>
                  <span className="self-start text-right font-semibold">
                    {singleContract?.contractModifier}
                  </span>
                </div>
                <div className="flex flex-col gap-1">
                  <span className="text-gray-600 whitespace-nowrap self-start leading-3">
                    Category
                  </span>
                  <span className="self-start text-right font-semibold">
                    {singleContract?.category}
                  </span>
                </div>
                <div className="flex flex-col gap-1">
                  <span className="text-gray-600 whitespace-nowrap self-start leading-3">
                    Start Date
                  </span>
                  <span className="self-start text-right font-semibold">
                    {singleContract?.startDate || 'N/A'}
                  </span>
                </div>
                <div className="flex flex-col gap-1">
                  <span className="text-gray-600 whitespace-nowrap self-start leading-3">
                    End Date
                  </span>
                  <span className="self-start text-right font-semibold">
                    {singleContract?.endDate || 'N/A'}
                  </span>
                </div>
                <div className="flex flex-col gap-1">
                  <span className="text-gray-600 whitespace-nowrap self-start leading-3">
                    Last Updated
                  </span>
                  <span className="self-start text-right font-semibold">
                    {convertDate(singleContract?.updatedAt)}
                  </span>
                </div>
              </div>
            )}
          </div>
          <div className="py-4 px-4 min-w-0">
            <GenericTabs defaultActiveKey="1" tabs={items} />
          </div>
        </div>
      </div>
    </>
  );
};

export default SingleClientContract;
