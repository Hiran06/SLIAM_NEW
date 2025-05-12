import React, { useEffect } from 'react';

import { Button, Checkbox, Collapse, Spin } from 'antd';

import { LogType } from '../../../models/LogType';
import { SliamUploaderConstants } from '../../../utils/constants';
import { convertDate } from '../../../utils/ConvertDate';
import { lastUploadedFileSummary } from '../../../utils/helpers';
import type { NotificationType, UploaderTabs } from '../../../utils/types';

type PROPS = {
  dragable: React.ReactNode;
  currentStep: number;
  inProgress: boolean;
  next: () => void;
  prev: () => void;
  uploadSuccess: boolean | null;
  downloadSummaryFile: (log: LogType, fileName: string) => void;
  openNotificationWithIcon: (
    type: NotificationType,
    title: string,
    description: string
  ) => void;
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
      <span className="rounded-full h-6 w-6 text-xs bg-ncr-brand-dark-teal text-white p-1 text-center">
        {id}
      </span>
    );
  }
  if (!inProgress && !uploadSuccess && activeTab === id) {
    return (
      <span className="rounded-full h-6 w-6 text-xs bg-red-500 text-white p-1 text-center">
        x
      </span>
    );
  }
  if (!inProgress && uploadSuccess && activeTab === id) {
    return (
      <span className="rounded-full h-6 w-6 text-xs bg-ncr-brand-dark-teal text-white p-1 text-center">
        ✓
      </span>
    );
  }
  return (
    <span className="rounded-full h-6 w-6 text-xs text-gray-300 border border-solid !border-gray-300 p-1 text-center">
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
  downloadSummaryFile,
  openNotificationWithIcon,
  latestUploads,
  cmapCheckbox,
  setCmapCheckbox,
}: PROPS) => {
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

  const handleDownloadSummaryFile = (
    log: LogType,
    fileName: string | undefined
  ) => {
    if (
      log.progressStatus === SliamUploaderConstants.STATUS.COMPLETED ||
      log.progressStatus === SliamUploaderConstants.STATUS.FAILED
    ) {
      downloadSummaryFile(log, fileName as string);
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
        expandIconPosition="end"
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
              <div className="flex justify-start space-x-2">
                <CollapsibleHeader
                  activeTab={activeTab[0]}
                  id={id}
                  inProgress={inProgress}
                  uploadSuccess={uploadSuccess}
                />
                <div className="flex flex-col self-center">
                  <span
                    className={`self-start ${
                      currentStep !== i && `text-black/25`
                    }`}
                  >
                    {title}
                  </span>
                  <div className="self-start text-xs flex space-x-1">
                    {!fileSummary.summaryFile && !fileSummary.uploadedAt && (
                      <span className="text-black/25">No file uploaded</span>
                    )}
                    {fileSummary.summaryFile && fileSummary.uploadedAt && (
                      <>
                        {currentStep === i && (
                          <>
                            <Button
                              type="link"
                              color="primary"
                              className="self-center text-xs p-0"
                              disabled={currentStep !== i}
                              onClick={() =>
                                handleDownloadSummaryFile(
                                  fileRecord,
                                  fileSummary.summaryFile as string
                                )
                              }
                            >
                              Download
                            </Button>
                            <span
                              className={`rounded-full ${
                                currentStep === i
                                  ? `bg-ncr-brand-dark-teal`
                                  : `bg-black/25`
                              }  h-1 w-1 self-center`}
                            >
                              &nbsp;
                            </span>
                          </>
                        )}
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
