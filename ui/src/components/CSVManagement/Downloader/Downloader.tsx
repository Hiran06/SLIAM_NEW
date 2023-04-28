import React from 'react';

import { DownloadOutlined, FileTextOutlined } from '@ant-design/icons';
import { Card, Button } from 'antd';

import './Downloader.scss';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';

const Downloader: React.FC = () => {
  const axiosPrivate = useAxiosPrivate();
  const downloadExtract = () => {
    axiosPrivate({
      method: 'GET',
      url: `/impex/import/complete-extract`,
    }).then((response) => {
      const downloadUrl = window.URL.createObjectURL(new Blob([response.data]));

      const link = document.createElement('a');
      link.href = downloadUrl;
      link.setAttribute('download', 'SLiAM Data Extract'); // any other extension
      document.body.appendChild(link);
      link.click();
      link.remove();
    });
  };
  return (
    <Card title="Downloader" className="downloader-container">
      <div className="download-item">
        <div className="icon-box">
          <FileTextOutlined />
        </div>
        <div className="icon-data">
          <h3>SLiAM Data Extract</h3>
        </div>
        <div className="icon-download">
          <DownloadOutlined />
        </div>
      </div>
    </Card>
  );
};

export default Downloader;
