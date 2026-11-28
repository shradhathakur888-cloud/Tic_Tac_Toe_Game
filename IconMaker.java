package crosswire;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.*;

/** Build-time tool: renders the logo to crosswire.png and a multi-size crosswire.ico. */
public final class IconMaker {
    public static void main(String[] args) throws IOException {
        System.setProperty("java.awt.headless", "true");
        Path dir = Paths.get(args.length > 0 ? args[0] : "assets");
        Files.createDirectories(dir);
        ImageIO.write(Logo.image(512), "png", dir.resolve("crosswire.png").toFile());

        int[] sizes = {16, 32, 48, 64, 128, 256};
        byte[][] pngs = new byte[sizes.length][];
        for (int i = 0; i < sizes.length; i++) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            ImageIO.write(Logo.image(sizes[i]), "png", bos);
            pngs[i] = bos.toByteArray();
        }
        int total = 6 + 16 * sizes.length;
        for (byte[] p : pngs) total += p.length;
        ByteBuffer b = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        b.putShort((short) 0).putShort((short) 1).putShort((short) sizes.length);
        int offset = 6 + 16 * sizes.length;
        for (int i = 0; i < sizes.length; i++) {
            b.put((byte) (sizes[i] == 256 ? 0 : sizes[i])).put((byte) (sizes[i] == 256 ? 0 : sizes[i]));
            b.put((byte) 0).put((byte) 0).putShort((short) 1).putShort((short) 32);
            b.putInt(pngs[i].length).putInt(offset);
            offset += pngs[i].length;
        }
        for (byte[] p : pngs) b.put(p);
        Files.write(dir.resolve("crosswire.ico"), b.array());
        System.out.println("Icons written to " + dir.toAbsolutePath());
    }
}
