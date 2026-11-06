/* eslint-disable camelcase */
import React from 'react';

import {
  BookFilled,
  BugFilled,
  DatabaseFilled,
  LockFilled,
  SoundFilled,
} from '@ant-design/icons';
import { List } from 'antd';
import { UserRole } from '../../auth/AuthProvider';
import useAuth from '../../hooks/useAuth';
import { axiosPrivate } from '../../api/axios';

const SLiAM_SMART_HELP_URL =
  'https://app.smartsheet.com/b/form/2e7c21138bcc4fd183ccc03ba7ef2300';

const USER_MANUAL_FILE_IDS: Record<string, string> = {
  [UserRole.admin]: '100',
  [UserRole.ncrUser]: '100',
  [UserRole.client]: '101',
};

const getUserManualFileId = (roles?: string[]) => {
  if (roles?.includes(UserRole.client)) return USER_MANUAL_FILE_IDS[UserRole.client];
  if (roles?.includes(UserRole.admin)) return USER_MANUAL_FILE_IDS[UserRole.admin];
  if (roles?.includes(UserRole.ncrUser)) return USER_MANUAL_FILE_IDS[UserRole.ncrUser];
  return USER_MANUAL_FILE_IDS[UserRole.admin];
};

type HelpItem = {
  title: string;
  visible: string;
  link: string;
  isDownload?: boolean;
};

const requiredHelpTitle: HelpItem[] = [
  { title: 'User Access', visible: 'login', link: SLiAM_SMART_HELP_URL },
  {
    title: 'Data Discrepancies',
    visible: 'dashboard',
    link: SLiAM_SMART_HELP_URL,
  },
  {
    title: 'Feedback and Suggestions',
    visible: 'dashboard',
    link: SLiAM_SMART_HELP_URL,
  },
  { title: 'Bug', visible: 'dashboard', link: SLiAM_SMART_HELP_URL },
];

const requiredHelpIcon = [
  <LockFilled key="1" />,
  <DatabaseFilled key="2" />,
  <SoundFilled key="3" />,
  <BugFilled key="4" />,
  <BookFilled key="5" />,
];

interface RequiredHelpProps {
  page: string;
}

export const RequiredHelp = ({ page }: RequiredHelpProps) => {
  const { auth } = useAuth();
  const userManualFileId = getUserManualFileId(auth?.roles);
  const userManualUrl = `${import.meta.env.VITE_APP_API_URL}/impex/manual/download?fileId=${userManualFileId}`;

  const handleManualDownload = async () => {
    try {
      const response = await axiosPrivate.get(
        `/impex/manual/download?fileId=${userManualFileId}`,
        { responseType: 'blob' }
      );

      const contentDisposition = response.headers['content-disposition'] || '';
      const filenameMatch = /filename\s*=\s*"?([^";]+)"?/.exec(contentDisposition);
      const fileName = filenameMatch?.[1] || 'user-manual.pdf';

      const blob = new Blob([response.data]);
      const url = window.URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', fileName);
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    } catch (error) {
      console.error('Manual download failed', error);
      window.open(userManualUrl, '_blank');
    }
  };

  const options = [
    ...requiredHelpTitle,
    {
      title: 'User Manual',
      visible: 'dashboard',
      link: userManualUrl,
      isDownload: true,
    },
  ].filter((item) => item.visible === page);

  return (
    <List
      header={
        <span className="text-ncr-brand-gray-500 text-xs ml-4">
          Need Help or Report an Issue?
        </span>
      }
      style={{ borderBlockEnd: 0 }}
      size="small"
      dataSource={options}
      renderItem={(item, index) => (
        <List.Item
          style={{ borderBlockEnd: 0, cursor: 'pointer' }}
          className="hover:shadow-md hover:rounded-md "
          onClick={() => {
            if (item.isDownload) {
              void handleManualDownload();
              return;
            }
            window.open(item.link, '_blank');
          }}
        >
          <div className="flex items-center gap-3 text-ncr-brand-dark-teal text-xs">
            <span className="text-lg">{requiredHelpIcon[index]}</span>
            {item.title}
          </div>
        </List.Item>
      )}
    />
  );
};
