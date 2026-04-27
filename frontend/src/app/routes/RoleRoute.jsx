import { Navigate, useLocation } from "react-router-dom";
import { useAuthSession } from "../../shared/hooks/useAuthSession";
import { getDefaultRouteByRoles } from "../../features/auth/utils/authStorage";
import { normalizeRoles } from "../../features/auth/utils/rolePermissions";

export function RoleRoute({ allow = [], children }) {
  const location = useLocation();
  const { loggedIn, roles } = useAuthSession();

  const normalizedRoles = normalizeRoles(roles);
  const normalizedAllow = normalizeRoles(allow);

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
