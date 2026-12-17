package chronicles.expansion;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicInteger;

/** Self-contained Java 17 regression tests; no Minecraft/Forge libraries needed. */
public final class SseDataReaderTest {
    private static BufferedReader input(String text) {
        return new BufferedReader(new StringReader(text));
    }

    private static void equal(String expected, String actual) {
        if (!Objects.equals(expected, actual))
            throw new AssertionError("Expected " + expected + ", got " + actual);
    }

    private static void fails(String source, String expectedMessage) throws IOException {
        try {
            SseDataReader.next(input(source), () -> {});
            throw new AssertionError("Expected an IOException: " + expectedMessage);
        } catch (IOException expected) {
            equal(expectedMessage, expected.getMessage());
        }
    }

    public static void main(String[] args) throws Exception {
        var events = input(": heartbeat\r\n\r\ndata: {\"choices\": [\r\ndata: {\"delta\": {\"content\": \"ok\"}}]}\r\n\r\ndata: [DONE]\r\n\r\n");
        equal("{\"choices\": [\n{\"delta\": {\"content\": \"ok\"}}]}", SseDataReader.next(events, () -> {}));
        equal("[DONE]", SseDataReader.next(events, () -> {}));
        equal(null, SseDataReader.next(events, () -> {}));

        equal("one\n\ntwo", SseDataReader.next(input("data:one\ndata\ndata:two\n\n"), () -> {}));
        equal("unfinished", SseDataReader.next(input("data: unfinished"), () -> {}));
        equal(null, SseDataReader.next(input(": heartbeat\n\n"), () -> {}));
        equal("", SseDataReader.next(input("data:\n\n"), () -> {}));
        equal("one\ntwo", SseDataReader.next(input("data:one\ndata: two\n\n"), () -> {}));

        fails("data: " + "x".repeat(65_537) + "\n\n", "SSE line limit exceeded");
        fails("data: " + "a".repeat(33_000) + "\ndata: " + "b".repeat(33_000) + "\n\n",
            "SSE event limit exceeded");

        AtomicInteger checks = new AtomicInteger();
        try {
            SseDataReader.next(input("data: never finish\n\n"), () -> {
                if (checks.incrementAndGet() > 5) throw new CancellationException();
            });
            throw new AssertionError("Cancellation was ignored");
        } catch (CancellationException expected) {
            if (checks.get() <= 5) throw new AssertionError("Cancellation not checked");
        }

        System.out.println("PASS: SSE event framing, multi-line JSON, CRLF, EOF, heartbeat, limits and cancellation");
    }
}
