import { Button, TabsProps, Tag, Tooltip, Skeleton } from 'antd';
import './SingleContract.scss';
import { useNavigate } from 'react-router-dom';

import { useClient } from '../../../Context/ClientContextProvider';
import { useSingleContract } from '../../../hooks/queries/contract/useSingleContract';
import { convertDate } from '../../../utils/ConvertDate';
import ContractEntitlements from '../../ContractEntitlements/ContractEntitlements';
import ContractAssets from '../../NCRClient/ContractAssets/ContractAssets';
import { useNotificationWithIcon } from '../../../hooks/useNotificationWithIcon';
import { GenericTabs } from '../../comman/GenericTabs';

const SingleContract = () => {
  const { setId } = useClient();
  const contractID: string = window.location.pathname.split('/').pop() || '';
  const navigate = useNavigate();
  const { openNotificationWithIcon, contextHolder } = useNotificationWithIcon();

  const {
    data: singleContractResponse,
    isFetching,
    error,
  } = useSingleContract(contractID);
  const singleContract = singleContractResponse?.data;

  if (error) {
    openNotificationWithIcon(
      'error',
      'Failed to get single contract',
      'Something went wrong please try again later or contact support'
    );
  }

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
      children: <ContractAssets assetData={singleContract?.assets!} />,
    },
  ];

  const viewSingleCustomer = (customer: string, contract: string) => {
    setId(customer);
    navigate(`/ncr/customers/${customer}/contracts/${contract}`);
  };

  const contractStatus = (status: string) => {
    if (status === 'ACTIVE') {
      return <Tag color="green">Active</Tag>;
    }
    if (status === 'TERMINATED') {
      return <Tag color="default">Terminated</Tag>;
    }
    if (status === 'EXPIRED') {
      return <Tag color="red">Expired</Tag>;
    }
    if (status === 'HOLD') {
      return <Tag color="orange">Hold</Tag>;
    }
    if (status === 'QA_HOLD') {
      return <Tag color="yellow">Pending</Tag>;
    }

    return <Tag color="default">Other</Tag>;
  };

  return (
    <>
      {contextHolder}
      <div className="flex flex-col mb-6 mt-4">
        <h1 className="text-3xl w-auto">Contract Information</h1>
      </div>
      <div className="flex flex-col gap-1 w-full flex-1 p-4 bg-white rounded-xl">
        <div className="grid grid-cols-[25%_1fr] gap-1 flex-1 py-2">
          <div className="py-4 px-4 border-r border-ncr-brand-light-teal">
            {isFetching ? (
              <Skeleton />
            ) : (
              <div className="flex flex-col gap-4 !text-[11px] w-auto pb-8">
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
                    {contractStatus(singleContract?.status)}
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
                    Customer Number
                  </span>
                  <span className="self-start text-right font-semibold">
                    <Tooltip
                      title={
                        singleContract &&
                        singleContract.customer &&
                        singleContract.customer.customerName
                      }
                    >
                      <Button
                        type="link"
                        size="small"
                        onClick={() =>
                          viewSingleCustomer(
                            singleContract?.customer?.id!,
                            singleContract?.id!
                          )
                        }
                        styles={{}}
                      >
                        <span className="font-semibold -ml-2">
                          {singleContract?.customer?.customerNbr}
                        </span>
                      </Button>
                    </Tooltip>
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

export default SingleContract;
