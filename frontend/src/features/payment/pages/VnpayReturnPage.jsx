import { useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { Container } from "../../../shared/components/Container";
import { CourtHeader } from "../../court/components/CourtHeader";
import { CourtFooter } from "../../court/components/CourtFooter";
import { handleVnpayReturn } from "../../booking/api/bookingApi";
import styles from "./VnpayReturnPage.module.css";

export function VnpayReturnPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const [state, setState] = useState({
    loading: true,
    success: false,
    message: "",
    txnRef: "",
    responseCode: "",
    transactionStatus: "",
  });

  useEffect(() => {
    async function run() {
      const params = Object.fromEntries(searchParams.entries());

      if (!params?.vnp_TxnRef) {
        setState({
          loading: false,
          success: false,
          message: "Thiếu dữ liệu trả về từ VNPAY",
          txnRef: "",
          responseCode: "",
          transactionStatus: "",
        });
        return;
      }

      const res = await handleVnpayReturn(params);

      setState({
        loading: false,
        success: !!res?.success && res?.message === "Thanh toán thành công",
        message: res?.message || "Không xử lý được kết quả thanh toán",
        txnRef: res?.data?.txnRef || params?.vnp_TxnRef || "",
        responseCode: res?.data?.responseCode || params?.vnp_ResponseCode || "",
        transactionStatus:
          res?.data?.transactionStatus || params?.vnp_TransactionStatus || "",
      });
    }

    run();
  }, [searchParams]);

  return (
    <div className={styles.page}>
      <CourtHeader />

      <Container className={styles.container}>
        <div className={styles.card}>
          {state.loading ? (
            <>
              <h1 className={styles.title}>Đang xử lý thanh toán...</h1>
              <p className={styles.message}>
                Hệ thống đang xác thực kết quả từ VNPAY.
              </p>
            </>
          ) : (
            <>
              <h1 className={styles.title}>
                {state.success ? "Thanh toán thành công" : "Thanh toán thất bại"}
              </h1>

              <p className={styles.message}>{state.message}</p>

              <div className={styles.metaList}>
                <div><strong>Mã giao dịch:</strong> {state.txnRef || "-"}</div>
                <div><strong>Response code:</strong> {state.responseCode || "-"}</div>
                <div><strong>Transaction status:</strong> {state.transactionStatus || "-"}</div>
              </div>

              <div className={styles.actions}>
                <button
                  className={styles.primaryButton}
                  onClick={() => navigate("/staff/today-bookings")}
                >
                  Quay về trang bookings
                </button>
              </div>
            </>
          )}
        </div>
      </Container>

      <CourtFooter />
    </div>
  );
}
