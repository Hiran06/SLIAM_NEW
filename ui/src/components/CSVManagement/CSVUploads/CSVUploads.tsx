import React, { useEffect, useState } from 'react';

import {
  Button,
  Row,
  Col,
  Card,
  Space,
  Table,
  TablePaginationConfig,
  Tag,
  Drawer,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import CSVServices from '../../../APIServices/CSVServices';
import { LogType } from '../../../models/LogType';

interface TableParams {
  pagination?: TablePaginationConfig;
  sortField?: string;
  sortOrder?: string;
  filters?: Record<string, FilterValue>;
}

const CSVUploads = () => {
  const [data, setData] = useState<LogType[]>();
  const [loading, setLoading] = useState(false);
  const [exeUploadButtonLoading, setExeUploadButtonLoading] = useState(false);
  const [downloadSourceFileButtonLoading, setUploadsourceFileButtonLoading] =
    useState(false);
  const [disableExeUploadButton, setDisableExeUploadButton] = useState(false);
  const [disableUploadSourceFileButton, setDisableUploadSourceFileButton] =
    useState(false);

  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });

  const downloadExecutionSummaryFile = (log: LogType, fileName: string) => {
    setExeUploadButtonLoading(true);
    setDisableUploadSourceFileButton(true);
    try {
      CSVServices.downloadExecutionSummary(log.id).then((response) => {
        const downloadUrl = window.URL.createObjectURL(
          new Blob([response.data])
        );
        const link = document.createElement('a');
        link.href = downloadUrl;
        link.setAttribute('download', fileName); // any other extension
        document.body.appendChild(link);
        link.click();
        link.remove();
      });

      setExeUploadButtonLoading(false);
      setDisableUploadSourceFileButton(false);
    } catch (error: any) {
      console.log(error);
      setExeUploadButtonLoading(false);
      setDisableUploadSourceFileButton(false);
    }
  };

  const downloadSourceFile = (log: LogType, fileName: string) => {
    setUploadsourceFileButtonLoading(true);
    setDisableExeUploadButton(true);
    try {
      CSVServices.downloadIngestedSourceData(log.id).then((response) => {
        const downloadUrl = window.URL.createObjectURL(
          new Blob([response.data])
        );

        const link = document.createElement('a');

        link.href = downloadUrl;

        link.setAttribute('download', fileName); // any other extension

        document.body.appendChild(link);

        link.click();

        link.remove();
      });
      setUploadsourceFileButtonLoading(false);
      setDisableExeUploadButton(false);
    } catch (error: any) {
      console.log(error);
      setUploadsourceFileButtonLoading(false);
      setDisableExeUploadButton(false);
    }
  };

  const columns: ColumnsType<LogType> = [
    {
      title: 'File Name',
      dataIndex: 'srcFile',
      key: 'srcFile',
    },
    {
      title: 'Summary',
      dataIndex: 'summaryFile',
      key: 'summaryFile',
    },
    {
      title: 'Success Count',
      dataIndex: 'successCount',
      key: 'successCount',
    },
    {
      title: 'Failed Count',
      dataIndex: 'failedCount',
      key: 'failedCount',
    },
    {
      title: 'Execution Time',
      dataIndex: 'executionTime',
      key: 'executionTime',
    },
    {
      title: 'File Type',
      dataIndex: 'fileType',
      key: 'fileType',
    },
    {
      title: 'Uploaded By',
      dataIndex: 'uploadedBy',
      key: 'uploadedBy',
    },
    {
      title: 'Updated At',
      dataIndex: 'uploadedAt',
      key: 'uploadedAt',
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
    },

    {
      title: 'Source File',
      key: 'action',
      render: (_, record) => (
        <>
          <Space size="middle">
            <Button
              size="small"
              type="primary"
              loading={downloadSourceFileButtonLoading}
              disabled={disableUploadSourceFileButton}
              onClick={() =>
                downloadExecutionSummaryFile(record!, record.srcFile)
              }
            >
              Download
            </Button>
          </Space>
        </>
      ),
    },
    // {
    //   title: 'Execution Summary',
    //   key: 'action',
    //   render: (_, record) => (
    //     <>
    //       <Space size="middle">
    //         <Button
    //           size="small"
    //           type="primary"
    //           loading={exeUploadButtonLoading}
    //           disabled={disableExeUploadButton}
    //           onClick={() =>
    //             downloadExecutionSummaryFile(record!, record.srcFile)
    //           }
    //         >
    //           Upload
    //         </Button>
    //       </Space>
    //     </>
    //   ),
    // },
  ];

  const fetchData = async () => {
    setLoading(true);
    try {
      const response = await CSVServices.getUploadList();
      setData(response.data);
      setLoading(false);
      setTableParams({
        ...tableParams,
        pagination: {
          ...tableParams.pagination,
          total: 10,
          // 200 is mock data, you should read it from server
          // total: data.totalCount,
        },
      });
    } catch (error: any) {
      console.log(error);
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
  return (
    <Row>
      <Col span={24}>
        <Card title="CSV Uploads" className="h-full">
          <Table
            columns={columns}
            rowKey={(record) => record.id!}
            dataSource={data}
            pagination={tableParams.pagination}
            loading={loading}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default CSVUploads;
