export function formatVnd(amount) {
  const n = Number(amount || 0);
  return new Intl.NumberFormat("vi-VN").format(n) + " VND";
}

export function formatVndCompact(amount) {
  const n = Number(amount || 0);

  // 1.5M VND
  if (n >= 1_000_000) {
    const m = Math.round((n / 1_000_000) * 10) / 10; // 1 decimal
    return `${String(m).replace(/\.0$/, "")}M VND`;
  }

  // 150k VND
  if (n >= 1_000) {
    return `${Math.round(n / 1000)}k VND`;
  }

  return `${n} VND`;
}

export function formatPricePerHour(amount) {
  const n = Number(amount || 0);
  if (n % 1000 === 0) return `${n / 1000}k VND/hour`;
  return `${formatVnd(n)}/hour`;
}

export function formatAddress(court) {
  const parts = [
    court.address_line,
    court.ward ? `Phường ${court.ward}` : null,
    court.district ? `Quận ${court.district}` : null,
    court.city,
  ].filter(Boolean);

  return parts.join(", ");
}
