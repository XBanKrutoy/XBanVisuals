package ru.xban.visuals;

import net.minecraft.client.MinecraftClient;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/** Discord Rich Presence через IPC (нужен Application ID приложения из discord.com/developers). */
final class Discord {
    private static volatile Thread thread;
    private static volatile boolean running = false;
    private static volatile String details = "";
    private static volatile String state = "";
    private static volatile String appId = "";

    private Discord() {
    }

    static void tick(MinecraftClient c, int t) {
        String id = Config.text("Discord RPC", "Application ID").trim();
        boolean want = Config.on("Discord RPC") && !id.isEmpty();
        if (!want) {
            if (running) stop();
            return;
        }
        if (t % 100 == 0 || !running) {
            String server = "сервере";
            boolean hide = Config.on("Streamer Mode") && Config.flag("Streamer Mode", "Скрыть сервер");
            if (Config.flag("Discord RPC", "Показывать сервер") && !hide && c.getCurrentServerEntry() != null) {
                server = c.getCurrentServerEntry().address;
            }
            details = Config.text("Discord RPC", "Строка").replace("{server}", server);
            if (c.world == null) state = "В меню";
            else if (c.getCurrentServerEntry() == null) state = "Одиночная игра";
            else state = "В игре";
        }
        if (!running || !id.equals(appId)) {
            appId = id;
            start();
        }
    }

    private static void start() {
        stop();
        running = true;
        long startSec = System.currentTimeMillis() / 1000;
        Thread th = new Thread(() -> loop(startSec), "xVisuals-discord");
        th.setDaemon(true);
        thread = th;
        th.start();
    }

    static void stop() {
        running = false;
        Thread th = thread;
        if (th != null) th.interrupt();
        thread = null;
    }

    private interface Conn {
        InputStream in();

        OutputStream out();

        void close();
    }

    private static Conn connect() {
        for (int i = 0; i < 10; i++) {
            try {
                String os = System.getProperty("os.name", "").toLowerCase();
                if (os.contains("win")) {
                    final RandomAccessFile raf = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw");
                    return new Conn() {
                        public InputStream in() {
                            return new InputStream() {
                                public int read() throws java.io.IOException {
                                    return raf.read();
                                }

                                public int read(byte[] b, int off, int len) throws java.io.IOException {
                                    return raf.read(b, off, len);
                                }
                            };
                        }

                        public OutputStream out() {
                            return new OutputStream() {
                                public void write(int b) throws java.io.IOException {
                                    raf.write(b);
                                }

                                public void write(byte[] b, int off, int len) throws java.io.IOException {
                                    raf.write(b, off, len);
                                }
                            };
                        }

                        public void close() {
                            try {
                                raf.close();
                            } catch (Exception ignored) {
                            }
                        }
                    };
                } else {
                    String[] bases = {System.getenv("XDG_RUNTIME_DIR"), System.getenv("TMPDIR"), "/tmp"};
                    for (String base : bases) {
                        if (base == null) continue;
                        Path path = Path.of(base, "discord-ipc-" + i);
                        if (!Files.exists(path)) continue;
                        final SocketChannel ch = SocketChannel.open(UnixDomainSocketAddress.of(path));
                        return new Conn() {
                            public InputStream in() {
                                return Channels.newInputStream(ch);
                            }

                            public OutputStream out() {
                                return Channels.newOutputStream(ch);
                            }

                            public void close() {
                                try {
                                    ch.close();
                                } catch (Exception ignored) {
                                }
                            }
                        };
                    }
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static void send(OutputStream out, int op, String json) throws java.io.IOException {
        byte[] data = json.getBytes(StandardCharsets.UTF_8);
        ByteBuffer buf = ByteBuffer.allocate(8 + data.length).order(ByteOrder.LITTLE_ENDIAN);
        buf.putInt(op).putInt(data.length).put(data);
        out.write(buf.array());
        out.flush();
    }

    private static void readFrame(InputStream in) throws java.io.IOException {
        byte[] head = in.readNBytes(8);
        if (head.length < 8) throw new java.io.IOException("closed");
        int len = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN).getInt(4);
        if (len > 0 && len < 65536) in.readNBytes(len);
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
    }

    private static void loop(long startSec) {
        while (running) {
            Conn conn = connect();
            if (conn == null) {
                sleep(10000);
                continue;
            }
            try {
                OutputStream out = conn.out();
                InputStream in = conn.in();
                send(out, 0, "{\"v\":1,\"client_id\":\"" + esc(appId) + "\"}");
                readFrame(in);
                long pid = ProcessHandle.current().pid();
                while (running) {
                    String json = "{\"cmd\":\"SET_ACTIVITY\",\"args\":{\"pid\":" + pid + ",\"activity\":{"
                            + "\"details\":\"" + esc(details) + "\",\"state\":\"" + esc(state) + "\","
                            + "\"timestamps\":{\"start\":" + startSec + "}}},\"nonce\":\"" + UUID.randomUUID() + "\"}";
                    send(out, 1, json);
                    readFrame(in);
                    sleep(15000);
                }
            } catch (Exception e) {
                sleep(10000);
            } finally {
                conn.close();
            }
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }
}
