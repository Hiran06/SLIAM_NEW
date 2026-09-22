import React, { useContext, useEffect, useMemo, useState } from 'react';

import { Tour } from 'antd';

import useAuth from '../../hooks/useAuth';
import { getLatestRelease } from '../../utils/releaseNotes';
import { getUserRole } from '../../utils/userRole';
import { TourContext } from '../../Context/TourContext';
import { getTourSteps } from './tourSteps';

const TOUR_STORAGE_PREFIX = 'tour-seen-';

const GuidedTour: React.FC = () => {
  const tourContext = useContext(TourContext);
  const { auth } = useAuth();
  const [autoTriggered, setAutoTriggered] = useState(false);

  const role = useMemo(() => getUserRole(auth), [auth]);

  const latestRelease = useMemo(
    () => (role ? getLatestRelease(role, new Date()) : null),
    [role]
  );

  // Auto-trigger tour on first render if not already seen for this release
  useEffect(() => {
    if (!tourContext || !latestRelease || !role || autoTriggered) return;

    const storageKey = `${TOUR_STORAGE_PREFIX}${role}-${latestRelease.releaseDate}`;
    const alreadySeen = localStorage.getItem(storageKey);

    if (!alreadySeen) {
      // Small delay to ensure refs are registered
      const timer = setTimeout(() => {
        tourContext.startTour();
        setAutoTriggered(true);
      }, 500);
      return () => clearTimeout(timer);
    }
  }, [tourContext, latestRelease, role, autoTriggered]);

  if (!tourContext || !latestRelease || !role) return null;

  const steps = getTourSteps(
    role,
    latestRelease.updates,
    tourContext.navItemRefs.current
  );

  const handleClose = () => {
    tourContext.closeTour();
    const storageKey = `${TOUR_STORAGE_PREFIX}${role}-${latestRelease.releaseDate}`;
    localStorage.setItem(storageKey, 'true');
  };

  return (
    <Tour
      open={tourContext.open}
      onClose={handleClose}
      onFinish={handleClose}
      steps={steps}
      placement="right"
      gap={{ radius: 32, offset: 8 }}
    />
  );
};

export default GuidedTour;
