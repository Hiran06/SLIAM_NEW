import React from 'react';

import { SmileOutlined } from '@ant-design/icons';
import { Card, Collapse, List, Alert, Tag, Button, Result } from 'antd';
import './AssetActions.scss';

interface AssetActionsProps {
  assetID?: string;
}

const AssetActions: React.FC<AssetActionsProps> = ({ assetID }) => {
  const data = [
    {
      id: '1',
      title: 'Missing Data',
      description:
        'The following mandatory fields are missing data, please update them before proceeding',
      actions: ['Serial Number', 'Item Instance', 'Product Id'],
    },
    {
      id: '2',
      title: 'Location Mismatch',
      description:
        'The following location is incorrect, please update before proceeding',
      actions: ['Location Mismatch'],
    },
    {
      id: '3',
      title: 'Entitlement Mismatch',
      description:
        'The following entitlements are missing, please update before proceeding',
      actions: ['	Cash Replenishment'],
    },
  ];

  return (
    <Card title="Asset Actions" className="asset-actions">
      {data.length !== 0 ? (
        <List
          dataSource={data}
          renderItem={(item) => (
            <>
              <List.Item className="action-item">
                <p className="action-required">
                  <Tag color="red">[Action Required]</Tag>
                </p>
                <p className="action-title">{item.title}</p>
                <p className="action-description">{item.description}</p>
                {item.actions.map((action) => (
                  <Alert
                    className="action-missing"
                    key={item.id}
                    message={action}
                    type="error"
                    showIcon
                  />
                ))}
              </List.Item>

              <br />
            </>
          )}
        />
      ) : (
        <Result
          icon={<SmileOutlined />}
          title="Great, no pending tasks for this asset!"
        />
      )}
    </Card>
  );
};

export default AssetActions;
