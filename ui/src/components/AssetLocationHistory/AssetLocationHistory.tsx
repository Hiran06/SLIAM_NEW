/* eslint-disable react-hooks/exhaustive-deps */
/* eslint-disable @typescript-eslint/no-non-null-assertion */
/* eslint-disable @typescript-eslint/no-non-null-asserted-optional-chain */

import React, { useEffect, useState } from 'react';

import { Card, Col, Tabs, Row, TabsProps } from 'antd';

import useAxiosPrivate from '../../hooks/useAxiosPrivate';
import AssetMap from '../AssetMap/AssetMap';
import MoveHistoryTable from '../NCR/SingleAsset/MoveHistoryTable';
import './AssetLocationHistory.scss';

interface AssetHistoryProps {
  singleAsset?: any;
  tab?: string;
}

const AssetLocationHistory: React.FC<AssetHistoryProps> = ({
  singleAsset,
  tab,
}) => {
  const [moveHistory, setMoveHistory] = useState<any>([]);
  const [showReconciliation, setShowReconciliation] = useState<boolean>(false);
  const axiosPrivate = useAxiosPrivate();
  const getAssetHistory = async () => {
    try {
      axiosPrivate({
        method: 'GET',
        url: `assets/${singleAsset.id!}/history?locationUpdated=true`,
      }).then((response) => {
        setMoveHistory(response.data);
      });
    } catch (error) {
      console.log(error);
    }
  };

  useEffect(() => {
    getAssetHistory();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tab]);

  const moveHistoryItems: TabsProps['items'] = [
    {
      label: 'Table View',
      key: 'asset-services',
      children: (
        <>
          {singleAsset.site?.siteStatus === 'LocationMismatch' ||
          singleAsset.site?.siteStatus === 'UnVerified' ? (
            <MoveHistoryTable
              pastTableData={moveHistory}
              reconData={[singleAsset.site!]}
              currentTableData={singleAsset!}
            />
          ) : (
            <MoveHistoryTable
              pastTableData={moveHistory}
              currentTableData={singleAsset!}
            />
          )}
        </>
      ),
    },
    {
      label: 'Map View',
      key: 'pending-tasks',
      children: (
        <>
          {singleAsset.site?.siteStatus === 'LocationMismatch' ||
          singleAsset.site?.siteStatus === 'UnVerified' ? (
            <AssetMap
              // eslint-disable-next-line
              redData={[singleAsset!]}
              blueData={moveHistory}
              height={721}
            />
          ) : (
            <AssetMap
              // eslint-disable-next-line
              greenData={[singleAsset!]}
              blueData={moveHistory}
              height={721}
            />
          )}
        </>
      ),
    },
  ];
  return (
    <Card title="Location History">
      <Row gutter={20} className="h-full">
        <Col span={24}>
          <Tabs
            defaultActiveKey="1"
            items={moveHistoryItems}
            className="inner-tabs"
          />
        </Col>
      </Row>
    </Card>
  );
};

export default AssetLocationHistory;
