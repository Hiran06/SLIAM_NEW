import { useState } from 'react';

import { Button, Card, Modal, Tabs, TabsProps } from 'antd';

import { resetDataSerivce } from '../../APIServices/ResetService';
import CSVUploads from '../CSVManagement/CSVUploads/CSVUploads';
import Downloader from '../CSVManagement/Downloader/Downloader';
import Reporting from '../CSVManagement/Reporting/Reporting';
import SliamUploader from '../CSVManagement/SliamUploader/SliamUploader';
import { useNotificationWithIcon } from '../../hooks/useNotificationWithIcon';
import { GenericTabs } from '../comman/GenericTabs';
import RequireAuth from '../../auth/RequireAuth';
import PersistLogin from '../../auth/PersistLogin';
import { UserRole } from '../../auth/AuthProvider';

const DataManagementHeader = () => {
  const { openNotificationWithIcon, contextHolder } = useNotificationWithIcon();
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [resetLoader, setResetLoader] = useState(false);

  const resetHandler = () => {
    setIsModalOpen(true);
  };

  const handleConfirm = async () => {
    setResetLoader(true);
    try {
      const response = await resetDataSerivce();
      if (response.status === 200) {
        openNotificationWithIcon(
          'success',
          'Success',
          'Reset data successfully, page will reload in 3 seconds...'
        );
        setResetLoader(false);
        setIsModalOpen(false);
        setTimeout(() => {
          window.location.reload();
        }, 3000);
      }
    } catch (e) {
      openNotificationWithIcon(
        'error',
        'Error',
        'Something went wrong, please try again'
      );
      setIsModalOpen(false);
      setResetLoader(false);
    }
  };

  const handleCancel = () => {
    setIsModalOpen(false);
  };

  return (
    <>
      {contextHolder}
      <Modal
        title={<span className="text-2xl font-normal">Reset Data</span>}
        open={isModalOpen}
        onOk={handleConfirm}
        onCancel={handleCancel}
        okText="Confirm"
        okButtonProps={{ loading: resetLoader }}
      >
        <p>
          Please click on <b>Confirm</b> to reset data <br />
          (This action is irreversible once confirmed) To abort click{' '}
          <b>Cancel</b>
        </p>
      </Modal>

      {import.meta.env.VITE_APP_ENV !== 'prod' && (
        <Button
          disabled={import.meta.env.VITE_APP_ENV === 'prod'}
          type="default"
          size="large"
          className="self-center"
          danger
          onClick={resetHandler}
        >
          Reset Data
        </Button>
      )}
    </>
  );
};

const DataManagement = () => {
  const items: TabsProps['items'] = [
    {
      label: 'Uploader',
      key: 'sliamUploader',
      children: <SliamUploader />,
    },

    {
      label: 'Upload History',
      key: 'upload-history',
      children: <CSVUploads />,
    },
    {
      label: 'Downloads',
      key: 'downloader',
      children: <Downloader />,
    },
    {
      label: 'Reports',
      key: 'reports',
      children: <Reporting />,
    },
  ];

  return (
    <>
      <PersistLogin>
        <RequireAuth allowedRoles={[UserRole.admin]}>
          <div className="flex mb-6 mt-4 justify-between items-center">
            <h1 className="text-3xl w-auto">Data Management</h1>
            <DataManagementHeader />
          </div>
          <GenericTabs tabs={items} defaultActiveKey="1" />
        </RequireAuth>
      </PersistLogin>
    </>
  );
};

export default DataManagement;
