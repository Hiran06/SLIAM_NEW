import { UserRole } from '../auth/AuthProvider';

/**
 * Resolves the current user's primary role from the auth object's `roles`
 * array. Returns '' if no known role is present.
 */
export const getUserRole = (
  auth: { roles?: string[] } | null
): UserRole | '' => {
  if (auth?.roles?.includes(UserRole.admin)) return UserRole.admin;
  if (auth?.roles?.includes(UserRole.ncrUser)) return UserRole.ncrUser;
  if (auth?.roles?.includes(UserRole.client)) return UserRole.client;
  return '';
};
