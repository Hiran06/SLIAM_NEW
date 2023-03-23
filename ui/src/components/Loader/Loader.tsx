import React from 'react';

import { Alert, Space, Spin } from 'antd';

const Loader = () => {
  return (
    <Space direction="vertical" style={{ width: '100%', marginTop: '50vh' }}>
      <Spin tip="Loading" size="large">
        <div className="content" />
      </Spin>
    </Space>
  );
};

export default Loader;
