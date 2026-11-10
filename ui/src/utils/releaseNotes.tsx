import type { ReactNode } from 'react';

import { axiosPrivate } from '../api/axios';
import { UserRole } from '../auth/AuthProvider';
import { useNotificationWithIcon } from '../hooks/useNotificationWithIcon';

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

interface UserGuideLinkProps {
  fileId: string;
  fileName: string;
  children: ReactNode;
}

const UserGuideLink = ({ fileId, fileName, children }: UserGuideLinkProps) => {
  const { openNotificationWithIcon, contextHolder } = useNotificationWithIcon();
  const encodedFileId = encodeURIComponent(fileId);
  const downloadPath = `/impex/manual/download?fileId=${encodedFileId}`;

  const downloadGuide = async () => {
    try {
      const response = await axiosPrivate.get(downloadPath, {
        responseType: 'blob',
      });
      const url = window.URL.createObjectURL(new Blob([response.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', fileName);
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
      openNotificationWithIcon('success', 'Success', 'Download successful.');
    } catch {
      openNotificationWithIcon(
        'error',
        'Download failed',
        'Unable to download the user guide. Please try again.'
      );
    }
  };

  return (
    <>
      {contextHolder}
      <a
        className="text-ncr-brand-dark-teal underline"
        href={axiosPrivate.getUri({ url: downloadPath })}
        onClick={(event) => {
          event.preventDefault();
          downloadGuide();
        }}
      >
        {children}
      </a>
    </>
  );
};

const ncrUserGuideLink = (
  <UserGuideLink
    fileId="100"
    fileName="Intelligent Asset Manager Internal User Guide.pdf"
  >
    NCR User Guide
  </UserGuideLink>
);

const customerUserGuideLink = (
  <UserGuideLink
    fileId="101"
    fileName="Intelligent Asset Manager Customer User Guide.pdf"
  >
    Customer User Guide
  </UserGuideLink>
);

const commonUpdates: ReactNode = (
  <ul className=" list-disc py-2 px-4 space-y-2 [&>li>span]:font-semibold [&>li>span]:pr-1 ">
    <li>Enhanced application performance</li>
    <li>Improved platform security</li>
  </ul>
);

const adminUpdates: ReactNode = (
  <div>
    <span>
      This release introduces a new way to manage customer-requested asset
      entitlement changes and improves visibility into asset updates and
      location validation.
    </span>
    <ul className="list-disc py-2 px-4 space-y-2 [&>li>span]:font-semibold [&>li>span]:pr-1">
      <li>
        <b>Submit entitlement change requests:</b> You can now submit Add, Move,
        Add & Move, or Cancel requests for an asset directly through IAM.
        Submitted requests will be reviewed and managed by the IAM Help team.
      </li>{' '}
      <li>
        {' '}
        <b>Track pending customer requests:</b> The Customer Asset List now
        displays a Pending Customer Requested Update indicator for assets with
        an open request. You can filter the list using this indicator, and the
        status is also included in CSV exports.
      </li>
      <li>
        {' '}
        <b>Improved location validation transparency:</b> Asset Information now
        displays the SRs/Tasks that triggered location validation or a potential
        Auto-Move, providing better visibility into why an asset location is
        being evaluated.
      </li>
    </ul>
    <span>
      <b>Need help?</b> See the {ncrUserGuideLink} for step-by-step instructions
      on submitting and tracking requests.
    </span>
  </div>
);

const ncrUserUpdates: ReactNode = (
  <div>
    <span>
      This release introduces a new way to manage customer-requested asset
      entitlement changes and improves visibility into asset updates and
      location validation.
    </span>
    <ul className="list-disc py-2 px-4 space-y-2 [&>li>span]:font-semibold [&>li>span]:pr-1">
      <li>
        <b>Submit entitlement change requests:</b> You can now submit Add, Move,
        Add & Move, or Cancel requests for an asset directly through IAM.
        Submitted requests will be reviewed and managed by the IAM Help team.
      </li>{' '}
      <li>
        {' '}
        <b>Track pending customer requests:</b> The Customer Asset List now
        displays a Pending Customer Requested Update indicator for assets with
        an open request. You can filter the list using this indicator, and the
        status is also included in CSV exports.
      </li>
      <li>
        {' '}
        <b>Improved location validation transparency:</b> Asset Information now
        displays the SRs/Tasks that triggered location validation or a potential
        Auto-Move, providing better visibility into why an asset location is
        being evaluated.
      </li>
    </ul>
    <span>
      <b>Need help?</b> See the {ncrUserGuideLink} for step-by-step instructions
      on submitting and tracking requests.
    </span>
  </div>
);

const clientUpdates: ReactNode = (
  <div>
    <span>
      This release makes it easier to request changes to your assets and track
      requests that are still being processed.
    </span>
    <ul className="list-disc py-2 px-4 space-y-2 [&>li>span]:font-semibold [&>li>span]:pr-1">
      <li>
        <b>Submit asset change requests:</b> You can now submit Add, Move, Add &
        Move, or Cancel requests for an asset directly through IAM.
      </li>{' '}
      <li>
        {' '}
        <b>Track pending requests:</b> The Customer Asset List now displays a
        Pending Customer Requested Update indicator for assets with an open
        request. You can filter the list using this indicator, and the status is
        also included in CSV exports.
      </li>
    </ul>
    <span>
      <b>Need help?</b> See the {customerUserGuideLink} for step-by-step
      instructions on submitting and tracking requests. can now request to Add,
      Move, Add & Move or Cancel entitlement on an asset.
    </span>
  </div>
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
