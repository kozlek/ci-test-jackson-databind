import java.io.*;
import java.nio.charset.StandardCharsets;

/** Time writing lines to a child process: flushed one by one, or buffered. */
public class Probe {
  public static void main(String[] args) throws Exception {
    int n = Integer.parseInt(args[0]);
    String line = "{\"result\":{\"id\":\"[engine:junit-jupiter]/[class:tools.jackson.databind.ser.TestSerializationOrder]/[method:testOrderWithMixins()]\",\"outcome\":\"passed\",\"started_ms\":1797953652766,\"ms\":3,\"failure\":null}}";
    for (int round = 1; round <= 3; round++) {
      for (String way : new String[] {"flush", "buffered", "ask"}) {
        Process p = new ProcessBuilder("way".equals("ask") ? "cat" : "cat").start();
        BufferedWriter w = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), StandardCharsets.UTF_8));
        BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8));
        Thread drain = null;
        if (!way.equals("ask")) {
          drain = new Thread(() -> { try { while (r.readLine() != null) {} } catch (IOException e) {} });
          drain.start();
        }
        long t = System.nanoTime();
        for (int i = 0; i < n; i++) {
          w.write(line);
          w.write('\n');
          if (way.equals("flush")) w.flush();
          if (way.equals("ask")) { w.flush(); r.readLine(); }
        }
        w.close();
        if (drain != null) drain.join();
        p.waitFor();
        double ms = (System.nanoTime() - t) / 1e6;
        System.out.printf("round %d %-8s %d lines: %8.1f ms, %.1f us a line%n", round, way, n, ms, ms * 1000 / n);
      }
    }
  }
}
