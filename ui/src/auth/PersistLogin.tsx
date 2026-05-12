import useAuth from '../hooks/useAuth';

const PersistLogin = ({ children }: any) => {
  const { auth } = useAuth();

  return <>{children}</>;
};

export default PersistLogin;
