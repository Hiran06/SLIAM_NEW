import React from 'react';

import { Card, Empty, Tabs, TabsProps } from 'antd';

import AssetMap from '../AssetMap/AssetMap';
import MoveHistoryTable from '../NCR/SingleAsset/MoveHistoryTable';
import { moveHistory1 } from '../NCR/SingleAsset/SampleMoveHistory';

interface AssetHistoryProps {
  mapData?: any;
  mapHistoryData?: any;
  singleAsset?: any;
}

const AssetHistory: React.FC<AssetHistoryProps> = ({
  mapData,
  mapHistoryData,
  singleAsset,
}) => {
  const moveHistoryItems: TabsProps['items'] = [
    {
      label: 'Map View',
      key: 'pending-tasks',
      children: (
        <>
          {mapData?.length > 0 ? (
            <AssetMap
              // eslint-disable-next-line
              greenData={mapData!}
              blueData={mapHistoryData!}
              height={576}
            />
          ) : (
            <Empty
              image={Empty.PRESENTED_IMAGE_SIMPLE}
              description="No assets found"
            />
          )}
        </>
      ),
    },
    {
      label: 'Table View',
      key: 'asset-services',
      children: (
        <>
          <MoveHistoryTable
            currentTableData={singleAsset!}
            pastTableData={moveHistory1}
          />
        </>
      ),
    },
  ];
  return (
    <Card title="Location History">
      <Tabs defaultActiveKey="1" items={moveHistoryItems} />
      <br />
    </Card>
  );
};

export default AssetHistory;
