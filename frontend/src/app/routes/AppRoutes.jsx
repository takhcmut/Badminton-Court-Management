import { Navigate, Route, Routes } from "react-router-dom";
import {OwnerListPage} from "../../features/court/pages/OwnerListPage";
import {CourtListPage} from "../../features/court/pages/CourtListPage";
import CourtAddPage from "../../features/court/pages/CourtAddPage";
import CourtEditPage from "../../features/court/pages/CourtEditPage";
import CourtPricingPage from "../../features/court/pages/CourtPricingPage";
import { CourtDetailPage } from "../../features/court/pages/CourtDetailPage";
export function AppRoutes() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/courts" replace />} />

      {/* Guest */}
      <Route path="/courts" element={<CourtListPage />} />
      <Route path="/courts/:courtId" element={<CourtDetailPage />} />
      
      {/* Owner */}
      <Route path="/owner/courts" element={<OwnerListPage />} />
      
      {/* Upsert pages */}
      <Route path="/owner/courts/new" element={<CourtAddPage />} />
      <Route path="/owner/courts/:courtId/edit" element={<CourtEditPage />} />
      <Route path="/courts/:courtId/pricing" element={<CourtPricingPage />} />

      <Route path="*" element={<Navigate to="/courts" replace />} />
    </Routes>
  );
}
