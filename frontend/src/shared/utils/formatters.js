export function formatVndCompact(amount) {
  const n = Number(amount || 0);

  // 150000 -> 150k VND
  if (n >= 1000) {
    const k = Math.round(n / 1000);
    return `${k}k VND`;
  }

  return new Intl.NumberFormat("vi-VN").format(n) + " VND";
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
