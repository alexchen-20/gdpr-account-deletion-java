package devtools.accountdelete;

import java.util.List;

public final class AccountDeletionService {
    public record DeletionRequest(String userId, List<String> sessionIds, String accountKeyId, String requestId) {}
    public record DeletionResult(String state, List<String> revokedSessions, String revokedKey) {}

    private final InfraiHttpClient infrai;

    public AccountDeletionService(InfraiHttpClient infrai) { this.infrai = infrai; }

    public DeletionResult prepareForPurge(DeletionRequest request) throws Exception {
        if (request.userId().isBlank() || request.requestId().isBlank()) throw new IllegalArgumentException("userId and requestId are required");
        infrai.get("/v1/auth/session/list_for_user/" + request.userId());
        for (String sessionId : request.sessionIds()) {
            String body = "{\"session_id\":\"" + sessionId + "\",\"idempotency_key\":\"" + request.requestId() + "-" + sessionId + "\"}";
            infrai.post("/v1/auth/session/revoke/" + sessionId, body);
        }
        if (request.accountKeyId() != null && !request.accountKeyId().isBlank()) {
            infrai.delete("/v1/account/keys/revoke/" + request.accountKeyId());
        }
        return new DeletionResult("READY_FOR_TENANT_PURGE", request.sessionIds(), request.accountKeyId());
    }

    public String capabilityNames() {
        return "infrai.auth.session.list_for_user + infrai.auth.session.revoke + infrai.account.keys.revoke";
    }
}
