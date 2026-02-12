import React from "react";
import { BrowserRouter } from "react-router-dom";
import { AuthProvider } from "../../features/auth/providers/AuthProvider";

export function AppProviders({ children }) {
  return (
    <BrowserRouter>
      <AuthProvider>{children}</AuthProvider>
    </BrowserRouter>
  );
}
