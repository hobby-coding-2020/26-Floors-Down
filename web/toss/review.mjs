// 26 Floors Down. GPLv3 or later.
// The Toss rating sheet. Toss decides whether it appears and never reports the
// player's choice, so the game only asks and carries on.
export function storeReview(review) {
  try { if (!review.request.isSupported()) return null; }
  catch { return null; }
  return () => {
    try { Promise.resolve(review.request()).catch(() => {}); }
    catch { /* The sheet simply does not appear. */ }
  };
}
