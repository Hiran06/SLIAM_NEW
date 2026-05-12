import {
  DownloadOutlined,
  FileTextOutlined,
  SwapOutlined,
} from '@ant-design/icons';
import { Card, Button, Col, Row, Tag, Empty } from 'antd';
import { ColumnsType } from 'antd/lib/table';

import { AxiosError } from 'axios';
import { LogType } from '../../../models/LogType';
import {
  convertDate,
  convertMillisecondsToDHMS,
} from '../../../utils/ConvertDate';
import { useRequestExtractReport } from '../../../hooks/mutations/data-management/useRequestExtractReport';
import { useDownloadExtract } from '../../../hooks/mutations/data-management/useDownloadExtract';
import { useRecentReports } from '../../../hooks/queries/data-management/useRecentReports';
import { useNotificationWithIcon } from '../../../hooks/useNotificationWithIcon';
import { useTableState } from '../../../hooks/useTableState';
import GenericTable from '../../comman/GenericTable';

const Reporting = () => {
  const { openNotificationWithIcon, contextHolder } = useNotificationWithIcon();

  const tableState = useTableState();
  const { page, pageSize, defaultPageSize, sortBy, sortOrder } = tableState;

  const requestExtract = useRequestExtractReport();
  const downloadExtract = useDownloadExtract();

  const {
    data: recentReports,
    isLoading,
    refetch: recallRecentReports,
    isPending,
  } = useRecentReports(page, pageSize, 'new_scan_site_report');

  const requestSiteReport = () => {
    const progressStatus = recentReports?.data[0]?.progressStatus;
    if (progressStatus === 'InProgress' || progressStatus === 'NonStarted') {
      openNotificationWithIcon(
        'info',
        'Info',
        'A data extract is already in progress. Please wait for it to complete before requesting a new extract.'
      );
      return;
    }
    requestExtract.mutate(undefined, {
      onSuccess: () => {
        recallRecentReports();
        openNotificationWithIcon(
          'success',
          'Success',
          'Site report requested successfully, extract may take a while to complete.'
        );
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
            'An unexpected error occurred. Please try again.'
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
        if (fileType === 'new_scan_site_report') {
          return 'new scan site report	';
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
                    fileName: record.summaryFile,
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
      <Row gutter={20}>
        {contextHolder}
        <Col lg={24} xl={7}>
          <Card
            title="Request Potential Site Report"
            className="downloader-container"
          >
            <Button
              onClick={() => requestSiteReport()}
              className="download-item"
              type="link"
              disabled={requestExtract.isPending}
            >
              <div className="icon-box">
                <FileTextOutlined />
              </div>
              <div className="icon-data">
                <h3>Request Report</h3>
              </div>
              <div className="icon-download">
                <SwapOutlined />
              </div>
            </Button>
          </Card>
        </Col>
        <Col lg={24} xl={17}>
          <Card
            title="Reports"
            style={{ marginBottom: 22 }}
            extra={
              <Button
                type="primary"
                onClick={() => recallRecentReports()}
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
              dataSource={recentReports?.data || []}
              rowKey={(record) => record.id!}
              totalCount={Number(
                recentReports?.headers?.['x-total-count'] || 0
              )}
              page={page}
              pageSize={pageSize}
              defaultPageSize={defaultPageSize}
              onPageChange={tableState.handlePageChange}
              sortBy={sortBy}
              sortOrder={sortOrder}
              onSort={tableState.handleSort}
              locale={{
                emptyText: <Empty description="No Reports" />,
              }}
            />
          </Card>
        </Col>
      </Row>
    </div>
  );
};

export default Reporting;
