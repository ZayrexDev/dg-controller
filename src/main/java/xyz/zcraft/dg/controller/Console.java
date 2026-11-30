package xyz.zcraft.dg.controller;

import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.reader.impl.completer.StringsCompleter;
import org.jline.terminal.TerminalBuilder;
import org.slf4j.LoggerFactory;
import xyz.zcraft.dg.controller.backend.BackendClient;
import xyz.zcraft.dg.controller.data.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.stream.Stream;

final class Console {
    private static final String HELP = """
            help | reload | ping | request_devices
            set_intensity <A|B> <value>
            add_intensity <A|B> <value>
            reduce_strength <A|B> <value>
            reset_intensity <A|B>
            set_temp_intensity <A|B> <intensity> <ms>
            send_pulse <A|B> <ms> <preset>
            send_pulse <A|B> <ms> frames <hex-frame> ...
            clear_pulse <A|B>
            clear_operate [A|B]""";

    static void run(Supplier<BackendClient> backend, Runnable reload) {
        try (var terminal = TerminalBuilder.builder().system(true).dumb(true).build()) {
            var commands = Stream.concat(Stream.of("help", "reload"),
                    Arrays.stream(OperationType.values()).map(OperationType::wireName)).toList();
            var reader = LineReaderBuilder.builder().terminal(terminal)
                    .completer(new StringsCompleter(commands)).build();
            while (true) {
                try {
                    String line = reader.readLine("dg> ").strip();
                    if (line.isEmpty()) continue;
                    switch (line) {
                        case "help" -> reader.printAbove(HELP);
                        case "reload" -> {
                            reload.run();
                            reader.printAbove("Configuration reloaded");
                        }
                        default -> {
                            var operation = parse(line.split("\\s+"));
                            var response = backend.get().send(operation, null, null);
                            reader.printAbove("HTTP " + response.statusCode() + " " +
                                    new String(response.body(), StandardCharsets.UTF_8));
                        }
                    }
                } catch (EndOfFileException ex) {
                    return;
                } catch (UserInterruptException ex) {
                    // Discard the current input line.
                } catch (IllegalArgumentException | IOException ex) {
                    reader.printAbove("Error: " + ex.getMessage());
                }
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (IOException | RuntimeException ex) {
            LoggerFactory.getLogger(Console.class).warn("Console unavailable", ex);
        }
    }

    private static Operation parse(String[] args) {
        var op = OperationType.valueOf(args[0].toUpperCase(Locale.ROOT));
        int count = switch (op) {
            case PING, REQUEST_DEVICES -> 1;
            case CLEAR_OPERATE -> args.length == 1 ? 1 : 2;
            case RESET_INTENSITY, CLEAR_PULSE -> 2;
            case SET_INTENSITY, ADD_INTENSITY, REDUCE_STRENGTH -> 3;
            case SET_TEMP_INTENSITY -> 4;
            case SEND_PULSE -> args.length >= 4 && args[3].equals("frames") ? Math.max(5, args.length) : 4;
        };
        if (args.length != count) throw new IllegalArgumentException("Check arguments with help");
        if (count == 1) return new Operation(op, null);
        String channel = args[1].toUpperCase(Locale.ROOT);
        if (!channel.equals("A") && !channel.equals("B")) throw new IllegalArgumentException("Expected channel A or B");
        OperationData data = switch (op) {
            case RESET_INTENSITY, CLEAR_PULSE, CLEAR_OPERATE -> new ChannelTarget(channel);
            case SET_INTENSITY, ADD_INTENSITY, REDUCE_STRENGTH -> new ChannelValue(channel, number(args[2], 100));
            case SET_TEMP_INTENSITY -> new TemporaryIntensity(number(args[2], 100), number(args[3], 60000), channel);
            case SEND_PULSE -> {
                int duration = number(args[2], 60000);
                yield args[3].equals("frames")
                        ? Pulse.custom(Arrays.asList(args).subList(4, args.length), duration, channel)
                        : new Pulse(args[3], duration, channel);
            }
            default -> throw new IllegalStateException();
        };
        return new Operation(op, data);
    }

    private static int number(String arg, int max) {
        int value = Integer.parseInt(arg);
        if (value < 0 || value > max) throw new IllegalArgumentException("Expected 0.." + max);
        return value;
    }
}
