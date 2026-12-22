# Manual release checklist

Run the automated suite first with `mvn test`. Use a disposable database and test provider accounts; do not use real guest contact data.

## Week 4 integrations and release readiness

- [ ] With `NOTIFICATIONS_MODE=mock`, send an email, SMS, and WhatsApp reminder. Confirm each attempt is logged and marked as a mock send.
- [ ] In live mode with missing credentials, each attempted provider reports a failure and the organizer can copy the guest's RSVP URL.
- [ ] In Africa's Talking sandbox, send to a sandbox-recognized number; confirm provider acceptance is reported as success and provider rejection as failure.
- [ ] With a test SMTP account, send an invitation with an `.ics` attachment and a password-reset message.
- [ ] With WhatsApp test credentials and an approved template containing the configured body parameters, send a template message. Confirm provider rejection leaves the `wa.me` URL and RSVP URL available.
- [ ] With Google Calendar disabled or without an OAuth token, sync returns the `.ics` fallback link.
- [ ] With a test Google OAuth token, sync creates an event with the event title/date/location and a 1-day popup reminder. With an invalid token or provider outage, it returns the `.ics` fallback.
- [ ] Change language to Kiswahili on a non-root page, navigate through the app, and verify the preference remains selected. Repeat in English.
- [ ] Open the public RSVP page in both languages at 360 px and 768 px. Verify date, event details, all response choices, validation messages, and submit action remain readable and tappable.
- [ ] Check the event detail, guest, and admin tables at 360 px, 768 px, and desktop width. Confirm tables stack as cards below 576 px and no page-level horizontal overflow occurs.
- [ ] Load guest lists with 1,000 seeded rows and verify paging remains at 50 guests per page.
- [ ] Confirm production profile has HTTPS, secure session cookies, secrets from environment/secret storage, database TLS/backups, and expected health endpoints before release.

## Broader PRD smoke checks

- [ ] Register, sign in/out, request a password reset, and reset once using a test SMTP account.
- [ ] Verify owner-only event access, event CRUD, search/filter, derived status, and delete confirmation.
- [ ] Add, edit, complete/uncomplete, and delete event checklist tasks; verify progress updates and another user's task/event returns 404.
- [ ] Add/edit/delete expenses; verify totals, remaining, category chart, over-budget confirmation, and budget PDF.
- [ ] Add a guest, import mixed UTF-8 CSV rows, respond via a public RSVP link, and verify organizer stats.
- [ ] Export the guest list as PDF and Excel and confirm names/statuses and any status filter are correct.
- [ ] Force a notification failure and verify the organizer sees the copyable RSVP link and, when the guest has a phone, a prefilled WhatsApp share link.
- [ ] As an admin, search and paginate users, enable/disable an account, and delete a disposable account; verify deleted users' events and child records are removed.
- [ ] Verify the last active admin cannot be disabled/deleted and an admin cannot disable/delete their own account.
- [ ] Verify admin stats count users, events, guests, responded RSVPs, sent notifications, and failed notifications; verify admin page/API access is denied to a normal user.

Record failures with environment/profile, steps, expected behavior, and observed behavior; never put tokens or credentials in the report.
