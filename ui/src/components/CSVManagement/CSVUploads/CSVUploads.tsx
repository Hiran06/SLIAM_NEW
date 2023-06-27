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
  Tooltip,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { FilterValue, SorterResult } from 'antd/lib/table/interface';
import { useNavigate } from 'react-router-dom';

import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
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
  const axiosPrivate = useAxiosPrivate();
  const [tableParams, setTableParams] = useState<TableParams>({
    pagination: {
      current: 1,
      pageSize: 10,
    },
  });

  const downloadSummaryFile = (log: LogType, fileName: string) => {
    setExeUploadButtonLoading(true);
    setDisableUploadSourceFileButton(true);
    try {
      axiosPrivate({
        method: 'GET',
        url: `/impex/import/logs/${log.id}/summaryfile`,
      }).then((response) => {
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
      axiosPrivate({
        method: 'GET',
        url: `/impex/import/logs/${log.id}/srcfile`,
      }).then((response) => {
        const downloadUrl = window.URL.createObjectURL(
          new Blob([response.data])
        );

        const link = document.createElement('a');

        link.href = downloadUrl;

        link.setAttribute('download', fileName); // any other extension

        document.body.appendChild(link);

        link.click();

        link.remove();

        setUploadsourceFileButtonLoading(false);
        setDisableExeUploadButton(false);
      });
    } catch (error: any) {
      console.log(error);
      setUploadsourceFileButtonLoading(false);
      setDisableExeUploadButton(false);
    }
  };

  const convertDate = (d: string) => {
    const p = d.split('/');
    return +(p[2] + p[1] + p[0]);
  };

  const columns: ColumnsType<LogType> = [
    {
      title: 'Status',
      dataIndex: 'progressStatus',
      key: 'progressStatus',
      render: (record) => {
        let color = 'green';
        let text;
        if (record === 'FilePersisted') {
          color = 'slateBlue';
          text = 'Accepted';
        }
        if (record === 'NonStarted') {
          color = 'darkGray';
          text = 'Not Started';
        }
        if (record === 'InProgress') {
          color = 'gold';
          text = 'In Progress';
        }
        if (record === 'Completed') {
          color = 'green';
          text = 'Completed';
        }
        if (record === 'Aborted') {
          color = 'red';
          text = 'Aborted';
        }
        if (record === 'Paused') {
          color = 'orange';
          text = 'Paused';
        }
        return (
          <Tag color={color} key={record.logId}>
            {text}
          </Tag>
        );
      },
    },
    {
      title: 'File Name',
      dataIndex: 'srcFile',
      key: 'srcFile',
    },

    {
      title: 'Success Count',
      dataIndex: 'successCount',
      key: 'successCount',
      render: (record) => {
        return (
          <Tag color="green" key={record}>
            {record}
          </Tag>
        );
      },
    },
    {
      title: 'Failed Count',
      dataIndex: 'failedCount',
      key: 'failedCount',
      render: (record) => {
        return (
          <Tooltip title="To view failed records download execution summary">
            <Tag color="red" key={record}>
              {record}
            </Tag>
          </Tooltip>
        );
      },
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
      title: 'Uploaded',
      dataIndex: 'uploadedAt',
      key: 'uploadedAt',
      sortDirections: ['descend', 'ascend'],
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
      sorter: (a, b) => convertDate(a.uploadedAt!) - convertDate(b.uploadedAt!),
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
              onClick={() => downloadSourceFile(record!, record.srcFile)}
            >
              Download
            </Button>
          </Space>
        </>
      ),
    },
    {
      title: 'Execution Summary',
      key: 'action',
      render: (_, record) => (
        <>
          <Space size="middle">
            <Button
              size="small"
              type="primary"
              loading={exeUploadButtonLoading}
              disabled={disableExeUploadButton}
              onClick={() => downloadSummaryFile(record!, record.summaryFile)}
            >
              Download
            </Button>
          </Space>
        </>
      ),
    },
  ];

  const fetchUploadData = async (pageParams: any) => {
    setLoading(true);
    try {
      axiosPrivate({
        method: 'GET',
        url: `/impex/import/logs`,
        params: {
          page: pageParams!.current - 1,
          size: pageParams?.pageSize,
        },
      }).then((response) => {
        setData(response.data);
        setLoading(false);
        setTableParams({
          pagination: {
            current: tableParams.pagination!.current! - 1,
            pageSize: tableParams.pagination?.pageSize,
            total: Number(response.headers['x-total-count']),
          },
        });
      });
    } catch (error: any) {
      console.log(error);
      setData([]);
      setLoading(false);
    }
  };
  const handleTableChange = (pagination: any) => {
    fetchUploadData({
      current: pagination.current,
      pageSize: pagination.pageSize,
    });
  };

  useEffect(() => {
    fetchUploadData(tableParams.pagination);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);
  return (
    <Row>
      <Col span={24}>
        <Card title="CSV Uploads" className="h-full">
          <Table
            columns={columns}
            id="upload-history"
            rowKey={(record) => record.id!}
            dataSource={data}
            loading={loading}
            onChange={handleTableChange}
            pagination={{
              defaultPageSize: 10,
              total: tableParams.pagination?.total,
              pageSizeOptions: ['10', '20', '50', '100'],
              showSizeChanger: true,
            }}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default CSVUploads;
