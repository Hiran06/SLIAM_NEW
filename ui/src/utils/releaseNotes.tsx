import type { ReactNode } from 'react';

export interface ReleaseNote {
  releaseDate: string; // MM/DD/YYYY
  updates: ReactNode;
  version?: string;
}

export const releaseNotes: ReleaseNote[] = [
  {
    releaseDate: '07/14/2026',
    updates: (
      <ul className=" list-disc py-2 px-4 space-y-2 [&>li>span]:font-semibold [&>li>span]:pr-1 ">
        <li>Enhanced application performance</li>
        <li>Improved platform security</li>
      </ul>
    ),
    version: '1.7.2',
  },
];

/**
 * Returns the most recent release where releaseDate <= currentDate.
 */
export const getLatestRelease = (
  currentDate: Date = new Date()
): ReleaseNote | null => {
  const filtered = releaseNotes
    .filter((note) => {
      const [month, day, year] = note.releaseDate.split('/').map(Number);
      const releaseDate = new Date(year, month - 1, day);
      return releaseDate <= currentDate;
    })
    .sort((a, b) => {
      const [am, ad, ay] = a.releaseDate.split('/').map(Number);
      const [bm, bd, by] = b.releaseDate.split('/').map(Number);
      return (
        new Date(by, bm - 1, bd).getTime() - new Date(ay, am - 1, ad).getTime()
      );
    });

  return filtered.length > 0 ? filtered[0] : null;
};
