export const defaultEventNotificationOptions = {
  oneDayBefore: true,
  oneHourBefore: true,
  registrationOpens: false,
  eventChanges: true,
  slotAvailable: false,
};

export function normalizeOptions(options = {}) {
  return {
    ...defaultEventNotificationOptions,
    ...options,
  };
}

export function normalizeSubscription(subscription) {
  if (!subscription) return null;
  if (!Object.prototype.hasOwnProperty.call(subscription, "subscribed")) return null;
  return {
    ...subscription,
    subscribed: subscription.subscribed === true,
    options: normalizeOptions(subscription.options),
  };
}
