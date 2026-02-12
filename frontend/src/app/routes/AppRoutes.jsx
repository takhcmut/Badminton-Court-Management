import React from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import { CourtListPage } from "../../features/court/pages/CourtListPage";

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/courts" replace />} />
      <Route path="/courts" element={<CourtListPage />} />
      <Route path="*" element={<Navigate to="/courts" replace />} />
    </Routes>
  );
}
