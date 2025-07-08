/* eslint-disable camelcase */
import React from 'react';

import {
  BugFilled,
  DatabaseFilled,
  LockFilled,
  SoundFilled,
} from '@ant-design/icons';
import { List } from 'antd';

const SLiAM_SMART_HELP_URL =
  'https://app.smartsheet.com/b/form/2e7c21138bcc4fd183ccc03ba7ef2300';

const requiredHelpTitle = [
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
];

interface RequiredHelpProps {
  page: string;
}

export const RequiredHelp = ({ page }: RequiredHelpProps) => {
  const options: { title: string; visible: string; link: string }[] =
    requiredHelpTitle.filter((item) => item.visible === page);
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
          className="hover:shadow-md hover:rounded-md"
        >
          <div className="flex items-center gap-3">
            <span className="text-ncr-brand-dark-teal text-lg">
              {requiredHelpIcon[index]}
            </span>
            <a
              rel="noreferrer"
              target="_blank"
              href={item.link}
              className="text-ncr-brand-dark-teal text-xs"
            >
              {item.title}
            </a>
          </div>
        </List.Item>
      )}
    />
  );
};
