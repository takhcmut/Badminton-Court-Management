import { useSyncExternalStore } from "react";
import { subscribeAuth, getAuthSnapshot } from "../../features/auth/utils/authStorage";

export function useAuthSession() {
  return useSyncExternalStore(
    subscribeAuth,
    getAuthSnapshot,
    getAuthSnapshot
  );
}