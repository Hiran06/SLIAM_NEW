import { useEffect, useState } from 'react';

import {
  Button,
  Row,
  Col,
  Card,
  Space,
  Table,
  Tag,
  Tooltip,
  Empty,
  Typography,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';

import { AxiosError } from 'axios';
import { useUserPreferences } from '../../../Context/UserPreferencesProvider';
import { LogType } from '../../../models/LogType';
import {
  convertDate,
  convertMillisecondsToDHMS,
} from '../../../utils/ConvertDate';
import {
  fileDownloadErrorCodes,
  sliamUploaderFileType,
} from '../../../utils/helpers';
import TableCustomSorter from '../../comman/TableCustomSorter';
import SearchFilterDropDown from '../SliamUploader/SearchFilterDropDown';
import { useDownloadExtract } from '../../../hooks/mutations/data-management/useDownloadExtract';
import { useUploadLogs } from '../../../hooks/queries/data-management/useUploadLogs';
import { SliamUploaderConstants } from '../../../utils/constants';
import { useNotificationWithIcon } from '../../../hooks/useNotificationWithIcon';
import TableCSVUploadsColFilters from './TableCSVUploadsColFilters';
import { useMultipleFilters } from '../../../hooks/useMultipleFilters';
import { FilterChipBar } from '../../comman/GenericTable';
import {
  filterMapCSVUploadsLabel,
  filterMapCSVUploadsValue,
} from './FilterCSVUploadConstants';

interface CSVUploadsProps {
  cardTitle?: string;
  view?: 'uploader' | 'history';
  refetchLatestUploadsSummary?: () => void;
}

const CSVUploads = ({
  cardTitle,
  view,
  refetchLatestUploadsSummary,
}: CSVUploadsProps) => {
  const { pageSize: defaultPageSize, setPageSize: setDefaultPageSize } =
    useUserPreferences();
  const { openNotificationWithIcon } = useNotificationWithIcon();
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(defaultPageSize);

  const [filters, setFilters] = useState('');

  const {
    multipleFilters,
    setMultipleFilters,
    handleClearAll,
    handleClearSingleFilter,
  } = useMultipleFilters();

  const [sortBy, setSortBy] = useState<string>('');
  const [sortOrder, setSortOrder] = useState<string>('');

  const [searchField, setSearchField] = useState('Select Field');
  const [searchFieldSub, setSearchFieldSub] = useState('Select Field');

  const {
    data: recentUploads,
    isLoading,
    refetch: recallRecentUploads,
    isPending,
  } = useUploadLogs(page, pageSize, multipleFilters, sortBy, sortOrder);

  const refetchView = () => {
    if (refetchLatestUploadsSummary) {
      refetchLatestUploadsSummary();
    }
    recallRecentUploads();
  };

  const downloadExtract = useDownloadExtract();

  const tableRefresh = () => {
    setPage(0);
    setPageSize(defaultPageSize);
  };

  const handleSort = (column: string) => {
    if (sortBy === column && sortOrder === '') {
      setSortOrder('desc');
      return;
    }
    if (sortBy === column && sortOrder === 'desc') {
      setSortOrder('asc');
      return;
    }
    if (sortBy === column && sortOrder === 'asc') {
      setSortBy('');
      setSortOrder('');
      return;
    }
    if (sortBy !== column) {
      setSortBy(column);
      setSortOrder('desc');
      return;
    }
    if (filters === '') {
      tableRefresh();
    }
  };

  const columns: ColumnsType<LogType> = [
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('progressStatus')}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              handleSort('progressStatus');
            }
          }}
        >
          <TableCustomSorter
            title="Status"
            sortOrder={sortOrder}
            column="progressStatus"
            sortBy={sortBy}
          />
        </div>
      ),
      // title: 'Status',
      dataIndex: 'progressStatus',
      key: 'progressStatus',
      render: (_, record) => {
        const statusInfo = SliamUploaderConstants.STATUS_DROPDOWNS.find(
          (status) => status.id === record.progressStatus
        );
        return (
          <>
            {' '}
            <Tag color={statusInfo?.color}>{statusInfo?.value}</Tag>
            {record.failedCount > 0 && (
              <Tag color="red">{statusInfo?.value} with Errors</Tag>
            )}
          </>
        );
      },
      filterDropdown: (props) =>
        TableCSVUploadsColFilters(
          props,
          'progressStatus',
          setMultipleFilters,
          multipleFilters
        ),
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('srcFile')}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              handleSort('srcFile');
            }
          }}
        >
          <TableCustomSorter
            title="File Name"
            sortOrder={sortOrder}
            column="srcFile"
            sortBy={sortBy}
          />
        </div>
      ),
      // title: 'File Name',
      dataIndex: 'srcFile',
      key: 'srcFile',
    },

    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('successCount')}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              handleSort('successCount');
            }
          }}
        >
          <TableCustomSorter
            title="Success Count"
            sortOrder={sortOrder}
            column="successCount"
            sortBy={sortBy}
          />
        </div>
      ),
      // title: 'Success Count',
      dataIndex: 'successCount',
      key: 'successCount',
      render: (record) => {
        return <Tag color="green">{record}</Tag>;
      },
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('failedCount')}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              handleSort('failedCount');
            }
          }}
        >
          <TableCustomSorter
            title="Failed Count"
            sortOrder={sortOrder}
            column="failedCount"
            sortBy={sortBy}
          />
        </div>
      ),
      // title: 'Failed Count',
      dataIndex: 'failedCount',
      key: 'failedCount',
      render: (record) => {
        return (
          <Tooltip title="To view failed records download execution summary">
            <Tag color="red">{record}</Tag>
          </Tooltip>
        );
      },
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('executionTime')}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              handleSort('executionTime');
            }
          }}
        >
          <TableCustomSorter
            title="Execution Time"
            sortOrder={sortOrder}
            column="executionTime"
            sortBy={sortBy}
          />
        </div>
      ),
      // title: 'Execution Time',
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
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('uploadedBy')}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              handleSort('uploadedBy');
            }
          }}
        >
          <TableCustomSorter
            title="Uploaded By"
            sortOrder={sortOrder}
            column="uploadedBy"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'uploadedBy',
      key: 'uploadedBy',
    },
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('fileType')}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              handleSort('fileType');
            }
          }}
        >
          <TableCustomSorter
            title="File Type"
            sortOrder={sortOrder}
            column="fileType"
            sortBy={sortBy}
          />
        </div>
      ),
      // title: 'File Type',
      dataIndex: 'fileType',
      key: 'fileType',
      render: (_, { fileType }) => {
        return (
          <span className="whitespace-nowrap">
            {sliamUploaderFileType(fileType)}
          </span>
        );
      },
      filterDropdown: (props) =>
        TableCSVUploadsColFilters(
          props,
          'fileType',
          setMultipleFilters,
          multipleFilters
        ),
    },

    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('uploadedAt')}
          onKeyDown={(e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault();
              handleSort('uploadedAt');
            }
          }}
        >
          <TableCustomSorter
            title="Uploaded"
            sortOrder={sortOrder}
            column="uploadedAt"
            sortBy={sortBy}
          />
        </div>
      ),
      // title: 'Uploaded',
      dataIndex: 'uploadedAt',
      key: 'uploadedAt',
      render: (time) => {
        return convertDate(time);
      },
    },

    {
      title: 'Execution Summary',
      key: 'action',
      render: (_, record) => {
        if (
          (record.progressStatus === 'Completed' ||
            record.progressStatus === 'Failed') &&
          record.summaryCheckSum
        ) {
          return (
            <Button
              size="small"
              type="primary"
              id={`download-summary-file-${record.id}`}
              onClick={() =>
                downloadExtract.mutate(
                  {
                    logId: record.id,
                    fileName: record.summaryFile,
                    fileType: 'summaryfile',
                  },
                  {
                    onSuccess: () =>
                      openNotificationWithIcon(
                        'success',
                        'Success',
                        'Download successful.'
                      ),
                    onError: (error) => {
                      const errorResponse =
                        error instanceof AxiosError
                          ? error.response?.data?.text()
                          : null;
                      const fileType = sliamUploaderFileType(record.fileType);
                      if (errorResponse) {
                        const errorMessage = fileDownloadErrorCodes(
                          JSON.parse(errorResponse)?.code
                        );
                        openNotificationWithIcon(
                          'error',
                          `${fileType} summary file error`,
                          errorMessage
                        );
                      } else {
                        openNotificationWithIcon(
                          'error',
                          `${fileType} summary file error`,
                          'An error occurred while downloading the file.'
                        );
                      }
                    },
                  }
                )
              }
            >
              Download
            </Button>
          );
        }
        return <>Not Currently Available</>;
      },
    },
  ];

  if (view !== 'uploader') {
    columns.splice(8, 0, {
      title: 'Source File',
      key: 'action',
      render: (_, record) => {
        if (record.progressStatus === 'Completed' && record.srcCheckSum) {
          return (
            <Button
              size="small"
              type="primary"
              id={`download-source-file-${record.id}`}
              onClick={() =>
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
                    onError: (error) => {
                      const errorResponse =
                        error instanceof AxiosError
                          ? error.response?.data?.text()
                          : null;
                      const fileType = sliamUploaderFileType(record.fileType);
                      if (errorResponse) {
                        const errorMessage = fileDownloadErrorCodes(
                          JSON.parse(errorResponse)?.code
                        );
                        openNotificationWithIcon(
                          'error',
                          `${fileType} source file error`,
                          errorMessage
                        );
                      } else {
                        openNotificationWithIcon(
                          'error',
                          `${fileType} source file error`,
                          'An error occurred while downloading the file.'
                        );
                      }
                    },
                  }
                )
              }
            >
              Download
            </Button>
          );
        }
        return <>Not Currently Available</>;
      },
    });
  }

  const handleChange = (pagination: any) => {
    setPage(pagination.current - 1);
    setPageSize(pagination.pageSize);
    if (pagination.pageSize !== pageSize) {
      setDefaultPageSize(pagination.pageSize);
    }
  };

  const setSearchTerms = (value: string) => {
    setSearchFieldSub(value);
    if (searchField === 'progressStatus' || searchField === 'fileType') {
      setFilters(`${searchField}=${value}`);
    } else {
      setFilters(``);
    }
  };

  const setMainSearchTerms = (value: string) => {
    if (searchField === 'progressStatus' || searchField === 'fileType') {
      setFilters(value);
    }
    setSearchField(value);
    setSearchFieldSub('Select Field');
  };

  const clearSearchFilter = () => {
    setFilters('');
    setSearchField('Select Field');
    setSearchFieldSub('Select Field');
    setPage(0);
    setPageSize(defaultPageSize);
  };

  useEffect(() => {
    tableRefresh();
  }, [multipleFilters]);

  return (
    <div className={`bg-white rounded-xl ${view === 'uploader' ? '' : 'p-4'}`}>
      <Row gutter={20}>
        <Col xl={24}>
          <Card
            title={cardTitle || 'Uploads History'}
            style={{ marginBottom: 22 }}
            extra={
              <Button
                type="primary"
                onClick={() => refetchView()}
                loading={isLoading}
                disabled={isPending}
              >
                Refresh
              </Button>
            }
          >
            <FilterChipBar
              multipleFilters={multipleFilters}
              onClearFilter={handleClearSingleFilter}
              onClearAll={handleClearAll}
              formatLabel={(key) => filterMapCSVUploadsLabel.get(key)}
              formatValue={(_, value) => filterMapCSVUploadsValue.get(value)}
            />
            <Table
              bordered
              rowHoverable={false}
              columns={columns}
              id="recent-uploads"
              rowKey={(record) => record.id!}
              dataSource={recentUploads?.data}
              loading={isLoading}
              onChange={handleChange}
              locale={{
                emptyText: <Empty description="No Uploads" />,
              }}
              pagination={{
                defaultPageSize,
                pageSize,
                current: page + 1,
                total: Number(recentUploads?.headers['x-total-count']),
                pageSizeOptions: ['20', '50', '100'],
                showSizeChanger: {
                  showSearch: false,
                },
                hideOnSinglePage: false,
              }}
              className="mt-8"
              scroll={{ x: true }}
              size="middle"
            />
          </Card>
        </Col>
      </Row>
    </div>
  );
};

export default CSVUploads;
