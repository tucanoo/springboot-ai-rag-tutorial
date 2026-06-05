# API Rate Limits

Tucanoo Cloud limits how many API requests you can make each minute. The limit depends on your plan.

## Limits Per Plan

- **Free**: 60 requests per minute
- **Pro**: 600 requests per minute
- **Business**: 3,000 requests per minute
- **Enterprise**: Custom limits, set with your account manager

Limits are measured per minute, across your whole account.

## What Happens When You Exceed the Limit

If you send too many requests, the API returns **HTTP 429 Too Many Requests**. Your request is not processed. Wait, then try again.

## Response Headers

Every API response includes headers that help you manage your usage:

- **X-RateLimit-Remaining**: How many requests you have left in the current minute.
- **Retry-After**: On a 429 response, the number of seconds to wait before you try again.

## How to Avoid 429 Errors

- Check the **X-RateLimit-Remaining** header and slow down as it nears zero.
- When you get a 429, wait the number of seconds in **Retry-After** before retrying.
- Use backoff: wait a little longer after each failed retry.
- Spread large jobs over time instead of sending many requests at once.

## Need a Higher Limit?

If you often hit your limit, you have two options:

1. Upgrade your plan for a higher limit.
2. For very high needs, talk to sales about an Enterprise plan with custom limits.

Contact support if you see 429 errors you cannot explain.
