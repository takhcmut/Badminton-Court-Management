import { Navigate, Route, Routes } from "react-router-dom";
import { OwnerListPage } from "../../features/court/pages/OwnerListPage";
import { CourtListPage } from "../../features/court/pages/CourtListPage";
import CourtAddPage from "../../features/court/pages/CourtAddPage";
import CourtEditPage from "../../features/court/pages/CourtEditPage";
import CourtPricingPage from "../../features/court/pages/CourtPricingPage";
import { CourtDetailPage } from "../../features/court/pages/CourtDetailPage";
import { ScheduleOverviewPage } from "../../features/court/pages/ScheduleOverviewPage";
import { OwnerBookingsPage } from "../../features/court/pages/OwnerBookingsPage";
import { LoginPage } from "../../features/auth/pages/LoginPage";
import { RegisterPage } from "../../features/auth/pages/RegisterPage";
import { getDefaultRouteByRoles } from "../../features/auth/utils/authStorage";
import { useAuthSession } from "../../shared/hooks/useAuthSession";
import { RoleRoute } from "./RoleRoute";
import { StaffCourtBookingsPage } from "../../features/staff/pages/StaffCourtBookingsPage";
import { ForgotPasswordPage } from "../../features/auth/pages/AuthPage";
import BookingConfirmationPage from "../../features/booking/pages/BookingConfirmationPage";
import BookingConfirmedPage from "../../features/booking/pages/BookingConfirmedPage";
import MyBookingsPage from "../../features/booking/pages/MyBookingsPage";
import SessionDetailsPage from "../../features/booking/pages/SessionDetailPage";
import FindPlayersPage from "../../features/booking/pages/FindPlayersPage";
import { VnpayReturnPage } from "../../features/payment/pages/VnpayReturnPage";
import { ExploreClubsPage } from "../../features/club/pages/ExploreClubsPage";
import { ClubDetailPage } from "../../features/club/pages/ClubDetailPage";
import ClubAddPage from "../../features/club/pages/ClubAddPage";
import ClubEditPage from "../../features/club/pages/ClubEditPage";
import { MyClubsPage } from "../../features/club/pages/MyClubsPage";
import { ClubManagementPage } from "../../features/club/pages/ClubManagementPage";
import { ClubSettingsPage } from "../../features/club/pages/ClubSettingsPage";
import { ReportCourtIssuePage } from "../../features/maintenance/pages/ReportCourtIssuePage";
import { CourtIssueReportSuccessPage } from "../../features/maintenance/pages/CourtIssueReportSuccessPage";
import { OwnerCourtIssueReportsPage } from "../../features/maintenance/pages/OwnerCourtIssueReportsPage";
import { ProfilePage } from "../../features/profile/pages/ProfilePage";
import { DashboardPage } from "../../features/dashboard/pages/DashboardPage";
import { EventsListPage } from "../../features/event/pages/EventsListPage";
import { EventDetailPage } from "../../features/event/pages/EventDetailPage";
import { EventFormPage } from "../../features/event/pages/EventFormPage";
import { EventParticipantsPage } from "../../features/event/pages/EventParticipantsPage";

export function AppRoutes() {
  const { loggedIn, roles } = useAuthSession();

  const homePath = loggedIn ? getDefaultRouteByRoles(roles) : "/login";

  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />

      <Route
        path="/dashboard"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <DashboardPage />
          </RoleRoute>
        }
      />

      <Route path="/courts" element={<CourtListPage roles={roles} />} />
      <Route path="/courts/:courtId" element={<CourtDetailPage />} />

      <Route
        path="/owner/courts"
        element={
          <RoleRoute allow={["ADMIN"]}>
            <OwnerListPage />
          </RoleRoute>
        }
      />

      <Route
        path="/owner/courts/schedule"
        element={
          <RoleRoute allow={["ADMIN"]}>
            <ScheduleOverviewPage />
          </RoleRoute>
        }
      />

      <Route
        path="/owner/courts/:courtId/bookings"
        element={
          <RoleRoute allow={["ADMIN"]}>
            <OwnerBookingsPage />
          </RoleRoute>
        }
      />

      <Route
        path="/owner/courts/new"
        element={
          <RoleRoute allow={["ADMIN"]}>
            <CourtAddPage />
          </RoleRoute>
        }
      />

      <Route
        path="/owner/courts/:courtId/edit"
        element={
          <RoleRoute allow={["ADMIN"]}>
            <CourtEditPage />
          </RoleRoute>
        }
      />

      <Route
        path="/owner/courts/:courtId/pricing"
        element={
          <RoleRoute allow={["ADMIN"]}>
            <CourtPricingPage />
          </RoleRoute>
        }
      />

      <Route
        path="/staff/today-bookings"
        element={
          <RoleRoute allow={["STAFF", "ADMIN"]}>
            <StaffCourtBookingsPage />
          </RoleRoute>
        }
      />

      <Route path="/confirm-booking" element={<BookingConfirmationPage />} />
      <Route path="/booking-confirmed" element={<BookingConfirmedPage />} />
      <Route
        path="/my-bookings"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <MyBookingsPage />
          </RoleRoute>
        }
      />
      <Route path="/find-players" element={<FindPlayersPage />} />
      <Route
        path="/events"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <EventsListPage />
          </RoleRoute>
        }
      />
      <Route
        path="/events/create"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "CLUB_LEADER"]}>
            <EventFormPage mode="create" />
          </RoleRoute>
        }
      />
      <Route
        path="/events/:id"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <EventDetailPage />
          </RoleRoute>
        }
      />
      <Route
        path="/events/:id/edit"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "CLUB_LEADER", "CLUB_MEMBER", "GUEST_PLAYER"]}>
            <EventFormPage mode="edit" />
          </RoleRoute>
        }
      />
      <Route
        path="/events/:id/participants"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "CLUB_LEADER", "CLUB_MEMBER", "GUEST_PLAYER"]}>
            <EventParticipantsPage />
          </RoleRoute>
        }
      />
      <Route
        path="/profile"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <ProfilePage />
          </RoleRoute>
        }
      />
      <Route path="/booking-session/:bookingItemId" element={<SessionDetailsPage />} />
      <Route path="/clubs" element={<ExploreClubsPage />} />
      <Route path="/clubs/:clubId" element={<ClubDetailPage />} />
      <Route
        path="/my-clubs"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <MyClubsPage />
          </RoleRoute>
        }
      />
      <Route
        path="/clubs/new"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <ClubAddPage />
          </RoleRoute>
        }
      />
      <Route
        path="/clubs/:clubId/edit"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <ClubEditPage />
          </RoleRoute>
        }
      />
      <Route
        path="/clubs/:clubId/manage"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <ClubManagementPage />
          </RoleRoute>
        }
      />
      <Route
        path="/clubs/:clubId/settings"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <ClubSettingsPage />
          </RoleRoute>
        }
      />
      <Route
        path="/report-court-issue"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <ReportCourtIssuePage />
          </RoleRoute>
        }
      />
      <Route
        path="/report-court-issue/success"
        element={
          <RoleRoute allow={["ADMIN", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <CourtIssueReportSuccessPage />
          </RoleRoute>
        }
      />
      <Route
        path="/owner/reports"
        element={
          <RoleRoute allow={["ADMIN"]}>
            <OwnerCourtIssueReportsPage />
          </RoleRoute>
        }
      />
      <Route path="/payment/vnpay/return" element={<VnpayReturnPage />} />
      <Route path="/forgot-password" element={<ForgotPasswordPage />} />
      <Route path="*" element={<Navigate to={homePath} replace />} />
    </Routes>
  );
}
