import type { ReactNode } from 'react';

import { UserRole } from '../auth/AuthProvider';

export interface ReleaseNote {
  releaseDate: string; // MM/DD/YYYY
  updates: Partial<Record<UserRole, ReactNode>>;
  version?: string;
}

export interface ResolvedReleaseNote {
  releaseDate: string;
  updates: ReactNode;
  version?: string;
}

const commonUpdates: ReactNode = (
  <ul className=" list-disc py-2 px-4 space-y-2 [&>li>span]:font-semibold [&>li>span]:pr-1 ">
    <li>Enhanced application performance</li>
    <li>Improved platform security</li>
  </ul>
);

const adminUpdates: ReactNode = (
  <span>
    Release <b>2.2.0</b> Users can now request to Add, Move, Move & Add or
    Cancel entitlement on an asset. These manual requests can be managed by
    Internal Users through Control Panel. Asset Information now shows each
    asset(s) scan history and geotag verification status. .
  </span>
);

const ncrUserUpdates: ReactNode = (
  <span>
    Release <b>2.2.0</b> Users can now request to Add, Move, Move & Add or
    Cancel entitlement on an asset. These manual requests can be managed by
    Internal Users through Control Panel. Asset Information now shows each
    asset(s) scan history and geotag verification status. .
  </span>
);

const clientUpdates: ReactNode = (
  <span>
    Release <b>2.2.0</b> Users can now request to Add, Move, Move & Add or
    Cancel entitlement on an asset. .
  </span>
);

export const releaseNotes: ReleaseNote[] = [
  {
    releaseDate: '11/3/2026',
    updates: {
      [UserRole.admin]: adminUpdates,
      [UserRole.ncrUser]: ncrUserUpdates,
      [UserRole.client]: clientUpdates,
    },
    version: '2.2.0',
  },
];

/**
 * Returns the most recent release for the given role where
 * releaseDate <= currentDate and role-specific content exists.
 * Releases without content for the given role are skipped.
 */
export const getLatestRelease = (
  role: UserRole | string,
  currentDate: Date = new Date()
): ResolvedReleaseNote | null => {
  const filtered = releaseNotes
    .filter((note) => {
      const [month, day, year] = note.releaseDate.split('/').map(Number);
      const releaseDate = new Date(year, month - 1, day);
      return (
        releaseDate <= currentDate &&
        note.updates[role as UserRole] !== undefined
      );
    })
    .sort((a, b) => {
      const [am, ad, ay] = a.releaseDate.split('/').map(Number);
      const [bm, bd, by] = b.releaseDate.split('/').map(Number);
      return (
        new Date(by, bm - 1, bd).getTime() - new Date(ay, am - 1, ad).getTime()
      );
    });

  if (filtered.length === 0) return null;

  const latest = filtered[0];
  return {
    releaseDate: latest.releaseDate,
    version: latest.version,
    updates: latest.updates[role as UserRole],
  };
};
