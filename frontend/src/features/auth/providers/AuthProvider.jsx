import React, { createContext, useMemo, useState } from "react";

export const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user] = useState(null);

  const value = useMemo(
    () => ({
      user,
      login: async () => {},
      logout: async () => {},
    }),
    [user]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
