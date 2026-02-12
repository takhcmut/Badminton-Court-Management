export function attachInterceptors(http) {
  http.interceptors.request.use(
    (config) => {
      const token = localStorage.getItem("access_token");
      if (token) config.headers.Authorization = `Bearer ${token}`;
      return config;
    },
    (error) => Promise.reject(error)
  );

  http.interceptors.response.use(
    (res) => res,
    (error) => {
      // Chuẩn hoá lỗi chung
      const message =
        error?.response?.data?.message ||
        error?.message ||
        "Có lỗi xảy ra. Vui lòng thử lại.";
      return Promise.reject(new Error(message));
    }
  );
}
