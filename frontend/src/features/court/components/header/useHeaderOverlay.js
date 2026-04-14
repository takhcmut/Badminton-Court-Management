import { useEffect, useRef } from "react";

export function useHeaderOverlay(key, activeKey, setActiveKey, options = {}) {
  const { closeDelay = 140 } = options;

  const containerRef = useRef(null);
  const closeTimerRef = useRef(null);
  const pinnedRef = useRef(false);
  const isOpen = activeKey === key;

  const clearCloseTimer = () => {
    if (closeTimerRef.current) {
      window.clearTimeout(closeTimerRef.current);
      closeTimerRef.current = null;
    }
  };

  const open = () => {
    clearCloseTimer();
    setActiveKey(key);
  };

  const close = () => {
    clearCloseTimer();
    pinnedRef.current = false;
    setActiveKey((current) => (current === key ? null : current));
  };

  const scheduleClose = () => {
    if (pinnedRef.current) {
      return;
    }

    clearCloseTimer();
    closeTimerRef.current = window.setTimeout(() => {
      if (pinnedRef.current) {
        return;
      }
      setActiveKey((current) => (current === key ? null : current));
    }, closeDelay);
  };

  const toggle = () => {
    clearCloseTimer();

    if (isOpen && pinnedRef.current) {
      pinnedRef.current = false;
      setActiveKey((current) => (current === key ? null : current));
      return;
    }

    pinnedRef.current = true;
    setActiveKey(key);
  };

  useEffect(() => {
    if (!isOpen) return undefined;

    const handlePointerDown = (event) => {
      if (containerRef.current?.contains(event.target)) {
        return;
      }

      pinnedRef.current = false;
      setActiveKey((current) => (current === key ? null : current));
    };

    const handleEscape = (event) => {
      if (event.key === "Escape") {
        pinnedRef.current = false;
        setActiveKey((current) => (current === key ? null : current));
      }
    };

    document.addEventListener("mousedown", handlePointerDown);
    document.addEventListener("keydown", handleEscape);

    return () => {
      document.removeEventListener("mousedown", handlePointerDown);
      document.removeEventListener("keydown", handleEscape);
    };
  }, [isOpen, key, setActiveKey]);

  useEffect(() => {
    if (!isOpen) {
      pinnedRef.current = false;
    }
  }, [isOpen]);

  useEffect(() => {
    return () => {
      clearCloseTimer();
    };
  }, []);

  return {
    isOpen,
    containerRef,
    open,
    close,
    toggle,
    wrapperProps: {
      onMouseEnter: open,
      onMouseLeave: scheduleClose,
    },
  };
}
