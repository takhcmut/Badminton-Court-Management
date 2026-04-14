import { clearAuthSession, getAccessToken } from "../../features/auth/utils/authStorage";

export function attachInterceptors(http) {
  http.interceptors.request.use(
    (config) => {
      const token = getAccessToken();

      if (token) {
        config.headers = config.headers || {};
        config.headers.Authorization = `Bearer ${token}`;
      }

      return config;
    },
    (error) => Promise.reject(error)
  );

  http.interceptors.response.use(
    (response) => response,
    (error) => {
      const status = error?.response?.status;

      if (status === 401) {
        clearAuthSession();

        const currentPath = window.location.pathname;
        const isAuthPage =
          currentPath === "/login" || currentPath === "/register";

        if (!isAuthPage) {
          window.location.replace("/login");
        }
      }

      return Promise.reject(error);
    }
  );
}
