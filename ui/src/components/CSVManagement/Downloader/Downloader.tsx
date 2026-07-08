import { useState } from 'react';

import {
  DownloadOutlined,
  FileTextOutlined,
  InfoCircleFilled,
  SwapOutlined,
} from '@ant-design/icons';
import {
  Card,
  Button,
  Col,
  Row,
  Tag,
  Tooltip,
  Empty,
  Input,
  RadioChangeEvent,
  Radio,
} from 'antd';
import './Downloader.scss';
import { ColumnsType } from 'antd/lib/table';
import { AxiosError } from 'axios';
import { LogType } from '../../../models/LogType';
import {
  convertDate,
  convertMillisecondsToDHMS,
} from '../../../utils/ConvertDate';
import { useDownloadExtract } from '../../../hooks/mutations/data-management/useDownloadExtract';
import { useRequestSystemExtract } from '../../../hooks/mutations/data-management/useRequestSystemExtract';
import { useRecentReports } from '../../../hooks/queries/data-management/useRecentReports';
import { useNotificationWithIcon } from '../../../hooks/useNotificationWithIcon';
import { useTableState } from '../../../hooks/useTableState';
import GenericTable from '../../comman/GenericTable';

const Downloader = () => {
  const tableState = useTableState();
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;
  const { openNotificationWithIcon, contextHolder } = useNotificationWithIcon();

  const [customerNbr, setCustomerNbr] = useState<string>('');
  const [customerNbrValidation, setCustomerNbrValidation] =
    useState<string>('');

  const [extractType, setExtractType] = useState<string>('');

  const onExtractTypeChange = (e: RadioChangeEvent) => {
    setCustomerNbrValidation('');
    setExtractType(e.target.value);
  };

  const downloadExtract = useDownloadExtract();
  const requestSystemExtract = useRequestSystemExtract();

  const {
    data: recentDownloads,
    isLoading,
    refetch: recallRecentDownloads,
    isPending,
  } = useRecentReports(
    page,
    pageSize,
    'complete_extract,non_mac_complete_extract'
  );

  const requestExtract = () => {
    const progressStatus = recentDownloads?.data[0]?.progressStatus;
    if (progressStatus === 'InProgress' || progressStatus === 'NonStarted') {
      openNotificationWithIcon(
        'info',
        'Info',
        'A data extract is already in progress. Please wait for it to complete before requesting a new extract.'
      );
      return;
    }

    //const queryParams = new URLSearchParams();
    const requestBody = {
      fileType: extractType,
      customerNbr: '',
    };

    setCustomerNbrValidation('');

    if (extractType === 'MAC_FILES' && customerNbr.trim() === '') {
      setCustomerNbrValidation(
        'Please enter at least one customer number to request the extract.'
      );
      return;
    }

    if (extractType === 'MAC_FILES' && customerNbr.split(',').length > 300) {
      setCustomerNbrValidation(
        'You can request extract for maximum 300 customer numbers at a time.'
      );
      return;
    }
    requestBody.customerNbr = customerNbr.replace(/\s/g, '');

    requestSystemExtract.mutate(requestBody, {
      onSuccess: () => {
        recallRecentDownloads();
        openNotificationWithIcon(
          'success',
          'Success',
          'Data extract requested successfully, extract may take a while to complete.'
        );
        setCustomerNbr('');
        setCustomerNbrValidation('');
        setExtractType('');
      },
      onError: (error) => {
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
        } else {
          openNotificationWithIcon(
            'error',
            'Error',
            'Data extract request failed, please try again or contact support.'
          );
        }
      },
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
                downloadExtract.mutate(
                  {
                    logId: record.id,
                    fileName: record.srcFile,
                    fileType: 'srcfile',
                  },
                  {
                    onSuccess: () =>
                      openNotificationWithIcon(
                        'success',
                        'Success',
                        'Download successful.'
                      ),
                    onError: () =>
                      openNotificationWithIcon(
                        'error',
                        'Error',
                        'Download failed, some files may be archived and not available for download anymore.'
                      ),
                  }
                );
              }}
              disabled={!record.summaryFile && downloadExtract.isPending}
            >
              <DownloadOutlined />
            </Button>
          );
        }
        return <>Not Currently Available</>;
      },
    },
  ];

  return (
    <div className="bg-white rounded-xl p-4">
      <Row gutter={5}>
        {contextHolder}
        <Col lg={24} xl={7}>
          <Card title="Request Extract" className="downloader-container">
            <div className="flex flex-col justify-between">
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
              {extractType === 'MAC_FILES' && customerNbrValidation && (
                <div className="mb-4 text-left text-xs">
                  <span className="text-red-600">{customerNbrValidation}</span>
                </div>
              )}
              <Button
                onClick={() => requestExtract()}
                className="download-item flex gap-1"
                type="link"
                disabled={extractType === '' || requestSystemExtract.isPending}
              >
                <div className="icon-box">
                  <FileTextOutlined />
                </div>
                <div className="icon-data">
                  <div className="flex flex-col gap-1 justify-start items-start w-48">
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
        <Col lg={24} xl={17}>
          <Card
            title="Extracts"
            style={{ marginBottom: 22 }}
            extra={
              <Button
                type="primary"
                onClick={() => recallRecentDownloads()}
                loading={isLoading}
                disabled={isPending}
              >
                Refresh
              </Button>
            }
          >
            <GenericTable<LogType>
              columns={columns}
              loading={isLoading}
              dataSource={recentDownloads?.data || []}
              rowKey={(record) => record.id!}
              totalCount={Number(
                recentDownloads?.headers?.['x-total-count'] || 0
              )}
              page={page}
              pageSize={pageSize}
              defaultPageSize={defaultPageSize}
              onPageChange={tableState.handlePageChange}
              sortBy={sortBy}
              sortOrder={sortOrder}
              onSort={tableState.handleSort}
              locale={{
                emptyText: <Empty description="No Downloads" />,
              }}
            />
          </Card>
        </Col>
      </Row>
    </div>
  );
};

export default Downloader;
