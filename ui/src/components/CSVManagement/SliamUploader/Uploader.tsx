import React from 'react';

import { Button, Checkbox, Collapse, Spin } from 'antd';

import { AxiosError } from 'axios';
import { LogType } from '../../../models/LogType';
import { SliamUploaderConstants } from '../../../utils/constants';
import { convertDate } from '../../../utils/ConvertDate';
import {
  fileDownloadErrorCodes,
  lastUploadedFileSummary,
  sliamUploaderFileType,
} from '../../../utils/helpers';
import type { UploaderTabs } from '../../../utils/types';
import { useDownloadExtract } from '../../../hooks/mutations/data-management/useDownloadExtract';
import { useNotificationWithIcon } from '../../../hooks/useNotificationWithIcon';

type PROPS = {
  dragable: React.ReactNode;
  currentStep: number;
  inProgress: boolean;
  next: () => void;
  prev: () => void;
  uploadSuccess: boolean | null;
  latestUploads: LogType[];
  cmapCheckbox: boolean;
  setCmapCheckbox: React.Dispatch<React.SetStateAction<boolean>>;
};

const tabs: UploaderTabs[] = [
  {
    title: 'Coverage Map',
    fileType: 'ServiceCoverage',
  },
  {
    title: 'Product ID Map',
    fileType: 'PIDMaster',
  },
  {
    title: 'Service Type',
    fileType: 'ServiceType',
  },
  {
    title: 'Customer Service Map',
    fileType: 'AssetClassServiceMap',
  },
  {
    title: 'Customer Site Data',
    fileType: 'customer_site',
  },
  {
    title: 'Base Asset',
    fileType: 'asset_ib_extract',
  },
  {
    title: 'Geo Tag Data',
    fileType: 'asset_geotag_scan',
  },
  {
    title: 'CFS/MCN Data Extract',
    fileType: 'service_contract',
  },
];

const CollapsibleHeader = ({
  activeTab,
  id,
  inProgress,
  uploadSuccess,
}: {
  activeTab: string;
  id: string;
  inProgress: boolean;
  uploadSuccess: boolean | null;
}) => {
  if (inProgress && uploadSuccess === null && activeTab === id) {
    return <Spin size="small" className="self-center" />;
  }
  if (!inProgress && uploadSuccess === null && activeTab === id) {
    return (
      <span className="rounded-full h-6 w-6 bg-ncr-brand-dark-teal text-white p-0.5 text-center">
        {id}
      </span>
    );
  }
  if (!inProgress && !uploadSuccess && activeTab === id) {
    return (
      <span className="rounded-full h-6 w-6 bg-red-500 text-white p-0.5 text-center">
        x
      </span>
    );
  }
  if (!inProgress && uploadSuccess && activeTab === id) {
    return (
      <span className="rounded-full h-6 w-6 bg-ncr-brand-dark-teal text-white p-0.5 text-center">
        ✓
      </span>
    );
  }
  return (
    <span className="rounded-full h-6 w-6 text-gray-300 border border-solid !border-gray-300 p-0.5 text-center">
      {id}
    </span>
  );
};

