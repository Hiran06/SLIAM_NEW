import type { ReactNode } from 'react';

export interface ReleaseNote {
  releaseDate: string; // MM/DD/YYYY
  updates: ReactNode;
  version?: string;
}

export const releaseNotes: ReleaseNote[] = [
  {
    releaseDate: '05/18/2026',
    updates: (
      <ul className=" list-disc py-2 px-4 space-y-2 [&>li>span]:font-semibold [&>li>span]:pr-1 ">
        <li>
          <span>Cleaner, Modern Layout:</span>
          Simplified structure with better spacing and alignment.
        </li>
        <li>
          <span>Improved Navigation:</span>
          Streamlined left-side nav for quicker access to Customers, Assets, and
          other key modules.
        </li>
        <li>
          <span>Enhanced Readability:</span>
          Clear typography and structured metadata improve visibility and reduce
          cognitive load.
        </li>
        <li>
          <span>Better Information Hierarchy:</span>
          Logically grouped data for faster comprehension.
        </li>
        <li>
          <span>Optimized Table Experience:</span>
          Improved alignment and spacing for easier large-data reviews.
        </li>
        <li>
          <span>Consistent UI Design:</span>
          Standardized buttons, tabs, labels, and cards for a cohesive
          experience.
        </li>
        <li>
          <span>Reduced Visual Clutter:</span>
          Removed unnecessary elements for a more focused workflow.
        </li>
      </ul>
    ),
    version: '1.7.1',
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
