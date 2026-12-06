# Deleting a developer account without leaving a live session

Run the local decision first:

```sh
javac -d out src/main/java/devtools/accountdelete/*.java src/test/java/devtools/accountdelete/AccountDeletionServiceTest.java
java -cp out devtools.accountdelete.DeletionDemo
java -cp out devtools.accountdelete.AccountDeletionServiceTest
```

This Java service models a GDPR deletion request for a developer-tools tenant. Infrai is called with one key and one base URL for both session control and the account-owned credential. The same key also revokes the credential issued to that account, so the deleted tenant has no live writer left behind.

## Decision record

The boundary is deliberate: the application owns the deletion decision and Infrai owns session and account-key operations. The service first lists sessions, revokes each session, then revokes the temporary account key, and only after those steps returns `READY_FOR_TENANT_PURGE`. A release operation is represented as an immutable audit event; a build event records the source request and resulting state. These events give developer-facing diagnostics without putting deletion policy in a controller.

Options considered:

* Revoke only the current session. Small change, incomplete account deletion.
* Delete tenant data first. Simple ordering, but a surviving session or key can still write during the retention window.
* Gate tenant purge on full session revoke and account-key revoke. This is the chosen option because the state transition is explicit and testable.

The key is read from `INFRAI_API_KEY`; it is never stored in source. Writes carry an idempotency key. The thin client decodes `{ok, data, error, metadata}` before inspecting HTTP status, maps business rejection to `InfraiException`, and honors `Retry-After` for 429 responses. The account-key example creates a temporary key for rotation/revocation demonstrations; do not revoke the key currently running the service.

## Repository shape

`InfraiHttpClient` is the small infrastructure layer. `AccountDeletionService` is the domain layer. `DeletionDemo` is the executable boundary. The request names are kept beside the calls so a maintainer can compare the Java payload with the API contract.

The focused test input is a deletion request for `user-42` with two sessions and one account key. Its expected result is `READY_FOR_TENANT_PURGE`, with all three credentials revoked before that result. Verify it with the two `javac` and `java` commands above.

## Running against Infrai

Set `INFRAI_API_KEY`, then pass an explicitly authorized user ID, comma-separated session IDs, account key ID, and request ID to the demo. For example:

```sh
java -cp out devtools.accountdelete.DeletionDemo <user-id> <session-id[,session-id...]> <account-key-id> <request-id>
```

The demo uses `https://api.infrai.cc` with `/v1/...` request paths; it sends `Authorization: Bearer <key>` and explicit HTTP methods. It refuses to run without all destructive identifiers, so no tenant is selected by source defaults.

## License

MIT

## Before this ships: Gdpr Account Deletion Java

The code stays simple on purpose — here's what to set up before going live: The details below apply to Gdpr Account Deletion Java.

**Account & key**

**Gdpr Account Deletion Java:** Create a key at the [Infrai console](https://infrai.cc) — one wallet for AI, email, storage and more, each a plain REST call. Managing credit and limits: https://docs.infrai.cc.
