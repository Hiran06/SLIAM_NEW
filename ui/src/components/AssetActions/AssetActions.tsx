import { ExclamationCircleOutlined } from '@ant-design/icons/lib/icons';
import { Alert, Tag, Result, Space } from 'antd';

import './AssetActions.scss';

import { AssetType } from '../../models/AssetType';
import { convertDate } from '../../utils/ConvertDate';

interface AssetActionsProps {
  singleAsset?: AssetType;
}

interface ActionType {
  id: string;
  title: string;
  description: string;
  data?: string[];
}

const AssetActions = ({ singleAsset }: AssetActionsProps) => {
  const data: ActionType[] = [];
  if (!singleAsset) return <Result title="No actions required" />;

  if (singleAsset.missingAttributes) {
    data.push({
      id: '1',
      title: 'Missing Attributes',
      description: 'The following mandatory fields are missing data.',
      data: singleAsset.missingAttributes,
    });
  }
  if (singleAsset.locationMismatched && singleAsset.newLocationScan === false) {
    data.push({
      id: '2',
      title: 'Location Mismatch',
      description: 'Issue in Geo-Coordinate.',
    });
  }
  if (singleAsset.requireContract) {
    data.push({
      id: '2',
      title: 'Require New Contract',
      description: 'The following asset requires a new contract.',
    });
  }
  if (singleAsset.noAvailableContract) {
    data.push({
      id: '2',
      title: 'No Available Contract',
      description: 'No active contract for this PID class service combination.',
    });
  }

  if (singleAsset.newLocationScan && singleAsset.locationMismatched) {
    data.push({
      id: '4',
      title: 'New Location Scanned',
      description: `Lat: ${singleAsset.scanLatitude} Lng: ${
        singleAsset.scanLongitude
      } at ${
        singleAsset.lastScannedTimeStamp
          ? convertDate(singleAsset.lastScannedTimeStamp)
          : 'Unknown time'
      }`,
    });
  }

  return (
    <div className="w-full">
      <div className="py-4">
        {data.map((item) => (
          <div
            className="border border-red-500 rounded-md py-2 px-5 w-full"
            key={item.id}
          >
            <div className="flex justify-between items-center align-middle">
              <p className="action-required">
                <Tag color="red">
                  [Action Required] <ExclamationCircleOutlined />
                </Tag>
              </p>
              <p className="action-title">{item.title}</p>
              <p className="action-description">{item.description}</p>
              <div className="action-atts">
                {item.data &&
                  item.data.map((action: any) => (
                    <div className="col" key={`${item.title}-${action}`}>
                      <Alert
                        key={`${item.title}-${action}`}
                        title={action}
                        type="error"
                        showIcon
                      />
                    </div>
                  ))}
              </div>
            </div>
          </div>
        ))}
        {data.length === 0 && (
          <div className="flex flex-col justify-start items-center gap-4">
            <ExclamationCircleOutlined
              style={{ fontSize: 50, color: '#004E42' }}
            />
            <p className="text-lg font-medium">No actions required</p>
          </div>
        )}
      </div>
    </div>
  );
};

export default AssetActions;
