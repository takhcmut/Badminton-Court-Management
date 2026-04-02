import React, { useEffect, useMemo, useState } from "react";
import {
  AlertCircle,
  CalendarDays,
  CheckCircle2,
  Clock3,
  CreditCard,
  MapPin,
} from "lucide-react";
import { CourtHeader } from "../../court/components/CourtHeader";
import { CourtFooter } from "../../court/components/CourtFooter";
import { handleVnpayReturn } from "../api/bookingApi";

function formatPrice(value) {
  return `${Number(value || 0).toLocaleString("vi-VN")} VND`;
}

function formatDate(value) {
  if (!value) return "-";
  return new Date(value).toLocaleDateString("vi-VN", {
    weekday: "long",
    day: "2-digit",
    month: "long",
    year: "numeric",
  });
}

function formatTimeRange(start, end) {
  if (!start || !end) return "-";

  const s = new Date(start).toLocaleTimeString("vi-VN", {
    hour: "2-digit",
    minute: "2-digit",
  });
  const e = new Date(end).toLocaleTimeString("vi-VN", {
    hour: "2-digit",
    minute: "2-digit",
  });

  return `${s} - ${e}`;
}

function SummaryRow({ icon: Icon, label, value }) {
  return (
    <div className="flex items-start gap-3 rounded-xl bg-slate-50 p-4">
      <div className="mt-0.5 rounded-lg bg-blue-50 p-2 text-blue-600">
        <Icon size={16} />
      </div>
      <div>
        <p className="text-xs text-slate-500">{label}</p>
        <p className="text-sm font-medium text-slate-800">{value}</p>
      </div>
    </div>
  );
}

