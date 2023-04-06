import React from 'react';

import { Card, Collapse, List } from 'antd';

const AssetActions: React.FC = () => {
  const data = [
    {
      title: 'Ant Design Title 1',
    },
    {
      title: 'Ant Design Title 2',
    },
    {
      title: 'Ant Design Title 3',
    },
    {
      title: 'Ant Design Title 4',
    },
  ];

  return (
    <Card title="Asset Actions">
      <List
        bordered
        dataSource={data}
        renderItem={(item) => (
          <List.Item>
            <span>[ITEM]</span> {item.title}
          </List.Item>
        )}
      />
    </Card>
  );
};

export default AssetActions;
