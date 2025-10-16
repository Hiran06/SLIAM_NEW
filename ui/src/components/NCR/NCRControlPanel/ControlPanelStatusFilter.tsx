import React from 'react';

import { Button, Space } from 'antd';

import { StatusCountsType } from '../../../utils/types';

interface ControlPanelStatusFilterProps {
  statusFilter:
    | ''
    | 'Completed'
    | 'PendingSync'
    | 'RecentlyUpdated'
    | 'Overwritten'
    | 'AssetDeleted'
    | 'SiteDeleted';
  setStatusFilter: React.Dispatch<
    React.SetStateAction<
      | ''
      | 'Completed'
      | 'PendingSync'
      | 'RecentlyUpdated'
      | 'Overwritten'
      | 'AssetDeleted'
      | 'SiteDeleted'
    >
  >;
  statusCount: StatusCountsType;
}

const ControlPanelStatusFilter = ({
  statusFilter,
  setStatusFilter,
  statusCount,
}: ControlPanelStatusFilterProps) => {
  const currentUrl = window.location.href;
  const isServiceTagTab = currentUrl.includes('service-tag');
  const isSiteNameTab = currentUrl.includes('site-name');

  return (
    <div className="mt-4 mb-2 customer-overview flex justify-end">
      <Space.Compact>
        <Button
          onClick={() => setStatusFilter('')}
          size="middle"
          className={`flex justify-start align-middle !rounded-l-md  ${
            statusFilter === '' ? '!border !border-solid !border-[#096dd9]' : ''
          }`}
        >
          <span className="self-center">All</span>
          <span className="self-center text-[#096dd9] text-md text-center">
            ({statusCount?.All || 0})
          </span>
        </Button>
        <Button
          onClick={() => setStatusFilter('Completed')}
          size="middle"
          className={`flex justify-start align-middle !ml-0 ${
            statusFilter === 'Completed'
              ? '!border !border-solid !border-[#389e0d]'
              : ''
          }`}
        >
          <span className="self-center">Completed</span>
          <span className="self-center text-[#389e0d] text-md text-center">
            ({statusCount?.Completed || 0})
          </span>
        </Button>
        <Button
          onClick={() => setStatusFilter('PendingSync')}
          size="middle"
          className={`flex justify-start align-middle !ml-0 ${
            statusFilter === 'PendingSync'
              ? '!border !border-solid !border-[#d4b106]'
              : ''
          }`}
        >
          <span className="self-center">Pending Sync</span>
          <span className="self-center text-[#d4b106] text-md text-center">
            ({statusCount?.PendingSync || 0})
          </span>
        </Button>
        <Button
          onClick={() => setStatusFilter('RecentlyUpdated')}
          size="middle"
          className={`flex justify-start align-middle !ml-0 ${
            statusFilter === 'RecentlyUpdated'
              ? '!border !border-solid !border-[#d46d06]'
              : ''
          }`}
        >
          <span className="self-center">Recently Updated</span>
          <span className="self-center text-[#d46d06] text-md text-center">
            ({statusCount?.RecentlyUpdated || 0})
          </span>
        </Button>
        <Button
          onClick={() => setStatusFilter('Overwritten')}
          size="middle"
          className={`flex justify-start align-middle !ml-0 ${
            statusFilter === 'Overwritten'
              ? '!border !border-solid !border-gray-500'
              : ''
          }`}
        >
          <span className="self-center">Overwritten</span>
          <span className="self-center text-gray-500 text-md text-center">
            ({statusCount?.Overwritten || 0})
          </span>
        </Button>
        {isServiceTagTab && (
          <Button
            onClick={() => setStatusFilter('AssetDeleted')}
            size="middle"
            className={`flex justify-start align-middle !ml-0 ${
              statusFilter === 'AssetDeleted'
                ? '!border !border-solid !border-red-500'
                : ''
            }`}
          >
            <span className="self-center">Asset Deleted</span>
            <span className="self-center text-red-500 text-md text-center">
              ({statusCount?.AssetDeleted || 0})
            </span>
          </Button>
        )}
        {isSiteNameTab && (
          <Button
            onClick={() => setStatusFilter('SiteDeleted')}
            size="middle"
            className={`flex justify-start align-middle !ml-0 ${
              statusFilter === 'SiteDeleted'
                ? '!border !border-solid !border-red-500'
                : ''
            }`}
          >
            <span className="self-center">Site Deleted</span>
            <span className="self-center text-red-500 text-md text-center">
              ({statusCount?.SiteDeleted || 0})
            </span>
          </Button>
        )}
      </Space.Compact>
    </div>
  );
};

export default ControlPanelStatusFilter;
