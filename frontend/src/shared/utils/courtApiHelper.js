export function unwrapDetails(payload) {
  if (!payload) return null;
  return payload.details ?? payload.data ?? payload.result ?? payload;
}

export function extractErrorMessage(err) {
  const data = err?.response?.data;

  if (typeof data?.message === "string" && data.message.trim()) {
    return data.message;
  }

  if (typeof data?.error === "string" && data.error.trim()) {
    return data.error;
  }

  if (typeof data?.details === "string" && data.details.trim()) {
    return data.details;
  }

  if (Array.isArray(data?.errors) && data.errors.length > 0) {
    const first = data.errors[0];

    if (typeof first === "string" && first.trim()) {
      return first;
    }

    if (typeof first?.message === "string" && first.message.trim()) {
      return first.message;
    }

    if (typeof first?.defaultMessage === "string" && first.defaultMessage.trim()) {
      return first.defaultMessage;
    }
  }

  return err?.message || "Something went wrong";
}

export function extractError(err) {
  const data = err?.response?.data;

  return {
    message: extractErrorMessage(err),
    code: data?.code ?? null,
    details: data?.details ?? null,
    status: err?.response?.status ?? null,
  };
}

function pickArray(x) {
  return Array.isArray(x) ? x : [];
}

export function normalizePaged(details, fallbackLimit = 12) {
  if (!details) {
    return { items: [], total: 0, page0: 0, size: fallbackLimit };
  }

  if (Array.isArray(details.content)) {
    const size = Number(details.size ?? fallbackLimit) || fallbackLimit;
    const page0 = Number(details.number ?? 0) || 0;
    const total =
      Number(
        details.totalElements ??
          details.total ??
          details.total_items ??
          details.totalItems ??
          0
      ) || 0;

    return { items: details.content, total, page0, size };
  }

  if (Array.isArray(details.items)) {
    const size = Number(details.size ?? details.limit ?? fallbackLimit) || fallbackLimit;

    const rawPage = details.page ?? details.pageNumber ?? details.number ?? 0;
    let page0 = Number(rawPage) || 0;

    if (page0 >= 1 && Number.isInteger(page0) && details.number == null) {
      page0 -= 1;
    }

    const total =
      Number(
        details.total ??
          details.totalElements ??
          details.total_items ??
          details.totalItems ??
          details.count ??
          0
      ) || details.items.length;

    return {
      items: details.items,
      total,
      page0: Math.max(0, page0),
      size,
    };
  }

  if (Array.isArray(details.data) || details.meta) {
    const items = pickArray(details.data);
    const meta = details.meta || {};
    const size = Number(meta.size ?? meta.limit ?? fallbackLimit) || fallbackLimit;
    const page0 = Number(meta.page ?? meta.number ?? 0) || 0;
    const total = Number(meta.totalElements ?? meta.total ?? items.length) || items.length;

    return { items, total, page0, size };
  }

  return { items: [], total: 0, page0: 0, size: fallbackLimit };
}