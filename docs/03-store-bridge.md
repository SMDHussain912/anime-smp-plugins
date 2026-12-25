# StoreBridge

Connects the server to the web store. Built after Season 1 plays well.

## Features

1. Fetch paid orders from the store API.
2. Claim an order before delivering, so it cannot be delivered twice.
3. Run only commands from an allow list, then report success or failure.
4. Send leaderboard and fallen player data to the website.

## Safety

- API key lives in the server's `config.yml`, never in Git.
- HTTPS only.
- Network calls run off the main thread; commands run back on the main thread.
- If the result is uncertain, mark it for staff review instead of retrying blindly.
- Sell cosmetics only. No paid revives or paid power.

## Done when

- [ ] One test order is delivered exactly once
- [ ] A restart in the middle of delivery does not deliver twice
- [ ] A wrong API key fails safely with a clear log message
