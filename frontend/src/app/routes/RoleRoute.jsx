import { Navigate, useLocation } from "react-router-dom";
import { useAuthSession } from "../../shared/hooks/useAuthSession";
import { getDefaultRouteByRoles } from "../../features/auth/utils/authStorage";

export function RoleRoute({ allow = [], children }) {
  const location = useLocation();
  const { loggedIn, roles } = useAuthSession();

  const normalizedRoles = Array.isArray(roles)
    ? roles.map((r) => String(r).toUpperCase())
    : [];

  const normalizedAllow = Array.isArray(allow)
    ? allow.map((r) => String(r).toUpperCase())
    : [];

  if (!loggedIn) {
    return <Navigate to="/login" replace state={{ from: location }} />;
  }

  const allowed = normalizedAllow.some((role) =>
    normalizedRoles.includes(role)
  );

  if (!allowed) {
    return (
      <Navigate
        to={getDefaultRouteByRoles(normalizedRoles)}
        replace
      />
    );
  }

  return children;
}