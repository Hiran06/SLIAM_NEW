import { UserRole } from '../../auth/AuthProvider';
import PersistLogin from '../../auth/PersistLogin';
import RequireAuth from '../../auth/RequireAuth';
import NCRAssetList from '../NCR/NCRAssetList/NCRAssetList';

const NCRClientAssets = () => {
  const user = JSON.parse(localStorage.getItem('user') || '{}');
  return (
    <PersistLogin>
      <RequireAuth allowedRoles={[UserRole.client]}>
        <div className="flex mb-6 mt-4 justify-between items-center">
          <h1 className="text-3xl w-auto">Asset List</h1>
          <div className="font-semibold">
            <span>{user?.name}</span>
          </div>
        </div>
        <NCRAssetList />
      </RequireAuth>
    </PersistLogin>
  );
};

export default NCRClientAssets;
