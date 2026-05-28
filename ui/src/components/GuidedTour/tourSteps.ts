import type { TourStepProps } from 'antd';
import React from 'react';

import { UserRole } from '../../auth/AuthProvider';

interface NavStepConfig {
  key: string;
  title: string;
  description: string;
}

const adminNavSteps: NavStepConfig[] = [
  {
    key: 'home',
    title: 'Home',
    description: 'Browse all customers and list of assets with latest updates.',
  },
  {
    key: 'assets',
    title: 'Assets',
    description:
      'View complete list of managed assets. Track and update your asset details.',
  },
  {
    key: 'contracts',
    title: 'Contracts',
    description: 'Browse all contracts.',
  },
  {
    key: 'customers',
    title: 'Customers',
    description:
      'Browse customers profiles, site information, and associated assets. View customer-specific dashboards.',
  },
  {
    key: 'control-panel',
    title: 'Control Panel',
    description: 'View service tag and site name changes of managed assets.',
  },
  {
    key: 'customer-map',
    title: 'Customer Map',
    description: 'Browse customers and their service mapping.',
  },
  {
    key: 'data-management',
    title: 'Data Management',
    description:
      'Import and manage data through CSV uploads. Handle bulk operations for assets, contracts, and customer records.',
  },
];

const userNavSteps: NavStepConfig[] = [
  {
    key: 'customers',
    title: 'Customers',
    description:
      'Browse customer and asset information. Access customer specific asset details and location history.',
  },
  {
    key: 'assets',
    title: 'Assets',
    description:
      'View complete list of managed assets. Track and update your asset details',
  },
];

const clientNavSteps: NavStepConfig[] = [
  {
    key: 'asset-list',
    title: 'Asset List',
    description:
      'View complete list of managed assets. Track and update your asset details.',
  },
];

export const getTourSteps = (
  role: string,
  releaseUpdates: React.ReactNode,
  navItemRefs: Record<string, HTMLElement | null>
): TourStepProps[] => {
  const whatsNewStep: TourStepProps = {
    title: "What's New",
    description: React.createElement('div', null, releaseUpdates),
    placement: 'center',
    style: { maxWidth: 350 },
  };

  let navSteps: NavStepConfig[];
  if (role === UserRole.admin) {
    navSteps = adminNavSteps;
  } else if (role === UserRole.ncrUser) {
    navSteps = userNavSteps;
  } else {
    navSteps = clientNavSteps;
  }

  const steps: TourStepProps[] = [whatsNewStep];

  navSteps.forEach((step) => {
    const ref = navItemRefs[step.key];
    if (ref) {
      steps.push({
        title: step.title,
        description: step.description,
        target: () => ref,
        style: { maxWidth: 300 },
      });
    }
  });

  return steps;
};
