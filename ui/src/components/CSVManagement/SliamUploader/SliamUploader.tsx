import { useState } from 'react';

import './SliamUploader.scss';
import { InboxOutlined } from '@ant-design/icons';
import { useQueryClient } from '@tanstack/react-query';
import {
  UploadProps,
  message,
  Button,
  Row,
  Col,
  Card,
  Tooltip,
  Alert,
  Upload,
} from 'antd';

import { AxiosError } from 'axios';
import incrementalFileType from './incrementalFileTypes';
import Uploader from './Uploader';
import useAxiosPrivate from '../../../hooks/useAxiosPrivate';
import { useProcessUploads } from '../../../hooks/mutations/data-management/useProcessUploads';
import { LogType } from '../../../models/LogType';
import { SliamUploaderConstants } from '../../../utils/constants';
import CSVUploads from '../CSVUploads/CSVUploads';
import { useUploadLogsSummary } from '../../../hooks/queries/data-management/useUploadLogsSummary';
import { useNotificationWithIcon } from '../../../hooks/useNotificationWithIcon';

const { Dragger } = Upload;

const fileTypes = [
  {
    type: 'service-coverage',
    title: 'Coverage Map',
  },
  {
    type: 'pid-master',
    title: 'PID Master',
  },
  {
    type: 'service-type',
    title: 'Service Type',
  },
  {
    type: 'asset-class-service-mapping',
    title: 'Customer Service Map',
  },
  {
    type: 'customer-site-import',
    title: 'Customer Site Data',
  },
  {
    type: 'asset-install-base',
    title: 'Asset IB Extract',
  },
  {
    type: 'asset-geotag-scan',
    title: 'Asset GeoTag Scan',
  },
  {
    type: 'mcn-data-extract',
    title: 'CFS/MCN Data Extract',
  },
];

const SliamUploader = () => {
  const { openNotificationWithIcon, contextHolder } = useNotificationWithIcon();
  const [currentStep, setCurrentStep] = useState(0);
  const uploadFileType = fileTypes[currentStep].type;
  const uploadFileTypeTitle = fileTypes[currentStep].title;

  const axiosPrivate = useAxiosPrivate();
  const queryClient = useQueryClient();

  const [inProgress, setInProgress] = useState(false);
  const [uploadSuccess, setUploadSuccess] = useState<boolean | null>(null);

  const [cmapCheckbox, setCmapCheckbox] = useState(false);

  const invalidateUploadLogs = () => {
    queryClient.invalidateQueries({ queryKey: ['upload-logs'] });
    queryClient.invalidateQueries({ queryKey: ['last-latest-uploads'] });
  };

  // fetch recent uploads summary
  const { data: latestUploads, refetch: refetchLatestUploadsSummary } =
    useUploadLogsSummary();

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
          invalidateUploadLogs();
          setInProgress(false);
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
      if (status === 'done') {
        message.success(`${info.file.name} file uploaded successfully.`);

        refetchLatestUploadsSummary();
        setInProgress(false);
        setCmapCheckbox(false);
      } else if (status === 'error') {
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

  const next = () => {
    setUploadSuccess(null);
    setCurrentStep(currentStep + 1);
  };

  const prev = () => {
    setUploadSuccess(null);
    setCurrentStep(currentStep - 1);
  };

  const processUploads = useProcessUploads();

  // Configure onSuccess/onError handlers for processUploads
  const handleProcessUploads = () => {
    processUploads.mutate(undefined, {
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
        invalidateUploadLogs();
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
  };

  return (
    <div className="bg-white p-4 rounded-xl">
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
                    handleProcessUploads();
                  }}
                >
                  Sync Data
                </Button>
              </Tooltip>
            }
          >
            <div className="alert-download mb-4">
              <Alert
                title="Files will be processed in the background once 'Sync Data' button has been clicked. You can view the status updates in the uploads table."
                type="info"
                showIcon
              />
            </div>

            <Uploader
              currentStep={currentStep}
              inProgress={inProgress}
              next={next}
              prev={prev}
              uploadSuccess={uploadSuccess}
              latestUploads={latestUploads?.data as LogType[]}
              cmapCheckbox={cmapCheckbox}
              setCmapCheckbox={setCmapCheckbox}
              dragable={
                <Dragger
                  name={props.name}
                  multiple={props.multiple}
                  accept={props.accept}
                  showUploadList={props.showUploadList}
                  customRequest={props.customRequest}
                  onChange={props.onChange}
                  onDrop={props.onDrop}
                  height={160}
                  disabled={inProgress}
                >
                  <p className="ant-upload-drag-icon !mb-3">
                    <InboxOutlined />
                  </p>
                  <p className="ant-upload-text !text-[11px]">
                    <span className="font-semibold">{uploadFileTypeTitle}</span>
                    <br />
                    Click or drag file to this area to upload
                  </p>
                  <p className="ant-upload-hint !text-[11px]">
                    Support for a single upload.
                  </p>
                </Dragger>
              }
            />
          </Card>
        </Col>
        <Col md={24} lg={24} xl={17}>
          <CSVUploads
            cardTitle="Uploads"
            view="uploader"
            refetchLatestUploadsSummary={refetchLatestUploadsSummary}
          />
        </Col>
      </Row>
    </div>
  );
};

export default SliamUploader;