export default function BookingConfirmationPage() {
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [result, setResult] = useState(null);

  const query = useMemo(
    () => Object.fromEntries(new URLSearchParams(window.location.search)),
    []
  );

  useEffect(() => {
    async function verifyPayment() {
      try {
        if (!query.vnp_TxnRef) {
          throw new Error("Missing payment transaction information.");
        }

        const res = await handleVnpayReturn(query);

        if (!res?.success || !res?.data) {
          throw new Error(
            res?.message || "Unable to verify the payment result."
          );
        }

        setResult(res.data);
      } catch (e) {
        setError(e.message || "Unable to verify the payment result.");
      } finally {
        setLoading(false);
      }
    }

    verifyPayment();
  }, [query]);

  const displayId =
    result?.bookingCode || result?.bookingItemId || result?.id || "-";
  const totalPrice =
    result?.totalPrice ?? result?.price ?? result?.finalAmount ?? 0;
  const venueName = result?.venueName || result?.courtName || "-";

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <CourtHeader />

      <main className="mx-auto w-full max-w-5xl px-4 py-8 sm:px-6 lg:px-8">
        {loading ? (
          <section className="mx-auto max-w-3xl rounded-3xl border border-slate-200 bg-white p-8 text-center shadow-sm">
            <p className="text-lg font-semibold text-slate-900">
              Verifying payment...
            </p>
            <p className="mt-2 text-sm text-slate-500">
              Please wait while we confirm your booking payment result.
            </p>
          </section>
        ) : error ? (
          <section className="mx-auto max-w-3xl rounded-3xl border border-red-200 bg-white p-8 shadow-sm">
            <div className="flex items-center gap-3 text-red-600">
              <AlertCircle size={28} />
              <div>
                <h1 className="text-2xl font-bold text-slate-900">
                  Payment verification failed
                </h1>
                <p className="mt-1 text-sm text-slate-500">
                  We could not confirm this transaction.
                </p>
              </div>
            </div>

            <div className="mt-6 rounded-2xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
              {error}
            </div>

            <div className="mt-6 flex flex-wrap gap-3">
              <a
                href="/my-bookings"
                className="inline-flex h-12 items-center justify-center rounded-xl bg-blue-600 px-5 text-sm font-semibold text-white transition hover:bg-blue-700"
              >
                View My Bookings
              </a>
              <a
                href="/"
                className="inline-flex h-12 items-center justify-center rounded-xl border border-slate-300 bg-white px-5 text-sm font-semibold text-slate-700 transition hover:bg-slate-50"
              >
                Back to Home
              </a>
            </div>
          </section>
        ) : (
          <section className="mx-auto max-w-4xl">
            <div className="rounded-[28px] border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
              <div className="flex flex-col items-center text-center">
                <div className="flex h-20 w-20 items-center justify-center rounded-full bg-green-100 text-green-600">
                  <CheckCircle2 size={36} />
                </div>

                <h1 className="mt-5 text-4xl font-bold tracking-tight text-slate-900">
                  Deposit Paid Successfully
                </h1>
                <p className="mt-3 max-w-xl text-sm leading-6 text-slate-500">
                  Your booking has been confirmed after the representative paid
                  the 50% deposit.
                </p>
              </div>

              <div className="mt-8 overflow-hidden rounded-[24px] border border-slate-200">
                <div className="bg-blue-600 px-6 py-5 text-white">
                  <p className="text-sm text-blue-100">Booking Reference</p>
                  <p className="mt-1 text-3xl font-bold tracking-wide">
                    {displayId}
                  </p>
                </div>

                <div className="space-y-6 p-6">
                  <div className="border-b border-slate-200 pb-5">
                    <h2 className="text-2xl font-semibold text-slate-900">
                      {venueName}
                    </h2>
                    <div className="mt-2 flex items-start gap-2 text-sm text-slate-500">
                      <MapPin size={16} className="mt-0.5 shrink-0" />
                      <span>{result?.venueAddress || "-"}</span>
                    </div>
                  </div>

                  <div className="grid gap-3 sm:grid-cols-2">
                    <SummaryRow
                      icon={CalendarDays}
                      label="Date"
                      value={formatDate(result?.startTime)}
                    />
                    <SummaryRow
                      icon={Clock3}
                      label="Time"
                      value={formatTimeRange(result?.startTime, result?.endTime)}
                    />
                    <SummaryRow
                      icon={CreditCard}
                      label="Deposit Paid"
                      value={formatPrice(result?.depositAmount)}
                    />
                    <SummaryRow
                      icon={CreditCard}
                      label="Remaining Amount"
                      value={formatPrice(result?.remainingAmount)}
                    />
                  </div>

                  <div className="border-y border-slate-200 py-5">
                    <h3 className="text-lg font-semibold text-slate-900">
                      Booking Summary
                    </h3>

                    <div className="mt-4 grid gap-3 text-sm sm:grid-cols-[160px_minmax(0,1fr)]">
                      <span className="text-slate-500">Court:</span>
                      <span className="font-medium text-slate-800 sm:text-right">
                        {result?.courtName || "-"}
                      </span>

                      <span className="text-slate-500">Representative:</span>
                      <span className="font-medium text-slate-800 sm:text-right">
                        {result?.representative?.fullName || "-"}
                      </span>

                      <span className="text-slate-500">Phone:</span>
                      <span className="font-medium text-slate-800 sm:text-right">
                        {result?.representative?.phoneNumber || "-"}
                      </span>

                      <span className="text-slate-500">Email:</span>
                      <span className="font-medium text-slate-800 sm:text-right">
                        {result?.representative?.email || "-"}
                      </span>

                      <span className="text-slate-500">Transaction Ref:</span>
                      <span className="font-medium text-slate-800 sm:text-right">
                        {result?.txnRef || "-"}
                      </span>
                    </div>
                  </div>

                  <div className="flex items-center justify-between gap-4">
                    <span className="text-lg font-semibold text-slate-900">
                      Total Court Price
                    </span>
                    <span className="text-4xl font-bold tracking-tight text-slate-900">
                      {formatPrice(totalPrice)}
                    </span>
                  </div>
                </div>
              </div>

              <div className="mt-6 rounded-2xl border border-blue-200 bg-blue-50 p-5">
                <h3 className="text-sm font-semibold text-blue-900">
                  Important Information
                </h3>
                <ul className="mt-3 list-disc space-y-2 pl-5 text-sm leading-6 text-blue-800">
                  <li>The representative is responsible for final settlement.</li>
                  <li>Invited players can still pay their share before checkout.</li>
                  <li>Show the check-in QR at the venue before playing.</li>
                </ul>
              </div>

              <div className="mt-6 grid gap-3 sm:grid-cols-2">
                <a
                  href="/my-bookings"
                  className="inline-flex h-12 items-center justify-center rounded-xl bg-blue-600 px-4 text-sm font-semibold text-white transition hover:bg-blue-700"
                >
                  View My Bookings
                </a>

                <a
                  href={result?.courtId ? `/courts/${result.courtId}` : "/"}
                  className="inline-flex h-12 items-center justify-center rounded-xl border border-slate-300 bg-white px-4 text-sm font-semibold text-slate-700 transition hover:bg-slate-50"
                >
                  Book Another Court
                </a>
              </div>
            </div>
          </section>
        )}
      </main>

      <CourtFooter />
    </div>
  );
}