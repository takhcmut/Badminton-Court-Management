import { Navigate } from "react-router-dom";
import {
  getCurrentUser,
  getDefaultRouteByRoles,
  isAuthenticated,
} from "../../features/auth/utils/authStorage";

export function RoleRoute({ allow = [], children }) {
  const loggedIn = isAuthenticated();
  const user = getCurrentUser();
  const roles = user?.roles || [];

  if (!loggedIn) {
    return <Navigate to="/login" replace />;
  }

  const allowed = allow.some((role) => roles.includes(role));

  if (!allowed) {
    return <Navigate to={getDefaultRouteByRoles(roles)} replace />;
  }

  return children;
}