import { Card, Col, Tabs, Row, type TabsProps } from 'antd';

import AssetMap from '../AssetMap/AssetMap';
import MoveHistoryTable from '../NCR/SingleAsset/MoveHistoryTable';

import './AssetLocationHistory.scss';
import { useUserPreferences } from '../../Context/UserPreferencesProvider';
import { useMoveHistory } from '../../hooks/queries/asset-list/useMoveHistory';
import { useNotificationWithIcon } from '../../hooks/useNotificationWithIcon';
import { GenericTabs } from '../comman/GenericTabs';

interface AssetHistoryProps {
  singleAsset?: any;
}

const AssetLocationHistory = ({ singleAsset }: AssetHistoryProps) => {
  const { openNotificationWithIcon } = useNotificationWithIcon();
  const { pageSize: defaultPageSize } = useUserPreferences();
  const page = 0;
  const pageSize = defaultPageSize;
  const {
    data: moveHistory,
    isLoading,
    error,
  } = useMoveHistory(singleAsset?.id, page, pageSize);

  if (error) {
    openNotificationWithIcon('error', 'Failed', 'Contract revert failed');
  }

  const moveHistoryItems: TabsProps['items'] = [
    {
      label: 'Table View',
      key: 'asset-services',
      children: (
        <MoveHistoryTable
          isLoading={isLoading}
          pastTableData={moveHistory?.data}
          currentTableData={singleAsset!}
        />
      ),
    },
    {
      label: 'Map View',
      key: 'pending-tasks',
      children: (
        <div className="py-4">
          <AssetMap
            // eslint-disable-next-line
            redData={[singleAsset!]}
            currentSite={singleAsset}
            blueData={moveHistory?.data}
            height={721}
          />
        </div>
      ),
    },
  ];
  return (
    <div className="py-4">
      <GenericTabs defaultActiveKey="0" tabs={moveHistoryItems} />
    </div>
  );
};

export default AssetLocationHistory;
