import { Card, Skeleton } from 'antd';
import { useParams } from 'react-router-dom';

import { useQuery } from '@tanstack/react-query';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import AssetMap from '../../AssetMap/AssetMap';
import { convertDate } from '../../../utils/ConvertDate';
import './ClientSingleSite.scss';

import { useNotificationWithIcon } from '../../../hooks/useNotificationWithIcon';

const ClientSingleSite = () => {
  const { id: siteID } = useParams<{ id: string }>();
  const { contextHolder } = useNotificationWithIcon();
  const axiosPrivate = useAxiosPrivate();

  const {
    data: singleSite,
    isLoading,
    isError,
  } = useQuery({
    queryKey: ['getSiteById', siteID],
    queryFn: () => axiosPrivate.get(`/sites/${siteID}`).then((res) => res.data),
  });

  const renderSiteMeta = () => {
    if (isLoading) {
      return <Skeleton />;
    }

    if (isError) {
      return <div>Error loading site information</div>;
    }

    return (
      <div className="flex flex-col gap-4 text-[11px] w-auto pb-8">
        <div>
          <span className=" text-ncr-brand-dark-teal whitespace-nowrap self-start mt-3 mb-8 font-semibold">
            Site Meta
          </span>
        </div>
        <div className="flex flex-col gap-1">
          <span className="text-gray-600 whitespace-nowrap self-start leading-3">
            ID
          </span>
          <span className="self-start text-right font-semibold">
            {singleSite?.ncrSiteId || 'N/A'}
          </span>
        </div>
        <div className="flex flex-col gap-1">
          <span className="text-gray-600 whitespace-nowrap self-start leading-3">
            Name
          </span>
          <span className="self-start text-right font-semibold">
            {singleSite?.name || 'N/A'}
          </span>
        </div>
        <div className="flex flex-col gap-1">
          <span className="text-gray-600 whitespace-nowrap self-start leading-3">
            Branch No
          </span>
          <span className="self-start text-right font-semibold">
            {singleSite?.branchNo || 'N/A'}
          </span>
        </div>
        <div className="flex flex-col gap-1">
          <span className="text-gray-600 whitespace-nowrap self-start leading-3">
            Site Duns
          </span>
          <span className="self-start text-right font-semibold">
            {singleSite?.siteDuns || 'N/A'}
          </span>
        </div>
        <div className="flex flex-col gap-1">
          <span className="text-gray-600 whitespace-nowrap self-start leading-3">
            Original Corp
          </span>
          <span className="self-start text-right font-semibold">
            {singleSite?.originalCorp || 'N/A'}
          </span>
        </div>
        <div className="flex flex-col gap-1">
          <span className="text-gray-600 whitespace-nowrap self-start leading-3">
            Address
          </span>
          <span className="self-start text-left font-semibold">
            {singleSite?.addressLine1 ||
            singleSite?.city ||
            singleSite?.state ||
            singleSite?.postalCode ||
            singleSite?.country
              ? `${singleSite?.addressLine1 || ''}, ${
                  singleSite?.city || ''
                }, ${singleSite?.state || ''}, ${
                  singleSite?.postalCode || ''
                }, ${singleSite?.country || ''}`
              : 'N/A'}
          </span>
        </div>
        <div className="flex flex-col gap-1">
          <span className="text-gray-600 whitespace-nowrap self-start leading-3">
            Site Coordinates
          </span>
          <span className="self-start text-right font-semibold">
            {singleSite?.geotag?.[0] && singleSite?.geotag?.[1]
              ? singleSite.geotag[0].concat(', ', singleSite.geotag[1])
              : 'N/A'}
          </span>
        </div>
        <div className="flex flex-col gap-1">
          <span className="text-gray-600 whitespace-nowrap self-start leading-3">
            Site Usage
          </span>
          <span className="self-start text-right font-semibold">
            {singleSite?.siteUsage || 'N/A'}
          </span>
        </div>
        <div className="flex flex-col gap-1">
          <span className="text-gray-600 whitespace-nowrap self-start leading-3">
            Channel Org Code
          </span>
          <span className="self-start text-right font-semibold">
            {singleSite?.channelOrgCode || 'N/A'}
          </span>
        </div>
        <div className="flex flex-col gap-1">
          <span className="text-gray-600 whitespace-nowrap self-start leading-3">
            Site Preferred Language
          </span>
          <span className="self-start text-right font-semibold">
            {singleSite?.sitePrefLang || 'N/A'}
          </span>
        </div>
        <div className="flex flex-col gap-1">
          <span className="text-gray-600 whitespace-nowrap self-start leading-3">
            Created
          </span>
          <span className="self-start text-right font-semibold">
            {convertDate(singleSite?.createdAt) || 'N/A'}
          </span>
        </div>
        <div className="flex flex-col gap-1">
          <span className="text-gray-600 whitespace-nowrap self-start leading-3">
            Last Updated
          </span>
          <span className="self-start text-right font-semibold">
            {convertDate(singleSite?.updatedAt) || 'N/A'}
          </span>
        </div>
      </div>
    );
  };

  return (
    <>
      {contextHolder}
      <div className="flex flex-col gap-1 w-full flex-1 min-h-0 p-4 bg-white rounded-xl">
        <div className="grid grid-cols-[25%_1fr] gap-1 flex-1 py-2">
          <div className="py-4 px-4 border-r border-ncr-brand-light-teal">
            {renderSiteMeta()}
          </div>
          <div className="py-4 px-4 min-w-0">
            <Card title="Current Site Location">
              <AssetMap siteData={[singleSite!]} height={576} />
            </Card>
          </div>
        </div>
      </div>
    </>
  );
};

export default ClientSingleSite;
