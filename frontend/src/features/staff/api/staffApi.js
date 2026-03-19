import { todayBookingsMockResponse } from "./todayBookingsMockResponse";

// bật/tắt mock ở đây
const USE_MOCK = true;

function wait(ms = 400) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

export async function getCourtBookingItems({ courtId, status, from, to }) {
  if (USE_MOCK) {
    await wait();

    let items = [...todayBookingsMockResponse.data.items];

    if (status) {
      items = items.filter((item) => item.status === status);
    }

    const stats = {
      total: items.length,
      pending: items.filter((x) => x.status === "PENDING").length,
      active: items.filter((x) =>
        ["IN_PROGRESS", "CHECKED_IN"].includes(x.status)
      ).length,
      completed: items.filter((x) => x.status === "COMPLETED").length,
    };

    return {
      success: true,
      message: "Mock load success",
      data: {
        bookingDate: todayBookingsMockResponse.data.bookingDate,
        stats,
        items,
      },
    };
  }

  // API thật
  // const response = await axiosClient.get(`/booking-items/courts/${courtId}`, {
  //   params: { status, from, to },
  // });
  // return response?.data;

  return {
    success: false,
    message: "Real API not connected yet",
    data: null,
  };
}

export async function updateBookingItemStatus(bookingItemId, payload) {
  if (USE_MOCK) {
    await wait(300);
    return {
      success: true,
      message: "Mock update success",
      data: {
        bookingItemId,
        status: payload?.status,
      },
    };
  }

  // API thật
  // const response = await axiosClient.patch(
  //   `/booking-items/${bookingItemId}/status`,
  //   payload
  // );
  // return response?.data;

  return {
    success: false,
    message: "Real API not connected yet",
  };
}