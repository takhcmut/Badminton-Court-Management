import React from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import { OwnerListPage } from "../../features/court/pages/OwnerListPage";
import { CourtListPage } from "../../features/court/pages/CourtListPage";

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/courts" replace />} />

      {/* Guest */}
      <Route path="/courts" element={<CourtListPage />} />

      {/* Owner */}
      <Route path="/owner/courts" element={<OwnerListPage />} />

      <Route path="*" element={<Navigate to="/courts" replace />} />
    </Routes>
  );
}
