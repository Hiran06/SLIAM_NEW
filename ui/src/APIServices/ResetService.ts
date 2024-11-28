import { axiosPrivate } from '../api/axios';

export const resetDataSerivce = () => {
  return axiosPrivate({
    url: '/data/reset',
    method: 'DELETE',
  });
};
