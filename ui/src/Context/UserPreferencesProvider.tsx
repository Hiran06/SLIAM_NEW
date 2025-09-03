import React, {
  createContext,
  useContext,
  useState,
  useEffect,
  useMemo,
  ReactNode,
} from 'react';

export type UserPreferencesContextType = {
  pageSize: number;
  setPageSize: (size: number) => void;
};

export const UserPreferencesContext = createContext<
  UserPreferencesContextType | undefined
>(undefined);

type UserPreferencesProviderProps = {
  children: ReactNode;
};

const DEFAULT_PAGE_SIZE = 20;
const PAGE_SIZE_STORAGE_KEY = 'userPreferences_pageSize';

export const UserPreferencesProvider = ({
  children,
}: UserPreferencesProviderProps) => {
  const [pageSize, setPageSizeState] = useState<number>(() => {
    // Initialize from localStorage if available
    const storedPageSize = localStorage.getItem(PAGE_SIZE_STORAGE_KEY);
    if (storedPageSize) {
      const parsedSize = parseInt(storedPageSize, 10);
      return Number.isNaN(parsedSize) ? DEFAULT_PAGE_SIZE : parsedSize;
    }
    return DEFAULT_PAGE_SIZE;
  });

  const setPageSize = (size: number) => {
    // Validate the page size (should be a positive number)
    if (size > 0) {
      setPageSizeState(size);
      localStorage.setItem(PAGE_SIZE_STORAGE_KEY, size.toString());
    }
  };

  // Optional: Listen for localStorage changes from other tabs
  useEffect(() => {
    const handleStorageChange = (e: StorageEvent) => {
      if (e.key === PAGE_SIZE_STORAGE_KEY && e.newValue) {
        const newSize = parseInt(e.newValue, 10);
        if (!Number.isNaN(newSize) && newSize > 0) {
          setPageSizeState(newSize);
        }
      }
    };

    window.addEventListener('storage', handleStorageChange);
    return () => {
      window.removeEventListener('storage', handleStorageChange);
    };
  }, []);

  const contextValue: UserPreferencesContextType = useMemo(
    () => ({
      pageSize,
      setPageSize,
    }),
    [pageSize]
  );

  return (
    <UserPreferencesContext.Provider value={contextValue}>
      {children}
    </UserPreferencesContext.Provider>
  );
};

export const useUserPreferences = () => {
  const context = useContext(UserPreferencesContext);
  if (context === undefined) {
    throw new Error(
      'useUserPreferences must be used within a UserPreferencesProvider'
    );
  }
  return context;
};
