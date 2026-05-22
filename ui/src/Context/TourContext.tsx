import React, {
  createContext,
  useCallback,
  useMemo,
  useRef,
  useState,
} from 'react';

export interface TourContextType {
  open: boolean;
  startTour: () => void;
  closeTour: () => void;
  navItemRefs: React.MutableRefObject<Record<string, HTMLElement | null>>;
}

export const TourContext = createContext<TourContextType | null>(null);

export const TourProvider: React.FC<{ children: React.ReactNode }> = ({
  children,
}) => {
  const [open, setOpen] = useState(false);
  const navItemRefs = useRef<Record<string, HTMLElement | null>>({});

  const startTour = useCallback(() => {
    setOpen(true);
  }, []);

  const closeTour = useCallback(() => {
    setOpen(false);
  }, []);

  const value = useMemo(
    () => ({ open, startTour, closeTour, navItemRefs }),
    [open, startTour, closeTour]
  );

  return <TourContext.Provider value={value}>{children}</TourContext.Provider>;
};
