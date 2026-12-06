package devtools.accountdelete;

import java.util.Arrays;
import java.util.List;

public final class DeletionDemo {
    public static void main(String[] args) throws Exception {
        if (args.length != 4 || args[0].isBlank() || args[1].isBlank() || args[2].isBlank() || args[3].isBlank()) {
            System.err.println("Usage: DeletionDemo <user-id> <session-id[,session-id...]> <account-key-id> <request-id>");
            System.exit(2);
        }
        List<String> sessionIds = Arrays.stream(args[1].split(","))
                .map(String::trim)
                .filter(id -> !id.isBlank())
                .toList();
        if (sessionIds.isEmpty()) {
            throw new IllegalArgumentException("at least one session ID is required");
        }
        AccountDeletionService service = new AccountDeletionService(
                new InfraiHttpClient("https://api.infrai.cc", System.getenv("INFRAI_API_KEY")));
        AccountDeletionService.DeletionRequest request = new AccountDeletionService.DeletionRequest(
                args[0], sessionIds, args[2], args[3]);
        System.out.println(service.prepareForPurge(request));
    }
}
