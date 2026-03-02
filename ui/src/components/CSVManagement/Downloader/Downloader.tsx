import React, { useEffect, useRef, useState } from 'react';

import {
  DownloadOutlined,
  FileTextOutlined,
  InfoCircleFilled,
  SwapOutlined,
} from '@ant-design/icons';
import { useQuery } from '@tanstack/react-query';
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
  Empty,
  Input,
  RadioChangeEvent,
  Radio,
} from 'antd';
import './Downloader.scss';
import { ColumnsType } from 'antd/lib/table';
import { AxiosError } from 'axios';

import CSVService from '../../../APIServices/CSVService';
import { useUserPreferences } from '../../../Context/UserPreferencesProvider';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { LogType } from '../../../models/LogType';
import {
  convertDate,
  convertMillisecondsToDHMS,
} from '../../../utils/ConvertDate';
import { file } from 'zod/v4';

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
  const { pageSize: defaultPageSize, setPageSize: setDefaultPageSize } =
    useUserPreferences();

  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(defaultPageSize);
  useEffect(() => {
    setPageSize(defaultPageSize);
  }, [defaultPageSize]);
  const [total, setTotal] = useState('0');
  const [api, contextHolder] = notification.useNotification();
  const [currentRequests, setCurrentRequests] = useState<any>([]);
  const [requestId, setRequestId] = useState<any>('');
  const [customerNbr, setCustomerNbr] = useState<string>('');
  const [customerNbrValidation, setCustomerNbrValidation] =
    useState<string>('');

  const [extractType, setExtractType] = useState<string>('');

  const onExtractTypeChange = (e: RadioChangeEvent) => {
    setCustomerNbrValidation('');
    setExtractType(e.target.value);
  };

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
  } = useQuery({
    queryKey: ['recentDownloads', page, pageSize],
    queryFn: () =>
      CSVService.getDownloadLogs(
        page,
        pageSize,
        'fileType=complete_extract,non_mac_complete_extract'
      )
        .then((response) => {
          setTotal(response.headers['x-total-count']);
          return response.data.filter((log: LogType) => {
            return log.id !== requestId.logId;
          });
        })
        .then((response) => {
          return response;
        }),
  });

  const requestExtract = () => {
    const queryParams = new URLSearchParams();
    queryParams.append('fileType', extractType);
    setCustomerNbrValidation('');

    if (extractType === 'MAC_FILES' && customerNbr.trim() === '') {
      setCustomerNbrValidation(
        'Please enter at least one customer number to request the extract.'
      );
      return;
    }

    if (extractType === 'MAC_FILES' && customerNbr.split(',').length > 20) {
      setCustomerNbrValidation(
        'You can request extract for maximum 20 customer numbers at a time.'
      );
      return;
    }

    // if (extractType === 'MAC_FILES') {
    queryParams.append('customerNbr', customerNbr.replace(/\s/g, ''));
    // }

    axiosPrivate({
      method: 'GET',
      url: `/impex/export/complete-extract?${queryParams.toString()}`,
    })
      .then((response) => {
        setCurrentRequests([response.data]);
        setRequestId(response.data.logId);
        recallRecentDownloads();
        openNotificationWithIcon(
          'success',
          'Success',
          'Data extract requested successfully, extract may take a while to complete.'
        );
        return response.data;
      })
      .catch((error) => {
        if (
          error instanceof AxiosError &&
          error.response &&
          error.response.status === 429
        ) {
          openNotificationWithIcon(
            'error',
            'Error',
            error.response.data.message ||
              'Upload/ Automation in Progress. Please wait for it to complete.'
          );
        }
        /* openNotificationWithIcon(
          'error',
          'Error',
          'Data extract request failed, please try again or contact support.'
        ); */
      })
      .finally(() => {
        setCustomerNbr('');
        setCustomerNbrValidation('');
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
          'Download failed, some files may be archived and not available for download anymore.'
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
            <Tag color={color}>{text}</Tag>
            {record.failedCount > 0 && (
              <Tag color="red">{text} with Errors</Tag>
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
      render: (time) => {
        return (
          <Tag color="default">
            {time ? convertMillisecondsToDHMS(time) : 'Not Available'}
          </Tag>
        );
      },
    },
    {
      title: 'File Type',
      dataIndex: 'fileType',
      key: 'fileType',
      render: (fileType) => {
        if (fileType === 'complete_extract') {
          return 'Mac Extract';
        }

        if (fileType === 'non_mac_complete_extract') {
          return 'Non-MAC Complete Extract';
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
      title: 'Requested At',
      dataIndex: 'uploadedAt',
      key: 'uploadedAt',
      render: (time) => {
        return convertDate(time);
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
    if (pagination.pageSize !== pageSize) {
      setDefaultPageSize(pagination.pageSize);
    }
  };

  return (
    <Row gutter={20}>
      {contextHolder}
      <Col lg={24} xl={6}>
        <Card title="Request Extract" className="downloader-container">
          {currentRequests.length !== 0 && (
            <div className="alert-download">
              <Alert
                message="Request accepted, please check back for updates. Some requests may take a while to complete."
                type="success"
                showIcon
              />
              <br />
            </div>
          )}
          <div className="flex flex-col justify-between">
            <div>
              <div className="w-full flex flex-col mb-4 justify-start text-left gap-4">
                <div className="flex flex-col gap-2">
                  <label htmlFor="filesType">Select Extract Type</label>
                  <Radio.Group
                    id="filesType"
                    onChange={onExtractTypeChange}
                    value={extractType}
                    options={[
                      { value: 'MAC_FILES', label: 'MAC Files' },
                      { value: 'NON_MAC_FILES', label: 'Other Files' },
                    ]}
                  />
                </div>
                {extractType === 'MAC_FILES' && (
                  <div>
                    <label htmlFor="customer-number">
                      Customer Number{' '}
                      <Tooltip title="Enter the customer number for which you want to request the IAM data extract in comma separated format.">
                        <InfoCircleFilled style={{ color: '#004E42' }} />
                      </Tooltip>
                    </label>
                    <Input
                      id="customer-number"
                      value={customerNbr}
                      placeholder="Eg 123567, 765432, 987654"
                      onChange={(e) => setCustomerNbr(e.target.value)}
                    />
                  </div>
                )}
              </div>
            </div>
            {extractType === 'MAC_FILES' && customerNbrValidation && (
              <div className="mb-4 text-left text-xs">
                <span className="text-red-600">{customerNbrValidation}</span>
              </div>
            )}
            <Button
              onClick={() => requestExtract()}
              className="download-item flex gap-1"
              type="link"
              disabled={extractType === ''}
            >
              <div className="icon-box">
                <FileTextOutlined />
              </div>
              <div className="icon-data">
                <div className="flex flex-col gap-1 text-sm justify-start items-start w-48">
                  <span>NCR Atleos</span>
                  <span>IAM Data Extract</span>
                </div>
              </div>
              <div className="icon-download">
                <SwapOutlined />
              </div>
            </Button>
          </div>
        </Card>
      </Col>
      <Col lg={24} xl={18}>
        <Card
          title="Extracts"
          style={{ marginBottom: 22 }}
          extra={
            <Button type="primary" onClick={() => recallRecentDownloads()}>
              Refresh
            </Button>
          }
        >
          <Table
            rowHoverable={false}
            columns={columns}
            loading={isLoading}
            dataSource={recentDownloads}
            rowKey={(record) => record.id!}
            onChange={handleChange}
            locale={{
              emptyText: <Empty description="No Downloads" />,
            }}
            pagination={{
              defaultPageSize,
              total: Number(total),
              pageSize,
              pageSizeOptions: ['20', '50', '100'],
              showSizeChanger: {
                showSearch: false,
              },
              hideOnSinglePage: false,
            }}
          />
        </Card>
      </Col>
    </Row>
  );
};

export default Downloader;
