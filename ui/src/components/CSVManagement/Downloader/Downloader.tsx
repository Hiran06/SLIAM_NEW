import React, { useEffect, useState, useRef } from 'react';

import {
  DownloadOutlined,
  FileTextOutlined,
  SwapOutlined,
} from '@ant-design/icons';
import {
  Card,
  Button,
  Col,
  Row,
  Table,
  Tag,
  Tooltip,
  notification,
  Alert,
} from 'antd';
import './Downloader.scss';
import { ColumnsType } from 'antd/lib/table';
import { useQuery, useQueryClient } from 'react-query';

import CSVService from '../../../APIServices/CSVService';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { LogType } from '../../../models/LogType';

type recentDownloadsType = {
  name: string;
  fileData: any;
};

interface DownloaderProps {
  tab?: string;
}

type NotificationType = 'success' | 'info' | 'warning' | 'error';

const Downloader: React.FC<DownloaderProps> = ({ tab }) => {
  const axiosPrivate = useAxiosPrivate();
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(5);
  const [total, setTotal] = useState('0');
  const [filters, setFilters] = useState<any>('');
  const [api, contextHolder] = notification.useNotification();
  const [extractsCount, setExtractsCount] = useState(0);

  const [currentRequests, setCurrentRequests] = useState<any>([]);
  const [disableRequest, setDisableRequest] = useState(false);
  const [requestId, setRequestId] = useState<any>('');
  const [disableRequestTime, setDisableRequestTime] = useState('');
  const [sync, setSync] = useState(false);

  const queryClient = useQueryClient();

  const openNotificationWithIcon = (
    type: NotificationType,
    title: string,
    description: string
  ) => {
    api[type]({
      message: title,
      description,
      duration: 20,
    });
  };

  const {
    data: recentDownloads,
    isLoading,
    refetch: recallRecentDownloads,
  } = useQuery(['recentDownloads', page, pageSize, filters, requestId], () =>
    CSVService.getDownloadLogs(page, pageSize, filters)
      .then((response) => {
        setTotal(response.headers['x-total-count']);
        return response.data.filter((log: LogType) => {
          return log.id !== requestId.logId;
        });
      })
      .then((response) => {
        return response;
      })
  );

  const pollingTimeoutRef = useRef<any>(null);
  const initialPollingInterval = useRef(15 * 1000);
  const maxPollingInterval = 20 * 60 * 1000;

  const { data: extracts, refetch: recallExtracts } = useQuery(
    ['extracts', page, pageSize, filters, requestId],
    () =>
      CSVService.getDownloadLogs(
        page,
        pageSize,
        '&progressStatus=FilePersisted'
      )
        .then((response) => {
          setExtractsCount(Number(response.headers['x-total-count']));
          return response.data;
        })
        .catch((error) => {
          console.log(error, 'error');
        })
  );

  useEffect(() => {
    setDisableRequest(true);
    const poll = async () => {
      await recallExtracts();
      if (extractsCount === 0) {
        setDisableRequest(false);
        if (pollingTimeoutRef.current) {
          clearTimeout(pollingTimeoutRef.current);
        }
      } else {
        const newPollingInterval = Math.min(
          (pollingTimeoutRef.current || initialPollingInterval.current) * 2,
          maxPollingInterval
        );
        pollingTimeoutRef.current = setTimeout(poll, newPollingInterval);
      }
    };

    pollingTimeoutRef.current = setTimeout(
      poll,
      initialPollingInterval.current
    );

    const initialPolling = async () => {
      recallRecentDownloads();
      await poll();
    };

    initialPolling();

    return () => {
      if (pollingTimeoutRef.current) {
        clearTimeout(pollingTimeoutRef.current);
        setDisableRequest(false);
      }
    };
  }, [extracts, maxPollingInterval]);

  const requestExtract = () => {
    axiosPrivate({
      method: 'GET',
      url: `/impex/export/complete-extract`,
    })
      .then((response) => {
        setCurrentRequests([response.data]);
        setRequestId(response.data.logId);
        setDisableRequest(true);
        openNotificationWithIcon(
          'success',
          'Success',
          'Data extract requested successfully, extract may take a while to complete.'
        );
        return response.data;
      })
      .catch((error) => {
        openNotificationWithIcon(
          'error',
          'Error',
          'Data extract request failed, please try again or contact support.'
        );
        console.log(error, 'error');
      });
  };

  const downloadExtract = (logId: string, fileName: string) => {
    axiosPrivate({
      method: 'GET',
      url: `/impex/import/logs/${logId}/srcfile`,
      responseType: 'blob',
    })
      .then((response) => {
        const downloadUrl = window.URL.createObjectURL(
          new Blob([response.data])
        );
        const link = document.createElement('a');
        link.href = downloadUrl;
        link.setAttribute('download', fileName); // any other extension
        document.body.appendChild(link);
        link.click();
        link.remove();
        openNotificationWithIcon('success', 'Success', 'Download successful.');
      })
      .catch((error) => {
        openNotificationWithIcon(
          'error',
          'Error',
          'Download failed, please try again or contact support.'
        );
        console.log(error, 'error');
      });
  };

  const columns: ColumnsType<LogType> = [
    {
      title: 'Status',
      dataIndex: 'progressStatus',
      key: 'progressStatus',
      render: (_, record) => {
        let color = 'green';
        let text;
        if (record.progressStatus === 'FilePersisted') {
          color = 'slateBlue';
          text = 'Accepted';
        }
        if (record.progressStatus === 'NonStarted') {
          color = 'darkGray';
          text = 'Not Started';
        }
        if (record.progressStatus === 'InProgress') {
          color = 'gold';
          text = 'In Progress';
        }
        if (record.progressStatus === 'Completed') {
          color = 'green';
          text = 'Completed';
        }
        if (record.progressStatus === 'Aborted') {
          color = 'red';
          text = 'Aborted';
        }
        if (record.progressStatus === 'Paused') {
          color = 'orange';
          text = 'Paused';
        }
        return (
          <>
            {' '}
            <Tag color={color} key={record.id}>
              {text}
            </Tag>
            {record.failedCount > 0 && (
              <Tag color="red" key={record.id}>
                {text} with Errors
              </Tag>
            )}
          </>
        );
      },
    },
    {
      title: 'File Name',
      dataIndex: 'srcFile',
      key: 'srcFile',
      render: (text) => {
        if (text === undefined) {
          return 'Not Available';
        }
        return text;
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
      render: (fileType) => {
        if (fileType === 'complete_extract') {
          return 'Complete Extract';
        }

        return fileType;
      },
    },
    {
      title: 'Requested By',
      dataIndex: 'uploadedBy',
      key: 'uploadedBy',
    },
    {
      title: 'Uploaded',
      dataIndex: 'uploadedAt',
      key: 'uploadedAt',
      render: (time) => {
        const datetime = new Date(time);
        return datetime.toLocaleDateString();
      },
    },
    {
      title: 'Download',
      key: 'action',
      render: (_, record) => {
        if (record.progressStatus === 'Completed') {
          return (
            <Button
              onClick={() => {
                downloadExtract(record.id, record.summaryFile);
              }}
            >
              <DownloadOutlined />
            </Button>
          );
        }
        return <>Not Currently Available</>;
      },
    },
  ];

  const handleChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
  };

  useEffect(() => {
    recallRecentDownloads();
  }, [tab]);

  return (
    <Row gutter={20}>
      {contextHolder}
      <Col lg={24} xl={7}>
        <Card title="Request Extract" className="downloader-container">
          {extractsCount !== 0 && (
            <div className="alert-download">
              <Alert
                message="Request accepted, please check back for updates. Some requests may take a while to complete."
                type="success"
                showIcon
              />
              <br />
            </div>
          )}
          <div>
            <Tooltip
              title={`${
                disableRequest
                  ? `New requests disabled till current extract is completed.`
                  : 'Request extract'
              }`}
            >
              <Button
                onClick={() => requestExtract()}
                className="download-item"
                type="link"
                disabled={disableRequest}
              >
                <div className="icon-box">
                  <FileTextOutlined />
                </div>
                <div className="icon-data">
                  <h3>SLiAM Data Extract</h3>
                </div>
                <div className="icon-download">
                  <SwapOutlined />
                </div>
              </Button>
            </Tooltip>
          </div>
        </Card>
      </Col>
      <Col lg={24} xl={17}>
        <Card title="Extracts" style={{ marginBottom: 22 }}>
          <Table
            columns={columns}
            loading={isLoading}
            dataSource={recentDownloads}
            rowKey={(record) => record.id!}
            onChange={handleChange}
            pagination={{
              defaultPageSize: 5,
              total: Number(total),
              pageSizeOptions: ['5', '10', '20', '50', '100'],
              showSizeChanger: true,
              hideOnSinglePage: Number(total) <= pageSize,
            }}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default Downloader;
