/* eslint-disable react/jsx-props-no-spreading */
import React, { useState, useEffect } from 'react';

import { InboxOutlined } from '@ant-design/icons';
import { useQueryClient, useQuery, useMutation } from '@tanstack/react-query';
import {
  UploadProps,
  message,
  Select,
  Table,
  Space,
  Button,
  Row,
  Col,
  Card,
  Tag,
  Tooltip,
  Input,
  notification,
  Alert,
  Empty,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import Dragger from 'antd/lib/upload/Dragger';

import './SliamUploader.scss';

import incrementalFileType from './incrementalFileTypes';
import SearchFilterDropDown from './SearchFilterDropDown';
import StatusColum from './StatusColumn';
import Uploader from './Uploader';
import CSVService from '../../../APIServices/CSVService';
import { useUserPreferences } from '../../../Context/UserPreferencesProvider';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { LogType } from '../../../models/LogType';
import { SliamUploaderConstants } from '../../../utils/constants';
import {
  convertDate,
  convertDateToNumber,
  convertMillisecondsToDHMS,
} from '../../../utils/ConvertDate';
import {
  fileDownloadErrorCodes,
  sliamUploaderFileType,
} from '../../../utils/helpers';
import type { NotificationType } from '../../../utils/types';
import { AxiosError } from 'axios';
import TableCustomSorter from '../../comman/TableCustomSorter';

interface Props {
  sliam?: boolean;
  tab: string;
}

const SliamUploader: React.FC<Props> = ({ sliam, tab }) => {
  const { pageSize: defaultPageSize, setPageSize: setDefaultPageSize } =
    useUserPreferences();

  const [uploadFileType, setUploadFileType] = useState('service-coverage');
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(defaultPageSize);
  useEffect(() => {
    setPageSize(defaultPageSize);
  }, [defaultPageSize]);
  const [filters, setFilters] = useState<any>('');
  // sorting logic
  const [sortBy, setSortBy] = useState<string>('');
  const [sortOrder, setSortOrder] = useState<string>('');

  const axiosPrivate = useAxiosPrivate();
  const queryClient = useQueryClient();

  const [exeUploadButtonLoading, setExeUploadButtonLoading] = useState(false);

  const [disableExeUploadButton, setDisableExeUploadButton] = useState(false);
  const [disableUploadSourceFileButton, setDisableUploadSourceFileButton] =
    useState(false);

  const [searchField, setSearchField] = useState('Select Field');
  const [searchFieldSub, setSearchFieldSub] = useState('Select Field');
  const [api, contextHolder] = notification.useNotification();
  const [isSubField, setIsSubField] = useState(false);
  const [selectSearchTerms, setSelectSearchTerms] = useState<string>('');
  const [disableSearch, setDisableSearch] = useState(false);
  const [searchValue, setSearchValue] = useState('');
  const [currentStep, setCurrentStep] = useState<any>(0);
  const [enableSyncButton, setEnableSyncButton] = useState(true);
  const [requestId, setRequestId] = useState<any>('');
  const [uploadFileTypeTitle, setUploadFileTypeTitle] =
    useState('Coverage Map');

  const [inProgress, setInProgress] = useState(false);
  const [uploadSuccess, setUploadSuccess] = useState<boolean | null>(null);

  const [cmapCheckbox, setCmapCheckbox] = React.useState(false);

  const { Search } = Input;
  const { Option } = Select;

  const openNotificationWithIcon = (
    type: NotificationType,
    title: string,
    description: string
  ) => {
    api[type]({
      message: title,
      description,
    });
  };

  const downloadSummaryFile = (log: LogType, fileName: string) => {
    axiosPrivate({
      method: 'GET',
      url: `/impex/import/logs/${log.id}/summaryfile`,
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
      .catch(async (err) => {
        const errorResponse = await err.response?.data?.text();
        const fileType = sliamUploaderFileType(log.fileType);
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
      });
  };

  // fetch recent uploads
  const {
    data: recentUploads,
    isLoading,
    refetch: refetchRecentUploads,
    error,
  } = useQuery({
    queryKey: ['recentUploads', page, pageSize, filters, sortBy, sortOrder],
    queryFn: () =>
      CSVService.getUploadLogs(page, pageSize, filters, sortBy, sortOrder),
    staleTime: 0,
  });

  // fetch recent uploads summary
  const { data: latestUploads, refetch: refetchLatestUploadsSummary } =
    useQuery({
      queryKey: ['last-latest-uploads'],
      queryFn: () => CSVService.getLastUploadLogs(),
      staleTime: 0,
    });

  const tableRefresh = () => {
    refetchLatestUploadsSummary();
    refetchRecentUploads();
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

  const props: UploadProps = {
    name: 'file',
    multiple: false,
    accept: '.csv',
    showUploadList: false,
    // action: `${process.env.REACT_APP_API_URL}impex/import/${uploadFileType}`,
    customRequest: (options: any) => {
      const formData = new FormData();
      formData.append(
        'file',
        new Blob([options.file], { type: 'text/csv' }),
        options.file.name
      );
      setInProgress(true);
      setUploadSuccess(null);
      axiosPrivate({
        method: 'POST',
        url: `${
          import.meta.env.VITE_APP_INTERNAL_API_URL
        }impex/import/${uploadFileType}${
          uploadFileType === 'asset-class-service-mapping' && cmapCheckbox
            ? '?isFullUpload=true'
            : ''
        }`,
        data: formData,
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      })
        .then((res) => {
          setUploadSuccess(true);
          setRequestId(res.data.logId);
          queryClient.invalidateQueries({
            queryKey: ['recentUploads', 'last-latest-uploads'],
          });
          setInProgress(false);
          tableRefresh();
          let additionalMessage = '';
          if (
            incrementalFileType.has(uploadFileType) &&
            latestUploads?.data.find(
              (ll: LogType) =>
                ll.fileType === incrementalFileType.get(uploadFileType)
            )
          ) {
            if (
              cmapCheckbox &&
              uploadFileType === 'asset-class-service-mapping'
            ) {
              additionalMessage = '';
            } else {
              additionalMessage = 'It will be considered as incremental load.';
            }
          }
          openNotificationWithIcon(
            'success',
            'File upload success',
            `File ${options.file.name} uploaded successfully. ${additionalMessage}`
          );
        })
        .catch((err) => {
          setUploadSuccess(false);
          openNotificationWithIcon(
            'error',
            'File upload failed',
            err.response?.data?.message
          );
          setInProgress(false);
        });
    },
    onChange(info) {
      const { status } = info.file;
      /* if (status !== 'uploading') {
        console.log(info.file, info.fileList, 'uploading');
      } */
      if (status === 'done') {
        message.success(`${info.file.name} file uploaded successfully.`);
        refetchRecentUploads();
        refetchLatestUploadsSummary();
        setInProgress(false);
        setCmapCheckbox(false);
      } else if (status === 'error') {
        refetchRecentUploads();
        refetchLatestUploadsSummary();
        setInProgress(false);
        setCmapCheckbox(false);
        message.error(`${info.file.name} file upload failed.`);
      }
    },
    onDrop(e) {
      const fileExtension = e.dataTransfer.files[0].name.split('.').pop();
      if (e.dataTransfer.files[0].type !== 'text/csv') {
        throw new Error(
          `Only CSV files are allowed. Received file with extension: .${fileExtension}`
        );
      }
    },
  };

  useEffect(() => {
    switch (currentStep) {
      case 0:
        setUploadFileTypeTitle('Coverage Map');
        setUploadFileType('service-coverage');
        break;
      case 1:
        setUploadFileTypeTitle('Product ID Map');
        setUploadFileType('pid-master');
        break;
      case 2:
        setUploadFileTypeTitle('Service Type');
        setUploadFileType('service-type');
        break;
      case 3:
        setUploadFileTypeTitle('Customer Service Map');
        setUploadFileType('asset-class-service-mapping');
        break;
      case 4:
        setUploadFileTypeTitle('Customer Site Data');
        setUploadFileType('customer-site-import');
        break;
      case 5:
        setUploadFileTypeTitle('Asset IB Extract');
        setUploadFileType('asset-install-base');
        break;
      case 6:
        setUploadFileTypeTitle('Asset GeoTag Scan');
        setUploadFileType('asset-geotag-scan');
        break;
      case 7:
        setUploadFileTypeTitle('CFS/MCN Data Extract');
        setUploadFileType('mcn-data-extract');
        break;
      case 8:
        setEnableSyncButton(false);
        break;
      default:
        setUploadFileTypeTitle('Coverage Map');
        setUploadFileType('service-coverage');
        break;
    }
  }, [currentStep]);

  const columnsUploads: ColumnsType<LogType> = [
    {
      title: (
        <div
          role="button"
          tabIndex={0}
          onClick={() => handleSort('progressStatus')}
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
        return <StatusColum record={record} />;
      },
    },
    {
      title: (
        <div role="button" tabIndex={1} onClick={() => handleSort('srcFile')}>
          <TableCustomSorter
            title="File Name"
            sortOrder={sortOrder}
            column="srcFile"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'srcFile',
      key: 'srcFile',
    },
    {
      title: (
        <div
          role="button"
          tabIndex={2}
          onClick={() => handleSort('successCount')}
        >
          <TableCustomSorter
            title="Success Count"
            sortOrder={sortOrder}
            column="successCount"
            sortBy={sortBy}
          />
        </div>
      ),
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
          tabIndex={3}
          onClick={() => handleSort('failedCount')}
        >
          <TableCustomSorter
            title="Failed Count"
            sortOrder={sortOrder}
            column="failedCount"
            sortBy={sortBy}
          />
        </div>
      ),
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
          tabIndex={4}
          onClick={() => handleSort('executionTime')}
        >
          <TableCustomSorter
            title="Execution Time"
            sortOrder={sortOrder}
            column="executionTime"
            sortBy={sortBy}
          />
        </div>
      ),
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
          tabIndex={5}
          onClick={() => handleSort('uploadedBy')}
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
        <div role="button" tabIndex={6} onClick={() => handleSort('fileType')}>
          <TableCustomSorter
            title="File Type"
            sortOrder={sortOrder}
            column="fileType"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'fileType',
      key: 'fileType',
      render: (_, { fileType }) => {
        return (
          <span className="whitespace-nowrap">
            {sliamUploaderFileType(fileType)}
          </span>
        );
      },
    },
    {
      title: (
        <div
          role="button"
          tabIndex={7}
          onClick={() => handleSort('uploadedAt')}
        >
          <TableCustomSorter
            title="Uploaded"
            sortOrder={sortOrder}
            column="uploadedAt"
            sortBy={sortBy}
          />
        </div>
      ),
      dataIndex: 'uploadedAt',
      key: 'uploadedAt',
      render: (time) => {
        return <span className="whitespace-nowrap">{convertDate(time)}</span>;
      },
    },
    {
      title: 'Execution Summary',
      key: 'action',
      render: (_, record) => {
        if (
          (record.progressStatus === SliamUploaderConstants.STATUS.COMPLETED ||
            record.progressStatus === SliamUploaderConstants.STATUS.FAILED) &&
          record.summaryFile
        ) {
          return (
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
          );
        }
        return (
          <span className="whitespace-nowrap">Not Currently Available</span>
        );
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

  const setSearchTerms = (value: string) => {
    setSearchFieldSub(value);
    if (
      searchField === SliamUploaderConstants.PROGRESS_STATUS ||
      searchField === SliamUploaderConstants.FILE_TYPE
    ) {
      setFilters(`${searchField}=${value}`);
    } else {
      setFilters(``);
    }
  };

  const setMainSearchTerms = (value: string) => {
    if (
      searchField === SliamUploaderConstants.PROGRESS_STATUS ||
      searchField === SliamUploaderConstants.FILE_TYPE
    ) {
      setFilters(value);
    }
    setSearchField(value);
    setSelectSearchTerms(value);
    setIsSubField(false);
    setSearchFieldSub('');
  };

  useEffect(() => {
    if (
      searchField === SliamUploaderConstants.PROGRESS_STATUS ||
      searchField === SliamUploaderConstants.FILE_TYPE
    ) {
      setIsSubField(true);
      setSearchFieldSub('Select Field');
      setDisableSearch(true);
      setSearchValue('');
    } else {
      setIsSubField(false);
      setSearchFieldSub('Select Field');
      setSelectSearchTerms('');
      setDisableSearch(false);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [searchField]);

  const next = () => {
    setUploadSuccess(null);
    setCurrentStep(currentStep + 1);
  };

  const prev = () => {
    setUploadSuccess(null);
    setCurrentStep(currentStep - 1);
  };

  const handleSearch = (e: string) => {
    const encodedValue = encodeURIComponent(e.trim());
    setPage(0);
    setPageSize(defaultPageSize);
    setFilters(`${searchField}=${encodedValue}`);
    queryClient.invalidateQueries({ queryKey: ['recentUploads'] });
  };

  const processUploads = useMutation({
    mutationFn: () => CSVService.processUploads(),
    onSuccess: (res) => {
      switch (res.data) {
        case SliamUploaderConstants.NO_BATCH_JOB_TO_PROCESS:
          openNotificationWithIcon(
            'warning',
            'No files to process',
            'Please upload files to begin processing.'
          );
          break;
        case SliamUploaderConstants.BATCH_JOB_IN_PROCESS:
          openNotificationWithIcon(
            'info',
            'Sync in progress',
            'Please wait for the current sync to finish.'
          );
          break;
        case SliamUploaderConstants.BATCH_JOB_IN_PIPLINE:
          openNotificationWithIcon(
            'info',
            'Batch added to pipeline',
            'Another Batch in Process and this batch is pushed in the waiting pipeline.'
          );
          break;
        default:
          openNotificationWithIcon(
            'success',
            'Success',
            'Sync in progress, please check the uploads table for updates.'
          );
          break;
      }
      queryClient.clear();
    },
    onError: (err) => {
      if (err instanceof AxiosError) {
        if (err.response && err.response.status === 429) {
          openNotificationWithIcon(
            'error',
            'Error',
            err.response.data.message ||
              'Extract Generation in Progress. Please wait for it to complete.'
          );
        } else {
          openNotificationWithIcon(
            'error',
            'Failed',
            'Sync failed, please try again or contact support.'
          );
        }
      }
    },
  });

  const clearSearchFilter = () => {
    setSearchValue('');
    setFilters('');
    setSearchField('Select Field');
    setSearchFieldSub('Select Field');
    setDisableSearch(false);
    setPage(0);
    setPageSize(5);
  };

  return (
    <>
      {contextHolder}
      <Row gutter={20}>
        <Col md={24} lg={24} xl={7}>
          <Card
            title="Uploader"
            style={{ marginBottom: 32 }}
            extra={
              <Tooltip title="Click to perform data sync and see updates in the uploads table.">
                <Button
                  type="primary"
                  loading={inProgress}
                  disabled={inProgress}
                  onClick={() => {
                    processUploads.mutate();
                    tableRefresh();
                  }}
                >
                  Sync Data
                </Button>
              </Tooltip>
            }
          >
            <div className="alert-download">
              <Alert
                message="Files will be processed in the background once 'Sync Data' button has been clicked. You can view the status updates in the uploads table."
                type="info"
                showIcon
              />
              <br />
            </div>

            <Uploader
              currentStep={currentStep}
              inProgress={inProgress}
              next={next}
              prev={prev}
              uploadSuccess={uploadSuccess}
              downloadSummaryFile={downloadSummaryFile}
              openNotificationWithIcon={openNotificationWithIcon}
              latestUploads={latestUploads?.data as LogType[]}
              cmapCheckbox={cmapCheckbox}
              setCmapCheckbox={setCmapCheckbox}
              dragable={
                <Dragger {...props} height={160} disabled={inProgress}>
                  <p className="ant-upload-drag-icon !mb-3">
                    <InboxOutlined />
                  </p>
                  <p className="ant-upload-text !text-sm">
                    <span className="font-semibold">{uploadFileTypeTitle}</span>
                    <br />
                    Click or drag file to this area to upload
                  </p>
                  <p className="ant-upload-hint !text-sm">
                    Support for a single upload.
                  </p>
                </Dragger>
              }
            />
            <br />
          </Card>
        </Col>
        <Col md={24} lg={24} xl={17}>
          <Card
            title="Uploads"
            style={{ marginBottom: 22 }}
            extra={
              <Button
                type="primary"
                loading={isLoading}
                onClick={() => tableRefresh()}
              >
                Refresh
              </Button>
            }
          >
            <div className="search-bar">
              <Search
                addonBefore={
                  <SearchFilterDropDown
                    searchField={searchField}
                    searchFieldSub={searchFieldSub}
                    setSearchTerms={setSearchTerms}
                    setMainSearchTerms={setMainSearchTerms}
                    clearSearchFilter={clearSearchFilter}
                  />
                }
                placeholder="Search"
                enterButton="Search"
                size="large"
                allowClear
                className={`${disableSearch ? 'disabled' : ''}`}
                disabled={disableSearch}
                onSearch={(e) => handleSearch(e)}
              />
            </div>
            <br />
            <Table
              rowHoverable={false}
              columns={columnsUploads}
              id="recent-uploads"
              rowKey={(record) => record.id!}
              dataSource={recentUploads?.data}
              loading={isLoading}
              locale={{
                emptyText: <Empty description="No uploads" />,
              }}
              onChange={handleChange}
              pagination={{
                defaultPageSize,
                current: page + 1,
                pageSize,
                total: Number(recentUploads?.headers['x-total-count']),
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
    </>
  );
};

export default SliamUploader;
