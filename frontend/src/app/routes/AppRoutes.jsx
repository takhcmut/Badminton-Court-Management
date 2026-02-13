import { Navigate, Route, Routes } from "react-router-dom";
import {OwnerListPage} from "../../features/court/pages/OwnerListPage";
import {CourtListPage} from "../../features/court/pages/CourtListPage";
import CourtAddPage from "../../features/court/pages/CourtAddPage";
import CourtEditPage from "../../features/court/pages/CourtEditPage";

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/courts" replace />} />

      {/* Guest */}
      <Route path="/courts" element={<CourtListPage />} />

      {/* Owner */}
      <Route path="/owner/courts" element={<OwnerListPage />} />

      {/* Upsert pages */}
      <Route path="/owner/courts/new" element={<CourtAddPage />} />
      <Route path="/owner/courts/:courtId/edit" element={<CourtEditPage />} />

      <Route path="*" element={<Navigate to="/courts" replace />} />
    </Routes>
  );
}
