package chronicles.expansion;

import java.io.BufferedReader;
import java.io.IOException;

/**
 * Reads a single Server-Sent Events data payload. Multiple data fields within
 * one SSE event are joined with a newline, per the SSE protocol.
 *
 * Both individual lines and accumulated events have strict limits so a local
 * HTTP peer cannot allocate unbounded memory by omitting line terminators.
 */
final class SseDataReader {
    private static final int MAX_LINE_CHARS = 65_536;
    private static final int MAX_EVENT_CHARS = 65_536;

    private SseDataReader() {}

    static String next(BufferedReader reader, Runnable checkActive) throws IOException {
        StringBuilder data = new StringBuilder();
        for (;;) {
            String line = readBoundedLine(reader, checkActive);
            if (line == null) return data.length() == 0 ? null : payload(data);
            if (line.endsWith("\r")) line = line.substring(0, line.length() - 1);

            if (line.isEmpty()) {
                if (data.length() != 0) return payload(data);
                continue;
            }

            if (!line.startsWith("data:") && !line.equals("data")) continue;
            String value = line.length()==4 ? "" : line.substring(5);
            if (value.startsWith(" ")) value = value.substring(1);
            if ((long) data.length() + value.length() + 1 > MAX_EVENT_CHARS)
                throw new IOException("SSE event limit exceeded");
            data.append(value).append('\n');
        }
    }

    private static String payload(StringBuilder data) {
        // The terminating newline is an SSE separator, not payload content.
        data.setLength(data.length() - 1);
        return data.toString();
    }

    private static String readBoundedLine(BufferedReader reader, Runnable checkActive) throws IOException {
        StringBuilder line = new StringBuilder();
        for (;;) {
            checkActive.run();
            int ch = reader.read();
            if (ch == -1) return line.length() == 0 ? null : line.toString();
            if (ch == '\n') return line.toString();
            if (line.length() >= MAX_LINE_CHARS) throw new IOException("SSE line limit exceeded");
            line.append((char) ch);
        }
    }
}
