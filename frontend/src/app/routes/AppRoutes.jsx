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
import { canAccessClubWorkspace, normalizeRoles } from "../../features/auth/utils/rolePermissions";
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
import { MembershipPackagesPage } from "../../features/membership/pages/MembershipPackagesPage";
import { OwnerMembershipPackagesPage } from "../../features/membership/pages/OwnerMembershipPackagesPage";

function StaffBlockedRoute({ children, requireLogin = false }) {
  const { loggedIn, roles } = useAuthSession();
  const normalizedRoles = normalizeRoles(roles);

  if (requireLogin && !loggedIn) {
    return <Navigate to="/login" replace />;
  }

  if (normalizedRoles.includes("STAFF") && !normalizedRoles.includes("ADMIN")) {
    return <Navigate to={getDefaultRouteByRoles(normalizedRoles)} replace />;
  }

  return children;
}

function ClubRoleRoute({ children }) {
  const { loggedIn, roles } = useAuthSession();
  const normalizedRoles = normalizeRoles(roles);

  if (!loggedIn) {
    return <Navigate to="/login" replace />;
  }

  if (normalizedRoles.includes("STAFF") && !normalizedRoles.includes("ADMIN")) {
    return <Navigate to={getDefaultRouteByRoles(normalizedRoles)} replace />;
  }

  if (!canAccessClubWorkspace(normalizedRoles)) {
    return <Navigate to={getDefaultRouteByRoles(normalizedRoles)} replace />;
  }

  return children;
}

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
          <RoleRoute allow={["ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <DashboardPage />
          </RoleRoute>
        }
      />

      <Route path="/courts" element={<CourtListPage roles={roles} />} />
      <Route path="/courts/:courtId" element={<CourtDetailPage />} />

      <Route
        path="/owner/courts"
        element={
          <RoleRoute allow={["ADMIN", "OWNER"]}>
            <OwnerListPage />
          </RoleRoute>
        }
      />

      <Route
        path="/owner/courts/schedule"
        element={
          <RoleRoute allow={["ADMIN", "OWNER"]}>
            <ScheduleOverviewPage />
          </RoleRoute>
        }
      />

      <Route
        path="/owner/courts/:courtId/bookings"
        element={
          <RoleRoute allow={["ADMIN", "OWNER"]}>
            <OwnerBookingsPage />
          </RoleRoute>
        }
      />

      <Route
        path="/owner/courts/new"
        element={
          <RoleRoute allow={["ADMIN", "OWNER"]}>
            <CourtAddPage />
          </RoleRoute>
        }
      />

      <Route
        path="/owner/courts/:courtId/edit"
        element={
          <RoleRoute allow={["ADMIN", "OWNER"]}>
            <CourtEditPage />
          </RoleRoute>
        }
      />

      <Route
        path="/owner/courts/:courtId/pricing"
        element={
          <RoleRoute allow={["ADMIN", "OWNER"]}>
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
          <RoleRoute allow={["ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <MyBookingsPage />
          </RoleRoute>
        }
      />
      <Route path="/find-players" element={<FindPlayersPage />} />
      <Route
        path="/events"
        element={
          <RoleRoute allow={["ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <EventsListPage />
          </RoleRoute>
        }
      />
      <Route
        path="/events/create"
        element={
          <StaffBlockedRoute requireLogin>
            <EventFormPage mode="create" />
          </StaffBlockedRoute>
        }
      />
      <Route
        path="/events/:id"
        element={
          <RoleRoute allow={["ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <EventDetailPage />
          </RoleRoute>
        }
      />
      <Route
        path="/events/:id/edit"
        element={
          <RoleRoute allow={["ADMIN", "OWNER", "STAFF", "CLUB_LEADER", "CLUB_MEMBER", "GUEST_PLAYER"]}>
            <EventFormPage mode="edit" />
          </RoleRoute>
        }
      />
      <Route
        path="/events/:id/participants"
        element={
          <RoleRoute allow={["ADMIN", "OWNER", "STAFF", "CLUB_LEADER", "CLUB_MEMBER", "GUEST_PLAYER"]}>
            <EventParticipantsPage />
          </RoleRoute>
        }
      />
      <Route
        path="/membership-packages"
        element={
          <RoleRoute allow={["ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <MembershipPackagesPage />
          </RoleRoute>
        }
      />
      <Route
        path="/owner/membership-packages"
        element={
          <RoleRoute allow={["ADMIN", "OWNER"]}>
            <OwnerMembershipPackagesPage />
          </RoleRoute>
        }
      />
      <Route
        path="/profile"
        element={
          <RoleRoute allow={["ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <ProfilePage />
          </RoleRoute>
        }
      />
      <Route path="/booking-session/:bookingItemId" element={<SessionDetailsPage />} />
      <Route
        path="/clubs"
        element={
          <StaffBlockedRoute>
            <ExploreClubsPage />
          </StaffBlockedRoute>
        }
      />
      <Route
        path="/clubs/:clubId"
        element={
          <StaffBlockedRoute>
            <ClubDetailPage />
          </StaffBlockedRoute>
        }
      />
      <Route
        path="/my-clubs"
        element={
          <ClubRoleRoute>
            <MyClubsPage />
          </ClubRoleRoute>
        }
      />
      <Route
        path="/clubs/new"
        element={
          <ClubRoleRoute>
            <ClubAddPage />
          </ClubRoleRoute>
        }
      />
      <Route
        path="/clubs/:clubId/edit"
        element={
          <ClubRoleRoute>
            <ClubEditPage />
          </ClubRoleRoute>
        }
      />
      <Route
        path="/clubs/:clubId/manage"
        element={
          <ClubRoleRoute>
            <ClubManagementPage />
          </ClubRoleRoute>
        }
      />
      <Route
        path="/clubs/:clubId/settings"
        element={
          <ClubRoleRoute>
            <ClubSettingsPage />
          </ClubRoleRoute>
        }
      />
      <Route
        path="/report-court-issue"
        element={
          <RoleRoute allow={["ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <ReportCourtIssuePage />
          </RoleRoute>
        }
      />
      <Route
        path="/report-court-issue/success"
        element={
          <RoleRoute allow={["ADMIN", "OWNER", "STAFF", "GUEST_PLAYER", "CLUB_LEADER", "CLUB_MEMBER"]}>
            <CourtIssueReportSuccessPage />
          </RoleRoute>
        }
      />
      <Route
        path="/owner/reports"
        element={
          <RoleRoute allow={["ADMIN", "OWNER"]}>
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
