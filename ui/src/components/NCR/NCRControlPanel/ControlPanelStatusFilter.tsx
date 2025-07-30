import React, { useState } from 'react';

import { Button, Space } from 'antd';
import { AxiosResponse } from 'axios';

import { type ControlPanelServiceTagType } from '../../../models/ControlPanelServiceTagType';

interface ControlPanelStatusFilterProps {
  statusFilter: string;
  setStatusFilter: React.Dispatch<
    React.SetStateAction<
      '' | 'Completed' | 'PendingSync' | 'RecentlyUpdated' | 'Overwritten'
    >
  >;
  serviceTagRows: AxiosResponse<ControlPanelServiceTagType[], any> | undefined; // Replace with actual type if available
}

const ControlPanelStatusFilter = ({
  statusFilter,
  setStatusFilter,
  serviceTagRows,
}: ControlPanelStatusFilterProps) => {
  const recentlyUpdated =
    serviceTagRows?.data.filter((row) => row.recentlyUpdated === true).length ||
    0;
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
            ({serviceTagRows?.headers['x-servicetag-all-count'] || 0})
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
            ({serviceTagRows?.headers['x-servicetag-completed-count'] || 0})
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
            ({serviceTagRows?.headers['x-servicetag-pendingsync-count'] || 0})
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
            (
            {serviceTagRows?.headers['x-servicetag-recentlyupdated-count'] || 0}
            )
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
            ({serviceTagRows?.headers['x-servicetag-overwritten-count'] || 0})
          </span>
        </Button>
      </Space.Compact>
    </div>
  );
};

export default ControlPanelStatusFilter;