const Uploader = ({
  dragable,
  currentStep,
  inProgress,
  next,
  prev,
  uploadSuccess,
  latestUploads,
  cmapCheckbox,
  setCmapCheckbox,
}: PROPS) => {
  const { openNotificationWithIcon } = useNotificationWithIcon();
  const downloadExtract = useDownloadExtract();
  const [activeTab, setActiveTab] = React.useState(['1']);

  const handleNext = () => {
    setActiveTab([String(currentStep + 1 + 1)]);
    next();
  };
  const handlePrev = () => {
    setActiveTab([String(currentStep + 1 - 1)]);
    prev();
  };

  const enableNext = () => {
    const fileRecord = latestUploads?.find(
      (lp: LogType) => lp.fileType === tabs[currentStep].fileType
    );
    if (
      fileRecord?.summaryFile &&
      fileRecord?.uploadedAt &&
      (fileRecord.progressStatus === SliamUploaderConstants.STATUS.COMPLETED ||
        fileRecord.progressStatus === SliamUploaderConstants.STATUS.FAILED)
    ) {
      return false;
    }
    return true;
  };

  const enableCustomerMapServiceCheckbox = () => {
    const fileRecord = latestUploads?.find(
      (lp: LogType) => lp.fileType === tabs[currentStep].fileType
    );
    if (
      currentStep === 3 &&
      fileRecord?.summaryFile &&
      fileRecord?.uploadedAt &&
      (fileRecord.progressStatus === SliamUploaderConstants.STATUS.COMPLETED ||
        fileRecord.progressStatus === SliamUploaderConstants.STATUS.FAILED)
    ) {
      return true;
    }
    return false;
  };

  const handleDownloadSummaryFile = (log: LogType) => {
    if (
      log.progressStatus === SliamUploaderConstants.STATUS.COMPLETED ||
      log.progressStatus === SliamUploaderConstants.STATUS.FAILED
    ) {
      downloadExtract.mutate(
        {
          logId: log.id,
          fileName: log.summaryFile,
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
              error instanceof AxiosError ? error.response?.data?.text() : null;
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
          },
        }
      );
    }
    if (log.progressStatus === SliamUploaderConstants.STATUS.IN_PROGRESS) {
      openNotificationWithIcon(
        'info',
        'Summary file is not ready',
        'The file is being processed, please wait for the file to be ready. To check updated status, please click on Refresh'
      );
    }
    if (log.progressStatus === SliamUploaderConstants.STATUS.FILE_PERSISTED) {
      openNotificationWithIcon(
        'info',
        'Summary file is not ready',
        'Please process the file by clicking on Sync Data button to generate summary file'
      );
    }
  };

  return (
    <>
      <Collapse
        ghost
        defaultActiveKey={activeTab}
        accordion
        expandIconPlacement="end"
        activeKey={activeTab}
        className="sliamuploader-collapse"
        items={tabs.map(({ title, fileType }, i) => {
          const id = String(i + 1);
          const fileSummary = lastUploadedFileSummary(fileType, latestUploads);
          const fileRecord = latestUploads?.find(
            (lp: LogType) => lp.fileType === fileType
          ) as LogType;
          return {
            key: id,
            label: (
              <div className="flex justify-start gap-2 w-full">
                <CollapsibleHeader
                  activeTab={activeTab[0]}
                  id={id}
                  inProgress={inProgress}
                  uploadSuccess={uploadSuccess}
                />
                <div className="flex flex-col self-center">
                  <div className="flex gap-1 justify-start items-center">
                    <span
                      className={`self-start ${
                        currentStep !== i && `text-black/25`
                      }`}
                    >
                      {title}
                    </span>
                    {fileSummary.summaryFile && fileSummary.uploadedAt && (
                      <>
                        {currentStep === i && (
                          <Button
                            type="link"
                            color="primary"
                            className="p-0 !h-0"
                            disabled={currentStep !== i}
                            onClick={() =>
                              handleDownloadSummaryFile(fileRecord)
                            }
                          >
                            - Download
                          </Button>
                        )}
                      </>
                    )}
                  </div>
                  <div className="self-start flex gap-1">
                    {!fileSummary.summaryFile && !fileSummary.uploadedAt && (
                      <span className="text-black/25">No file uploaded</span>
                    )}
                    {fileSummary.summaryFile && fileSummary.uploadedAt && (
                      <>
                        <span
                          className={`self-center ${
                            currentStep === i
                              ? `text-ncr-brand-dark-teal`
                              : `text-black/25`
                          }`}
                        >
                          Last Uploaded: {convertDate(fileSummary.uploadedAt)}
                        </span>
                      </>
                    )}
                  </div>
                </div>
              </div>
            ),
            showArrow: false,
            children: (
              <>
                {dragable}
                <Checkbox
                  className="mt-3"
                  disabled={!enableCustomerMapServiceCheckbox()}
                  style={{
                    display:
                      currentStep === 3 && fileSummary.summaryFile
                        ? 'flex'
                        : 'none',
                  }}
                  checked={cmapCheckbox}
                  onChange={(e) => setCmapCheckbox(e.target.checked)}
                >
                  Please note checking the box will be considered full refresh
                </Checkbox>
              </>
            ),
          };
        })}
      />
      <br />
      <div
        className={`flex ${
          currentStep === 0 ? 'justify-end' : 'justify-between'
        } `}
      >
        {currentStep > 0 && (
          <Button
            type="default"
            style={{ margin: '0 8px' }}
            onClick={handlePrev}
            disabled={inProgress}
          >
            Previous
          </Button>
        )}
        {currentStep >= 0 &&
        currentStep < SliamUploaderConstants.FILE_TYPE_COUNT ? (
          <Button
            type="primary"
            loading={inProgress}
            onClick={handleNext}
            disabled={inProgress || enableNext()}
          >
            Next
          </Button>
        ) : null}
      </div>
    </>
  );
};

export default Uploader;
