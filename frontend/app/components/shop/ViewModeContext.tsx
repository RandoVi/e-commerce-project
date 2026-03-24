import { createContext, useContext, useState, useEffect, ReactNode } from "react";

// Context type
type ViewMode = 'grid' | 'list';
interface ViewModeContextType {
  viewMode: ViewMode;
  setViewMode: (mode: ViewMode) => void;
}

const ViewModeContext = createContext<ViewModeContextType | undefined>(undefined);

export function ViewModeProvider({ children }: { children: ReactNode }) {
  const [viewMode, setViewModeState] = useState<ViewMode>('grid');

  // Persist in-memory and to localStorage
  useEffect(() => {
    const stored = typeof window !== 'undefined' ? localStorage.getItem('shopViewMode') : null;
    if (stored === 'grid' || stored === 'list') setViewModeState(stored);
  }, []);

  const setViewMode = (mode: ViewMode) => {
    setViewModeState(mode);
    if (typeof window !== 'undefined') localStorage.setItem('shopViewMode', mode);
  };

  return (
    <ViewModeContext.Provider value={{ viewMode, setViewMode }}>
      {children}
    </ViewModeContext.Provider>
  );
}

export function useViewMode() {
  const ctx = useContext(ViewModeContext);
  if (!ctx) throw new Error('useViewMode must be used within a ViewModeProvider');
  return ctx;
}
