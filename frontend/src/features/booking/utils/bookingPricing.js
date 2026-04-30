const BOOKING_DEPOSIT_RATE = 0.5;

const TIER_DISCOUNTS = {
  "Active Player": 5,
  "Pro Player": 10,
  "Court Legend": 15,
};

export function getBookingDiscountPercent(membershipSnapshot) {
  const tier = membershipSnapshot?.progress?.currentTier?.tier;
  return TIER_DISCOUNTS[tier] || 0;
}

export function calculateBookingPriceSummary(totalPrice, discountPercent = 0) {
  const originalTotal = Math.max(0, Number(totalPrice || 0));
  const safeDiscountPercent = Math.max(0, Math.min(100, Number(discountPercent || 0)));
  const discountAmount = Math.round((originalTotal * safeDiscountPercent) / 100);
  const discountedTotal = Math.max(0, originalTotal - discountAmount);
  const depositAmount = Math.round(discountedTotal * BOOKING_DEPOSIT_RATE);

  return {
    originalTotal,
    discountPercent: safeDiscountPercent,
    discountAmount,
    discountedTotal,
    depositAmount,
  };
}
