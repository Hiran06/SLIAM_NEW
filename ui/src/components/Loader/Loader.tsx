import React from 'react';

import { Alert, Space, Spin } from 'antd';
import './Loader.scss';

const Loader = () => {
  return (
    <div className="loader">
      <Spin tip="Loading" size="large" className="spinner">
        <div className="content" />
      </Spin>
    </div>
  );
};

export default Loader;
