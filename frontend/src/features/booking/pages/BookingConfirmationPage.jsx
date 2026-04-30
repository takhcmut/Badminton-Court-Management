import { useEffect, useMemo, useState } from "react";
import {
  ArrowLeft,
  CalendarDays,
  CreditCard,
  MapPin,
  Clock3,
} from "lucide-react";
import { useLocation, useNavigate } from "react-router-dom";
import { Container } from "../../../shared/components/Container";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import { getCurrentUser } from "../../auth/utils/authStorage";
import {
  createCourtBooking,
  createDepositPayment,
  createParticipationSharePaymentUrl,
  quoteCourtBooking,
} from "../api/bookingApi";
import styles from "./BookingConfirmationPage.module.css";

const BOOKING_CONFIRMATION_STORAGE_KEY = "latest-booking-confirmation";

const PAYMENT_METHODS = [
  {
    value: "ONLINE_PAYMENT",
    label: "VNPay",
    description: "Pay online via VNPay",
    icon: CreditCard,
  },
];

function formatPrice(value) {
  return `${Number(value || 0).toLocaleString("vi-VN")} VND`;
}

function formatDate(value) {
  if (!value) return "-";

  return new Date(value).toLocaleDateString("en-GB", {
    weekday: "short",
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
}

function formatTime(value) {
  if (!value) return "-";

  return new Date(value).toLocaleTimeString("en-GB", {
    hour: "2-digit",
    minute: "2-digit",
  });
}

function formatTimeRange(start, end) {
  if (!start || !end) return "-";
  return `${formatTime(start)} - ${formatTime(end)}`;
}

function serializeConfirmation(payload) {
  return JSON.stringify(payload);
}

function resolveBookingItemId(order) {
  return (
    order?.bookingItemId ||
    order?.bookingItems?.[0]?.id ||
    order?.items?.[0]?.id ||
    null
  );
}

function normalizePaymentSource(bookingDraft, paymentIntent) {
  if (paymentIntent) {
    return {
      type: paymentIntent.type || "BOOKING_ITEM_PAYMENT",
      bookingItemId: paymentIntent.bookingItemId || null,
      participationId: paymentIntent.participationId || null,
      court: paymentIntent.court || null,
      items: Array.isArray(paymentIntent.items) ? paymentIntent.items : [],
      totalPrice: Number(paymentIntent.totalPrice || 0),
      totalSelectedCount: Number(paymentIntent.totalSelectedCount || 0),
      bookingForm: paymentIntent.bookingForm || {},
      returnTo: paymentIntent.returnTo || null,
      customer: paymentIntent.customer || null,
    };
  }

  if (bookingDraft) {
    return {
      type: "COURT_BOOKING",
      bookingItemId: null,
      participationId: null,
      court: bookingDraft.court || null,
      items: Array.isArray(bookingDraft.items) ? bookingDraft.items : [],
      totalPrice: Number(bookingDraft.totalPrice || 0),
      totalSelectedCount: Number(bookingDraft.totalSelectedCount || 0),
      bookingForm: bookingDraft.bookingForm || {},
      returnTo: null,
      customer: null,
    };
  }

  return null;
}

function buildInitialForm(source, user) {
  const bookingForm = source?.bookingForm || {};
  const prefetchedCustomer = source?.customer || {};
  const isGuest = Boolean(bookingForm.isGuest);

  return {
    fullName: prefetchedCustomer.fullName
      ? prefetchedCustomer.fullName
      : isGuest
      ? bookingForm.guestName || ""
      : user?.fullName || user?.name || "",
    phone: prefetchedCustomer.phone
      ? prefetchedCustomer.phone
      : isGuest
      ? bookingForm.guestPhone || ""
      : user?.phoneNumber || "",
    email: prefetchedCustomer.email || user?.email || "",
    paymentMethod: "ONLINE_PAYMENT",
    notes: bookingForm.note || "",
  };
}

function buildCustomerPayload(form, source) {
  return {
    fullName: form.fullName.trim(),
    phone: form.phone.trim(),
    email: form.email.trim(),
    paymentMethod: "ONLINE_PAYMENT",
    notes: form.notes.trim(),
    isGuest: Boolean(source?.bookingForm?.isGuest),
  };
}

function buildCourtBookingPayload(paymentSource, customer, currentUser) {
  return {
    courtId: paymentSource.court?.id,
    bookedByUserId: paymentSource.bookingForm?.bookedByUserId || currentUser?.id || null,
    isGuest: Boolean(paymentSource.bookingForm?.isGuest),
    guestName: paymentSource.bookingForm?.isGuest ? customer.fullName : null,
    guestPhone: paymentSource.bookingForm?.isGuest ? customer.phone : null,
    note: customer.notes || null,
    items: (paymentSource.items || []).map((item) => ({
      startTime: item.startTime,
      endTime: item.endTime,
      note: item.note || "",
      price: Number(item.price || 0),
    })),
  };
}

function getSummaryMeta(items = []) {
  if (!items.length) {
    return {
      dateLabel: "-",
      timeLabel: "-",
    };
  }

  const sorted = [...items].sort(
    (a, b) => new Date(a.startTime).getTime() - new Date(b.startTime).getTime()
  );

  const first = sorted[0];
  const last = sorted[sorted.length - 1];

  const sameDay = sorted.every((item) => {
    return (
      new Date(item.startTime).toDateString() ===
      new Date(first.startTime).toDateString()
    );
  });

  return {
    dateLabel: sameDay ? formatDate(first.startTime) : "Multiple dates",
    timeLabel: sameDay
      ? formatTimeRange(first.startTime, last.endTime)
      : `${sorted.length} selected slot groups`,
  };
}

export default function BookingConfirmationPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const currentUser = getCurrentUser();
  const currentUserId = currentUser?.id || null;

  const bookingDraft = location.state?.bookingDraft || null;
  const paymentIntent = location.state?.paymentIntent || null;

  const paymentSource = useMemo(() => {
    return normalizePaymentSource(bookingDraft, paymentIntent);
  }, [bookingDraft, paymentIntent]);

  const [form, setForm] = useState(() =>
    buildInitialForm(paymentSource, currentUser)
  );
  const [bookingQuote, setBookingQuote] = useState(null);
  const [quoteLoading, setQuoteLoading] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");

  const summary = useMemo(() => {
    return getSummaryMeta(paymentSource?.items || []);
  }, [paymentSource]);

  const isCourtBookingFlow = paymentSource?.type === "COURT_BOOKING";
  const priceSummary = useMemo(() => {
    if (isCourtBookingFlow && bookingQuote) {
      return {
        originalTotal: Number(bookingQuote.originalTotal || 0),
        discountPercent: Number(bookingQuote.discountPercent || 0),
        discountAmount: Number(bookingQuote.discountAmount || 0),
        discountedTotal: Number(bookingQuote.discountedTotal || 0),
        depositAmount: Number(bookingQuote.depositAmount || 0),
      };
    }
    const total = Number(paymentSource?.totalPrice || 0);
    return {
      originalTotal: total,
      discountPercent: 0,
      discountAmount: 0,
      discountedTotal: total,
      depositAmount: isCourtBookingFlow ? Math.round(total * 0.5) : 0,
    };
  }, [bookingQuote, isCourtBookingFlow, paymentSource?.totalPrice]);
  const displayedTotal = isCourtBookingFlow
    ? priceSummary.depositAmount
    : Number(paymentSource?.totalPrice || 0);
  const pageTitle = isCourtBookingFlow
    ? "Booking Confirmation"
    : "Payment Confirmation";
  const pageSubtitle = isCourtBookingFlow
    ? "Review your booking details before continuing to VNPay."
    : "Review your payment details before continuing to VNPay.";

  const handleFieldChange = (field, value) => {
    setForm((prev) => ({
      ...prev,
      [field]: value,
    }));
  };

  useEffect(() => {
    let cancelled = false;

    async function loadQuote() {
      if (!isCourtBookingFlow || !paymentSource) {
        setBookingQuote(null);
        return;
      }

      setQuoteLoading(true);
      const quoteCustomer = {
        fullName: form.fullName.trim(),
        phone: form.phone.trim(),
        email: form.email.trim(),
        paymentMethod: "ONLINE_PAYMENT",
        notes: form.notes.trim(),
        isGuest: Boolean(paymentSource?.bookingForm?.isGuest),
      };
      const payload = buildCourtBookingPayload(
        paymentSource,
        quoteCustomer,
        { id: currentUserId }
      );
      const result = await quoteCourtBooking(payload);
      if (!cancelled) {
        setBookingQuote(result?.success ? result.data : null);
        setQuoteLoading(false);
      }
    }

    loadQuote();
    return () => {
      cancelled = true;
    };
  }, [currentUserId, form.email, form.fullName, form.notes, form.phone, isCourtBookingFlow, paymentSource]);

  const handleBack = () => {
    if (paymentSource?.returnTo) {
      navigate(paymentSource.returnTo, { replace: true });
      return;
    }

    if (isCourtBookingFlow && paymentSource?.court?.id) {
      navigate(`/courts/${paymentSource.court.id}`, {
        replace: true,
        state: {
          court: paymentSource.court,
          bookingDraft,
        },
      });
      return;
    }

    navigate("/my-bookings", { replace: true });
  };

  const createPendingConfirmation = ({
    source,
    customer,
    order = null,
    bookingItemId = null,
    paymentResult = null,
    paymentStatus = "PENDING",
  }) => {
    return {
      flowType: source?.type || "UNKNOWN",
      order,
      bookingItemId,
      participationId: source?.participationId || null,
      court: source?.court || null,
      items: Array.isArray(order?.items) && order.items.length ? order.items : source?.items || [],
      totalPrice: Number(order?.totalPrice ?? source?.totalPrice ?? 0),
      totalSelectedCount:
        source?.totalSelectedCount || (source?.items || []).length || 0,
      customer,
      paymentStatus,
      paymentMethod: "VNPAY",
      createdAt: new Date().toISOString(),
      paymentTxnRef: paymentResult?.data?.txnRef || null,
      paymentUrl: paymentResult?.data?.paymentUrl || null,
      paymentExpiredAt: paymentResult?.data?.expiredAt || null,
    };
  };

  const handleConfirmAndPay = async () => {
    if (!paymentSource) {
      setError("Payment details are missing. Please start again.");
      return;
    }

    const customer = buildCustomerPayload(form, paymentSource);

    if (!customer.fullName) {
      setError("Please enter your full name.");
      return;
    }

    if (!customer.phone) {
      setError("Please enter your phone number.");
      return;
    }

    setSubmitting(true);
    setError("");

    try {
      if (paymentSource.type === "PARTICIPATION_SHARE") {
        if (!paymentSource.participationId) {
          setError("Participation ID is missing.");
          setSubmitting(false);
          return;
        }

        const paymentResult = await createParticipationSharePaymentUrl(
          paymentSource.participationId
        );

        if (!paymentResult?.success) {
          setError(paymentResult?.message || "Unable to create VNPay payment.");
          setSubmitting(false);
          return;
        }

        if (!paymentResult.data?.paymentUrl) {
          const confirmation = createPendingConfirmation({
            source: paymentSource,
            customer,
            paymentResult,
            paymentStatus: "PAID",
          });

          sessionStorage.setItem(
            BOOKING_CONFIRMATION_STORAGE_KEY,
            serializeConfirmation(confirmation)
          );

          navigate("/booking-confirmed", {
            replace: true,
            state: {
              bookingConfirmed: confirmation,
            },
          });
          return;
        }

        const confirmation = createPendingConfirmation({
          source: paymentSource,
          customer,
          paymentResult,
        });

        sessionStorage.setItem(
          BOOKING_CONFIRMATION_STORAGE_KEY,
          serializeConfirmation(confirmation)
        );

        window.location.replace(paymentResult.data.paymentUrl);
        return;
      }

      if (paymentSource.type === "BOOKING_ITEM_PAYMENT") {
        if (!paymentSource.bookingItemId) {
          setError("Booking item ID is missing.");
          setSubmitting(false);
          return;
        }

        const paymentResult = await createDepositPayment({
          bookingItemId: paymentSource.bookingItemId,
          userId: currentUser?.id || null,
        });

        if (!paymentResult?.success) {
          setError(paymentResult?.message || "Unable to create VNPay payment.");
          setSubmitting(false);
          return;
        }

        if (!paymentResult.data?.paymentUrl) {
          const confirmation = createPendingConfirmation({
            source: paymentSource,
            customer,
            bookingItemId: paymentSource.bookingItemId,
            paymentResult,
            paymentStatus: "PAID",
          });

          sessionStorage.setItem(
            BOOKING_CONFIRMATION_STORAGE_KEY,
            serializeConfirmation(confirmation)
          );

          navigate("/booking-confirmed", {
            replace: true,
            state: {
              bookingConfirmed: confirmation,
            },
          });
          return;
        }

        const confirmation = createPendingConfirmation({
          source: paymentSource,
          customer,
          bookingItemId: paymentSource.bookingItemId,
          paymentResult,
        });

        sessionStorage.setItem(
          BOOKING_CONFIRMATION_STORAGE_KEY,
          serializeConfirmation(confirmation)
        );

        window.location.replace(paymentResult.data.paymentUrl);
        return;
      }

      if (paymentSource.type === "COURT_BOOKING") {
        const payload = buildCourtBookingPayload(paymentSource, customer, currentUser);

        const bookingResult = await createCourtBooking(payload);

        if (!bookingResult?.success || !bookingResult?.data) {
          if (
            bookingResult?.code === "BOOKING_CONFLICT" &&
            paymentSource?.court?.id
          ) {
            navigate(`/courts/${paymentSource.court.id}`, {
              replace: true,
              state: {
                court: paymentSource.court,
                bookingDraft,
                conflictedItems: bookingResult?.details?.conflictedItems || [],
                conflictMessage:
                  bookingResult?.message ||
                  "Some selected slots are no longer available.",
              },
            });
            return;
          }

          setError(
            bookingResult?.message || "Unable to confirm this booking right now."
          );
          setSubmitting(false);
          return;
        }

        const bookingItemId = resolveBookingItemId(bookingResult.data);

        if (!bookingItemId) {
          setError(
            "Booking was created but the booking item ID was not returned."
          );
          setSubmitting(false);
          return;
        }

        const paymentResult = await createDepositPayment({
          bookingItemId,
          userId: currentUser?.id || null,
        });

        if (!paymentResult?.success) {
          setError(paymentResult?.message || "Unable to create payment.");
          setSubmitting(false);
          return;
        }

        if (!paymentResult.data?.paymentUrl) {
          const confirmation = createPendingConfirmation({
            source: paymentSource,
            customer,
            order: bookingResult.data,
            bookingItemId,
            paymentResult,
            paymentStatus: "PAID",
          });

          sessionStorage.setItem(
            BOOKING_CONFIRMATION_STORAGE_KEY,
            serializeConfirmation(confirmation)
          );

          navigate("/booking-confirmed", {
            replace: true,
            state: {
              bookingConfirmed: confirmation,
            },
          });
          return;
        }

        const confirmation = createPendingConfirmation({
          source: paymentSource,
          customer,
          order: bookingResult.data,
          bookingItemId,
          paymentResult,
        });

        sessionStorage.setItem(
          BOOKING_CONFIRMATION_STORAGE_KEY,
          serializeConfirmation(confirmation)
        );

        window.location.replace(paymentResult.data.paymentUrl);
        return;
      }

      setError("Unsupported payment flow.");
      setSubmitting(false);
    } catch (err) {
      setError(err?.message || "Something went wrong while processing payment.");
      setSubmitting(false);
    }
  };

  if (!paymentSource) {
    return (
      <div className={styles.page}>
        <CourtHeader />
        <Container className={styles.container}>
          <div className={styles.stateCard}>
            <h1 className={styles.stateTitle}>Payment details not found</h1>
            <p className={styles.stateText}>
              We could not find the payment information for this request.
            </p>
            <button
              type="button"
              className={styles.primaryButton}
              onClick={() => navigate("/courts", { replace: true })}
            >
              Back to Courts
            </button>
          </div>
        </Container>
        <CourtFooter />
      </div>
    );
  }

  return (
    <div className={styles.page}>
      <CourtHeader />

      <Container className={styles.container}>
        <button type="button" className={styles.backLink} onClick={handleBack}>
          <ArrowLeft className={styles.backIcon} />
          <span>Back</span>
        </button>

        <div className={styles.intro}>
          <h1 className={styles.title}>{pageTitle}</h1>
          <p className={styles.subtitle}>{pageSubtitle}</p>
        </div>

        <div className={styles.layout}>
          <div className={styles.leftColumn}>
            <section className={styles.card}>
              <h2 className={styles.cardTitle}>Your Information</h2>

              <div className={styles.fieldGroup}>
                <label className={styles.label} htmlFor="confirm-full-name">
                  Full Name *
                </label>
                <input
                  id="confirm-full-name"
                  className={styles.input}
                  value={form.fullName}
                  onChange={(event) =>
                    handleFieldChange("fullName", event.target.value)
                  }
                  placeholder="Enter your full name"
                />
              </div>

              <div className={styles.fieldGroup}>
                <label className={styles.label} htmlFor="confirm-phone">
                  Phone Number *
                </label>
                <input
                  id="confirm-phone"
                  className={styles.input}
                  value={form.phone}
                  onChange={(event) =>
                    handleFieldChange("phone", event.target.value)
                  }
                  placeholder="Enter your phone number"
                />
              </div>

              <div className={styles.fieldGroup}>
                <label className={styles.label} htmlFor="confirm-email">
                  Email
                </label>
                <input
                  id="confirm-email"
                  type="email"
                  className={styles.input}
                  value={form.email}
                  onChange={(event) =>
                    handleFieldChange("email", event.target.value)
                  }
                  placeholder="Enter your email"
                />
              </div>
            </section>

            <section className={styles.card}>
              <h2 className={styles.cardTitle}>Payment Method</h2>

              <div className={styles.paymentOptions}>
                {PAYMENT_METHODS.map((method) => {
                  const Icon = method.icon;
                  const active = form.paymentMethod === method.value;

                  return (
                    <button
                      key={method.value}
                      type="button"
                      className={`${styles.paymentOption} ${
                        active ? styles.paymentOptionActive : ""
                      }`}
                      onClick={() => handleFieldChange("paymentMethod", method.value)}
                    >
                      <div className={styles.paymentOptionIcon}>
                        <Icon className={styles.paymentIcon} />
                      </div>
                      <div>
                        <div className={styles.paymentTitle}>{method.label}</div>
                        <div className={styles.paymentDescription}>
                          {method.description}
                        </div>
                      </div>
                    </button>
                  );
                })}
              </div>
            </section>

            <section className={styles.card}>
              <h2 className={styles.cardTitle}>Additional Notes</h2>

              <textarea
                className={styles.textarea}
                value={form.notes}
                onChange={(event) => handleFieldChange("notes", event.target.value)}
                placeholder="Any special requests or notes..."
                rows={5}
              />
            </section>
          </div>

          <aside className={`${styles.card} ${styles.summaryCard}`}>
            <h2 className={styles.summaryTitle}>Payment Summary</h2>

            <div className={styles.summaryVenue}>
              {paymentSource.court?.name || "Court Booking"}
            </div>

            <div className={styles.summaryAddress}>
              <MapPin className={styles.summaryIcon} />
              <span>
                {paymentSource.court?.address || "Address not available"}
              </span>
            </div>

            <div className={styles.summaryDivider} />

            <div className={styles.summaryMetaGrid}>
              <div className={styles.summaryMetaItem}>
                <CalendarDays className={styles.summaryMetaIcon} />
                <div>
                  <div className={styles.summaryMetaLabel}>Date</div>
                  <div className={styles.summaryMetaValue}>{summary.dateLabel}</div>
                </div>
              </div>

              <div className={styles.summaryMetaItem}>
                <Clock3 className={styles.summaryMetaIcon} />
                <div>
                  <div className={styles.summaryMetaLabel}>Time</div>
                  <div className={styles.summaryMetaValue}>{summary.timeLabel}</div>
                </div>
              </div>
            </div>

            <div className={styles.summaryDivider} />

            <div className={styles.summaryRow}>
              <span>Amount</span>
              <strong>{quoteLoading ? "Calculating..." : formatPrice(priceSummary.originalTotal)}</strong>
            </div>

            {isCourtBookingFlow && priceSummary.discountAmount > 0 ? (
              <div className={`${styles.summaryRow} ${styles.discountRow}`}>
                <span>Member discount ({priceSummary.discountPercent}%)</span>
                <strong>-{formatPrice(priceSummary.discountAmount)}</strong>
              </div>
            ) : null}

            {isCourtBookingFlow ? (
              <div className={styles.summaryRow}>
                <span>Deposit due (50%)</span>
                <strong>{formatPrice(priceSummary.depositAmount)}</strong>
              </div>
            ) : null}

            {isCourtBookingFlow ? (
              <div className={styles.summaryNote}>
                Deposit is calculated after eligible member discounts.
              </div>
            ) : null}

            <div className={styles.summaryRow}>
              <span>Payment Method</span>
              <strong>{Number(displayedTotal || 0) <= 0 ? "Free booking" : "VNPay"}</strong>
            </div>

            <div className={`${styles.summaryRow} ${styles.summaryTotal}`}>
              <span>{isCourtBookingFlow ? "Payable now" : "Total"}</span>
              <strong>{quoteLoading ? "Calculating..." : formatPrice(displayedTotal)}</strong>
            </div>

            <button
              type="button"
              className={styles.confirmButton}
              onClick={handleConfirmAndPay}
              disabled={submitting}
            >
              {submitting
                ? Number(displayedTotal || 0) <= 0 ? "Confirming..." : "Redirecting to VNPay..."
                : Number(displayedTotal || 0) <= 0 ? "Confirm booking" : "Confirm and Continue to VNPay"}
            </button>

            <p className={styles.summaryTerms}>
              By continuing, you confirm the information above and agree to proceed.
            </p>

            {(paymentSource.items || []).length > 1 ? (
              <div className={styles.slotInfo}>
                {paymentSource.items.length} slot groups selected
              </div>
            ) : null}
          </aside>
        </div>

        {error ? <div className={styles.errorBox}>{error}</div> : null}
      </Container>

      <CourtFooter />
    </div>
  );
}
