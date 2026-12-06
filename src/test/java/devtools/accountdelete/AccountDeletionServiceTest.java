package devtools.accountdelete;

import java.util.List;

public final class AccountDeletionServiceTest {
    public static void main(String[] args) throws Exception {
        RecordingClient client = new RecordingClient();
        AccountDeletionService service = new AccountDeletionService(client);
        AccountDeletionService.DeletionResult result = service.prepareForPurge(
                new AccountDeletionService.DeletionRequest("user-42", List.of("s1", "s2"), "k1", "r1"));
        require("READY_FOR_TENANT_PURGE".equals(result.state()), "purge gate state");
        require(client.calls.equals(List.of("GET /v1/auth/session/list_for_user/user-42", "POST /v1/auth/session/revoke/s1", "POST /v1/auth/session/revoke/s2", "DELETE /v1/account/keys/revoke/k1")), "revocation order");
        System.out.println("PASS account deletion revokes every session and the account key before purge");
    }

    private static void require(boolean condition, String name) { if (!condition) throw new AssertionError(name); }

    private static final class RecordingClient extends InfraiHttpClient {
        private final java.util.ArrayList<String> calls = new java.util.ArrayList<>();
        RecordingClient() { super("https://api.infrai.cc/v1", "test-key-from-environment"); }
        @Override public String post(String path, String json) { calls.add("POST " + path); return "{\"ok\":true}"; }
        @Override public String delete(String path) { calls.add("DELETE " + path); return "{\"ok\":true}"; }
        @Override public String get(String path) { calls.add("GET " + path); return "{\"ok\":true}"; }
    }
}
