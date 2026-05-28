import { notification } from 'antd';
import React from 'react';

type NotificationType = 'success' | 'info' | 'warning' | 'error';

export const useNotificationWithIcon = () => {
  const [api, contextHolder] = notification.useNotification();
  const openNotificationWithIcon = (
    type: NotificationType,
    title: string,
    description: string | React.ReactNode,
    duration?: number | false
  ) => {
    api[type]({
      title,
      description,
      duration: duration === false ? 0 : duration,
    });
  };
  return { openNotificationWithIcon, contextHolder };
};
