import com.google.gson.Gson;
import dev.livingcities.citizen.CitizenStyle;
import dev.livingcities.citizen.OutfitSamples;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

/** Run with the development classpath after runData. See README.md for the command. */
public class ExportSamples {
    public static void main(String[] args) throws Exception {
        var samples = new ArrayList<CitizenStyle>();
        for (int i = 0; i < OutfitSamples.PAIRS * 2; i++) {
            var sample = OutfitSamples.get(i);
            int profile = CitizenStyle.profile(sample.gender(), sample.group());
            samples.add(CitizenStyle.select(sample.appearance(), profile));
        }
        Files.writeString(Path.of("tools/citizens/samples.json"), new Gson().toJson(samples) + "\n");
    }
}
