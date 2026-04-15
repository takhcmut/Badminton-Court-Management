const EMPTY_CONFLICTED_ITEMS = Object.freeze([]);

export function getCourtDetailLocationState(locationState) {
  const safeState =
    locationState && typeof locationState === "object" ? locationState : {};

  return {
    stateCourt: safeState.court || null,
    restoredBookingDraft: safeState.bookingDraft || null,
    conflictedItems: Array.isArray(safeState.conflictedItems)
      ? safeState.conflictedItems
      : EMPTY_CONFLICTED_ITEMS,
    conflictMessage:
      typeof safeState.conflictMessage === "string"
        ? safeState.conflictMessage
        : "",
  };
}

export { EMPTY_CONFLICTED_ITEMS };
