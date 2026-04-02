import React from "react";
import { CalendarDays, Clock3, MapPin, X } from "lucide-react";
import { QRCodeCanvas } from "qrcode.react";

function formatDate(date) {
  if (!date) return "-";
  return new Date(date).toLocaleDateString("en-GB", {
    weekday: "long",
    day: "2-digit",
    month: "long",
    year: "numeric",
  });
}

function formatTimeRange(start, end) {
  if (!start || !end) return "-";
  const s = new Date(start).toLocaleTimeString("en-GB", {
    hour: "2-digit",
    minute: "2-digit",
  });
  const e = new Date(end).toLocaleTimeString("en-GB", {
    hour: "2-digit",
    minute: "2-digit",
  });
  return `${s} - ${e}`;
}

export function BookingQrModal({
  open,
  booking,
  qrData,
  loading = false,
  onClose,
}) {
  if (!open) return null;

  const qrValue =
    qrData?.qrValue ||
    qrData?.token ||
    qrData?.checkinToken ||
    "";

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/60 px-4">
      <div className="w-full max-w-lg rounded-3xl bg-white p-6 shadow-2xl">
        <div className="flex items-start justify-between gap-4">
          <div>
            <h2 className="text-2xl font-bold text-slate-900">Booking Check-in QR</h2>
            <p className="mt-1 text-sm text-slate-500">
              Show this QR code to staff for scanning at the venue.
            </p>
          </div>

          <button
            type="button"
            onClick={onClose}
            className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-slate-200 text-slate-500 hover:bg-slate-50"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="mt-6 rounded-2xl border border-slate-200 bg-slate-50 p-4">
          <div className="space-y-3 text-sm text-slate-700">
            <div className="flex items-center gap-2">
              <MapPin className="h-4 w-4 text-slate-400" />
              <span>{booking?.venueName || "-"}</span>
            </div>

            <div className="flex items-center gap-2">
              <CalendarDays className="h-4 w-4 text-slate-400" />
              <span>{formatDate(booking?.startTime)}</span>
            </div>

            <div className="flex items-center gap-2">
              <Clock3 className="h-4 w-4 text-slate-400" />
              <span>{formatTimeRange(booking?.startTime, booking?.endTime)}</span>
            </div>

            <div className="text-sm">
              <span className="text-slate-400">Booking ID: </span>
              <span className="font-medium text-slate-900">
                {booking?.bookingCode || booking?.bookingOrderId || "-"}
              </span>
            </div>
          </div>
        </div>

        <div className="mt-6 flex justify-center">
          <div className="rounded-3xl border border-slate-200 bg-white p-5 shadow-sm">
            {loading ? (
              <div className="flex h-[260px] w-[260px] items-center justify-center text-sm text-slate-500">
                Loading QR code...
              </div>
            ) : qrData?.qrImageUrl ? (
              <img
                src={qrData.qrImageUrl}
                alt="Booking check-in QR"
                className="h-[260px] w-[260px] rounded-2xl object-contain"
              />
            ) : qrValue ? (
              <QRCodeCanvas
                value={qrValue}
                size={260}
                includeMargin
              />
            ) : (
              <div className="flex h-[260px] w-[260px] items-center justify-center text-sm text-red-500">
                QR code is unavailable.
              </div>
            )}
          </div>
        </div>

        {qrData?.expiredAt ? (
          <p className="mt-4 text-center text-sm text-slate-500">
            QR expires at {new Date(qrData.expiredAt).toLocaleString("en-GB")}
          </p>
        ) : null}

        <div className="mt-6 rounded-2xl border border-blue-200 bg-blue-50 p-4 text-sm text-blue-800">
          Please keep this screen open and present the QR code to staff upon arrival.
        </div>
      </div>
    </div>
  );
}