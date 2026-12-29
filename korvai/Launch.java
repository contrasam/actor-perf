import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import korvai.Host;
import korvai.Korvai;
import korvai.OnFibers;

/**
 * Runs a program on Korvai's new runtime, korvai.rt, which `korvai` itself does not use yet. It compiles the program in the
 * same process first. Remove this, and the target korvai-rt, once `korvai build` uses that runtime.
 */
public final class Launch {
    public static void main(String[] args) throws Exception {
        var program = Korvai.INSTANCE.load(args[0], Files.readString(Path.of(args[0])), Set.of(), path -> null);
        new OnFibers(program, Korvai.INSTANCE.getPrelude(), new Host()).runMain();
        System.exit(0);
    }
}
