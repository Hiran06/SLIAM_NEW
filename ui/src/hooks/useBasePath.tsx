import { useLocation, useParams } from 'react-router-dom';

const useBasePath = () => {
  const location = useLocation();
  const params = useParams<Record<string, string>>();

  // TODO: come back to this when investor/originator is refactored
  // to be fetched by id instead of name
  return Object.values(params).reduce(
    (path, param) => path?.replace(`/${param?.replaceAll(' ', '%20')}`, ''),
    location.pathname
  );
};

export default useBasePath;
