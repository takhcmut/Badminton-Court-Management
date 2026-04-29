# Membership XP Formula

SmashPoint membership progression rewards completed badminton activity, not only spending. XP should be granted only after the relevant action is confirmed by the system, staff checkout, or event check-in.

## Tier Threshold Formula

```txt
XP_min(n) = round(180 * (n - 1)^1.65)
```

Where:

- Starter = tier index 1
- Active Player = tier index 2
- Pro Player = tier index 3
- Court Legend = tier index 4

Approximate thresholds:

| Tier | Minimum XP |
| --- | ---: |
| Starter | 0 XP |
| Active Player | 180 XP |
| Pro Player | 565 XP |
| Court Legend | 1100 XP |

The first upgrade is achievable after several real activities. Higher levels require consistent participation because the curve grows non-linearly. This keeps top-tier status meaningful while still letting new players see progress early.

## XP Earning Sources

| Action | XP |
| --- | ---: |
| Pay for a court booking | +40 XP |
| Host a booking and complete checkout successfully | +30 XP |
| Join a shared court session and complete checkout | +25 XP |
| Join a club event and check in successfully | +35 XP |
| Submit a valid review after checkout | +15 XP |
| Add photos to a review | +5 XP |
| Receive a helpful like on a published review | +2 XP per like, capped at 20 XP per review |
| Invite a friend/player who completes checkout | +30 XP |
| No-show or cancelled booking | 0 XP |
| Refunded booking | Reverse related XP |

## Abuse Prevention Rules

- Award XP only after confirmed completion, check-in, or checkout.
- Do not award XP for cancelled bookings, no-shows, failed payments, or pending event registrations.
- Reverse XP when a related booking is refunded.
- Cap helpful-like XP at 20 XP per review so one viral review does not dominate progression.
- Keep XP event records idempotent by source object, such as booking item ID, event registration ID, review ID, or invite ID.

## Helper Logic

```ts
type MembershipTier = 'Starter' | 'Active Player' | 'Pro Player' | 'Court Legend';

const tierConfig: Array<{ tier: MembershipTier; minXp: number }> = [
  { tier: 'Starter', minXp: 0 },
  { tier: 'Active Player', minXp: 180 },
  { tier: 'Pro Player', minXp: 565 },
  { tier: 'Court Legend', minXp: 1100 },
];

function getMembershipProgress(totalXp: number) {
  const currentIndex = tierConfig.findIndex((tier, index) => {
    const nextTier = tierConfig[index + 1];
    return !nextTier || totalXp < nextTier.minXp;
  });

  const currentTier = tierConfig[currentIndex];
  const nextTier = tierConfig[currentIndex + 1] ?? null;
  const currentMin = currentTier.minXp;
  const nextMin = nextTier?.minXp ?? currentMin;
  const progress =
    nextTier === null
      ? 100
      : Math.min(100, Math.round(((totalXp - currentMin) / (nextMin - currentMin)) * 100));

  return {
    currentTier,
    nextTier,
    progress,
    xpToNextTier: nextTier ? nextTier.minXp - totalXp : 0,
  };
}
```
