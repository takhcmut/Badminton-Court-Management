import { useEffect, useRef, useState } from "react";
import { Html5Qrcode } from "html5-qrcode";
import styles from "../pages/StaffCourtBookingsPage.module.css";

function formatTimeRange(startTime, endTime) {
  if (!startTime || !endTime) return "-";

  const start = new Date(startTime);
  const end = new Date(endTime);

  if (Number.isNaN(start.getTime()) || Number.isNaN(end.getTime())) return "-";

  const startText = start.toLocaleTimeString("en-US", {
    hour: "2-digit",
    minute: "2-digit",
  });

  const endText = end.toLocaleTimeString("en-US", {
    hour: "2-digit",
    minute: "2-digit",
  });

  return `${startText} - ${endText}`;
}

function resolveCustomerName(booking) {
  if (booking?.isGuest) return booking?.guestName || "Guest";
  return booking?.customerName || "-";
}

export function CheckinQrScannerModal({
  open,
  booking,
  onClose,
  onScanned,
  submitting = false,
}) {
  const scannerRef = useRef(null);
  const handledRef = useRef(false);
  const regionId = "staff-checkin-qr-reader";

  const [starting, setStarting] = useState(false);
  const [scanError, setScanError] = useState("");

  useEffect(() => {
    if (!open) {
      handledRef.current = false;
      return;
    }

    let isMounted = true;
    handledRef.current = false;

    // Ensure the DOM region is clean before attaching a new scanner instance
    const regionEl = document.getElementById(regionId);
    if (regionEl) regionEl.innerHTML = "";

    const scanner = new Html5Qrcode(regionId);
    scannerRef.current = scanner;

    async function stopScannerInstance(instance) {
      try {
        if (instance?.isScanning) {
          await instance.stop();
        }
      } catch {
        // ignore
      }

      try {
        await instance?.clear?.();
      } catch {
        // ignore
      }
    }

    async function startScanner() {
      try {
        setStarting(true);
        setScanError("");

        await scanner.start(
          { facingMode: "environment" },
          {
            fps: 10,
            qrbox: { width: 220, height: 220 },
            aspectRatio: 1.333334,
          },
          async (decodedText) => {
            if (handledRef.current) return;

            const token = String(decodedText || "").trim();
            if (!token) return;

            handledRef.current = true;

            try {
              await stopScannerInstance(scanner);
            } catch {
              // ignore
            }

            if (!isMounted) return;
            onScanned(token);
          },
          () => {
            // ignore scan frame errors
          }
        );
      } catch (err) {
        if (!isMounted) return;
        setScanError(
          err?.message || "Unable to access camera. Please check permissions."
        );
      } finally {
        if (isMounted) {
          setStarting(false);
        }
      }
    }

    startScanner();

    return () => {
      isMounted = false;
      stopScannerInstance(scanner);
    };
  }, [open, onScanned]);

  if (!open) return null;

  return (
    <div className={styles.qrOverlay} onClick={!submitting ? onClose : undefined}>
      <div className={styles.qrModalLarge} onClick={(e) => e.stopPropagation()}>
        <div className={styles.qrModalHeader}>
          <h3 className={styles.modalTitle}>Check-in in progress</h3>
          <button
            type="button"
            className={styles.closeButton}
            onClick={onClose}
            disabled={submitting}
          >
            ×
          </button>
        </div>

        <div className={styles.settlementBox}>
          <div className={styles.settlementRow}>
            <span>Booking ID</span>
            <strong>
              {booking?.bookingOrderId ||
                booking?.bookingItemId ||
                booking?.id ||
                "-"}
            </strong>
          </div>
          <div className={styles.settlementRow}>
            <span>Customer</span>
            <strong>{resolveCustomerName(booking)}</strong>
          </div>
          <div className={styles.settlementRow}>
            <span>Time slot</span>
            <strong>
              {formatTimeRange(booking?.startTime, booking?.endTime)}
            </strong>
          </div>
        </div>

        <p className={styles.qrHintText}>
          Place the correct booking QR code inside the frame for automatic check-in.
        </p>

        <div className={styles.qrScannerRegion}>
          <div id={regionId} />
        </div>

        {starting ? (
          <div className={styles.stateBox}>Starting camera...</div>
        ) : null}

        {submitting ? (
          <div className={styles.stateBox}>
            Verifying QR code and processing check-in...
          </div>
        ) : null}

        {scanError ? (
          <div className={styles.errorBox}>{scanError}</div>
        ) : null}

        <div className={styles.qrActionsRow}>
          <button
            type="button"
            className={`${styles.secondaryButton} ${styles.fullWidthButton}`}
            onClick={onClose}
            disabled={submitting}
          >
            Close
          </button>
        </div>
      </div>
    </div>
  );
}